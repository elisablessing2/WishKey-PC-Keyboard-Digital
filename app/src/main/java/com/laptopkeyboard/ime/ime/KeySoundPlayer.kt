package com.laptopkeyboard.ime.ime

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.SoundPool
import com.laptopkeyboard.ime.model.KeyCategory
import com.laptopkeyboard.ime.model.KeyClickSound
import com.laptopkeyboard.ime.model.KeySpec
import com.laptopkeyboard.ime.settings.KeyboardSettings
import com.laptopkeyboard.ime.settings.ThemeColorUtils
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.EnumMap
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.tanh
import kotlin.random.Random

class KeySoundPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val loadedSampleIds = ConcurrentHashMap.newKeySet<Int>()
    private val rawSoundIds = EnumMap<KeyClickSound, Int>(KeyClickSound::class.java)
    private val boostedSoundIds = ConcurrentHashMap<KeyClickSound, Int>()

    @Volatile
    private var released = false

    // Route through USAGE_MEDIA so key clicks match full media loudness instead of quiet system stream.
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
        .apply {
            setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedSampleIds.add(sampleId)
                }
            }
        }

    init {
        KeyClickSound.entries.forEach { sound ->
            val resId = sound.soundResId
            if (resId != null) {
                val sampleId = soundPool.load(appContext, resId, 1)
                if (sampleId != 0) {
                    rawSoundIds[sound] = sampleId
                }
            }
        }
        prepareBoostedAudioInBackground()
    }

    fun playKeyClick(
        settings: KeyboardSettings,
        key: KeySpec? = null,
        isRepeat: Boolean = false
    ) {
        if (released) return
        val volume = computeEffectiveVolume(settings, isRepeat)
        if (volume <= 0f) return

        if (settings.respectSilentMode &&
            audioManager != null &&
            audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
        ) {
            return
        }

        if (settings.keyClickSound == KeyClickSound.SYSTEM_DEFAULT) {
            val fx = resolveSystemSoundEffect(settings, key)
            audioManager?.playSoundEffect(fx, volume.coerceAtMost(1f))
            return
        }

        val boostedId = boostedSoundIds[settings.keyClickSound]
        val sampleId = if (boostedId != null && loadedSampleIds.contains(boostedId)) {
            boostedId
        } else {
            rawSoundIds[settings.keyClickSound]
        } ?: return

        if (!loadedSampleIds.contains(sampleId)) return

        val jitter = if (settings.audioVaryPitchSlightly) {
            (Random.nextFloat() * 0.08f) - 0.04f
        } else {
            0f
        }
        val rate = computeEffectivePitch(settings, key, jitter)
        val primaryGain = volume.coerceIn(0f, 1f)
        soundPool.play(sampleId, primaryGain, primaryGain, 1, 0, rate)

        // Stack a second synchronized voice when volume boost exceeds 100% (up to 200%).
        val extraGain = (volume - 1f).coerceIn(0f, 1f)
        if (extraGain > 0.01f) {
            soundPool.play(sampleId, extraGain, extraGain, 1, 0, rate)
        }
    }

    fun release() {
        released = true
        soundPool.release()
        loadedSampleIds.clear()
        rawSoundIds.clear()
        boostedSoundIds.clear()
    }

    private fun prepareBoostedAudioInBackground() {
        thread(isDaemon = true, name = "WishKeyAudioBoost") {
            KeyClickSound.entries.forEach { sound ->
                if (released) return@thread
                val resId = sound.soundResId ?: return@forEach
                try {
                    val boostedFile = buildOrLoadBoostedWav(sound, resId) ?: return@forEach
                    if (!released) {
                        val loadedId = soundPool.load(boostedFile.absolutePath, 1)
                        if (loadedId != 0) {
                            boostedSoundIds[sound] = loadedId
                        }
                    }
                } catch (_: Throwable) {
                    // Fallback gracefully to raw SoundPool resource if decoding is unavailable.
                }
            }
        }
    }

    private fun buildOrLoadBoostedWav(sound: KeyClickSound, resId: Int): File? {
        val rawLength = runCatching {
            appContext.resources.openRawResourceFd(resId).use { it.length }
        }.getOrDefault(-1L)
        val cacheFile = File(appContext.cacheDir, "wishkey_boost_v2_${sound.name}_${rawLength}.wav")
        if (cacheFile.exists() && cacheFile.length() > 44L) {
            return cacheFile
        }

        val decoded = decodeRawToPcm16(resId) ?: return null
        if (decoded.samples.isEmpty()) return null

        var peak = 1
        for (s in decoded.samples) {
            val a = abs(s.toInt())
            if (a > peak) peak = a
        }

        // Normalize peak and apply soft-limiting gain boost (+8 dB body lift) so short clicks punch clearly.
        val amplified = ShortArray(decoded.samples.size)
        val normDiv = max(peak, 256).toDouble()
        val drive = 2.6
        val normScale = tanh(drive)
        for (i in decoded.samples.indices) {
            val normalized = decoded.samples[i].toDouble() / normDiv
            val shaped = tanh(normalized * drive) / normScale
            amplified[i] = (shaped * 32400.0).roundToInt().coerceIn(-32767, 32767).toShort()
        }

        writePcm16Wav(cacheFile, amplified, decoded.sampleRate, decoded.channelCount)
        return cacheFile
    }

    private data class DecodedPcm(
        val samples: ShortArray,
        val sampleRate: Int,
        val channelCount: Int
    )

    private fun decodeRawToPcm16(resId: Int): DecodedPcm? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            appContext.resources.openRawResourceFd(resId).use { afd ->
                extractor.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            var trackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            if (trackIndex < 0 || trackFormat == null) return null

            extractor.selectTrack(trackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = if (trackFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                44100
            }
            var channelCount = if (trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                1
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            val pcmBytes = ByteArrayOutputStream()
            var sawInputEos = false
            var sawOutputEos = false
            val timeoutUs = 10_000L

            while (!sawOutputEos && !released) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(timeoutUs)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                if (outIdx >= 0) {
                    if (bufferInfo.size > 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val chunk = ByteArray(bufferInfo.size)
                            outBuf.get(chunk)
                            pcmBytes.write(chunk)
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEos = true
                    }
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val outFmt = codec.outputFormat
                    if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                }
            }

            val rawBytes = pcmBytes.toByteArray()
            val shortCount = rawBytes.size / 2
            val shorts = ShortArray(shortCount)
            ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
            DecodedPcm(samples = shorts, sampleRate = sampleRate, channelCount = channelCount)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun writePcm16Wav(
        targetFile: File,
        samples: ShortArray,
        sampleRate: Int,
        channelCount: Int
    ) {
        val dataBytes = samples.size * 2
        val byteRate = sampleRate * channelCount * 2
        val blockAlign = channelCount * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1) // AudioFormat = PCM
            putShort(channelCount.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val pcmPayload = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        pcmPayload.asShortBuffer().put(samples)

        FileOutputStream(targetFile).use { fos ->
            fos.write(header)
            fos.write(pcmPayload.array())
        }
    }

    companion object {
        fun computeEffectiveVolume(settings: KeyboardSettings, isRepeat: Boolean): Float {
            if (settings.keyClickSound == KeyClickSound.NONE) return 0f
            if (isRepeat && !settings.audioOnKeyRepeat) return 0f
            val base = ThemeColorUtils.clampAudioVolumePercent(settings.keyAudioVolumePercent) / 100f
            if (base <= 0f) return 0f
            return (if (isRepeat) base * 0.55f else base).coerceIn(0f, 2.0f)
        }

        fun computeEffectivePitch(
            settings: KeyboardSettings,
            key: KeySpec?,
            jitterFraction: Float = 0f
        ): Float {
            val baseRate = ThemeColorUtils.clampAudioPitchPercent(settings.keyAudioPitchPercent) / 100f
            val specialFactor = if (settings.audioDifferentSpecialKeys && key != null) {
                when {
                    key.id == "space" || key.category == KeyCategory.SPACE -> 0.86f
                    key.id == "backspace" || key.id == "del" -> 0.92f
                    key.id == "enter" || key.modifierKey != null -> 1.08f
                    else -> 1.0f
                }
            } else {
                1.0f
            }
            val variation = if (settings.audioVaryPitchSlightly) {
                1.0f + jitterFraction.coerceIn(-0.04f, 0.04f)
            } else {
                1.0f
            }
            return (baseRate * specialFactor * variation).coerceIn(0.5f, 2.0f)
        }

        fun resolveSystemSoundEffect(settings: KeyboardSettings, key: KeySpec?): Int {
            if (!settings.audioDifferentSpecialKeys || key == null) {
                return AudioManager.FX_KEYPRESS_STANDARD
            }
            return when {
                key.id == "space" || key.category == KeyCategory.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                key.id == "backspace" || key.id == "del" -> AudioManager.FX_KEYPRESS_DELETE
                key.id == "enter" -> AudioManager.FX_KEYPRESS_RETURN
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
        }
    }
}
