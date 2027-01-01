# WishKey

WishKey is an Android input method for devices that benefit from a full
computer-style keyboard. It provides a configurable PC QWERTY layout for
tablets and landscape phones, plus a mobile-friendly QWERTY layout with
symbols, modifier controls, a number pad, and emoji.

## Features

- **Two keyboard layouts**
  - Full PC QWERTY layout with Escape, Function, number, arrow, and modifier
    rows
  - Mobile QWERTY layout with letters, two symbol pages, a dedicated modifier
    page, and a strict number pad for numeric fields
- **Sticky modifiers** for Ctrl, Alt, Shift, Fn, Win, Tab, Esc, and Caps Lock,
  with single-tap, double-tap, and lock behavior
- **X+key combinations** for capturing up to five keys in a single
  multi-keypress sequence
- **Customizable function keys** with actions such as Print Screen, Insert,
  Home, End, Page Up/Down, volume controls, and Context Menu
- **Emoji picker** for quick Unicode emoji insertion
- **Hardware key dispatch** with support for modifier combinations,
  navigation keys, and repeat behavior
- **Visual customization**
  - Theme presets and custom RGB/hex colors
  - Adjustable keyboard height, key size, font, and corner radius
  - Multiple built-in fonts and Meta-key styles
  - Custom key press effects
  - Light, dark, or system settings UI
- **Input feedback**
  - Adjustable vibration
  - Several key-click sounds
  - Configurable volume and pitch
  - Silent-mode and per-repeat audio controls
- **Saved themes** for quickly switching between up to three designs
- **On-device settings** persisted with Android SharedPreferences

## Requirements

- Android 8.0 (API 26) or newer
- Android Studio with Android SDK 36
- JDK 17
- Gradle or an Android Gradle-compatible IDE

## Install

### APK

A debug APK is included in the repository at
[`app/build/outputs/apk/debug/app-debug.apk`](app/build/outputs/apk/debug/app-debug.apk).

After transferring the APK to an Android device:

1. Open it from a file manager.
2. Allow installation from that app, if Android requests permission.
3. Open **WishKey** from the app launcher.
4. Enable **WishKey Keyboard** in Android input-method settings.
5. Select **WishKey Keyboard** in the input-method picker.

### Build from source

Open the project in Android Studio, let Gradle finish syncing, and run the
`app` configuration on a device or emulator.

From a terminal with Gradle and Android SDK configured:

```bash
gradle assembleDebug
gradle testDebugUnitTest
```

The generated APK will be written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Usage

1. Open WishKey settings.
2. Choose **PC QWERTY** or **Mobile QWERTY**.
3. Adjust height, colors, fonts, modifiers, F-key actions, audio, and
   vibration.
4. Use the keyboard switch button on the keyboard to return to another
   enabled input method.

For strict numeric input fields, the Mobile layout switches automatically to
its number-pad page.

## Project structure

```text
app/src/main/java/com/laptopkeyboard/ime/
├── ime/       InputMethodService, key dispatch, sound, and haptics
├── model/     Layout definitions and modifier/combination state machines
├── settings/  Persisted settings and theme utilities
└── ui/        Compose keyboard and settings interface

app/src/main/res/
├── raw/       Key-click audio resources
├── drawable/  Drawable resources
├── mipmap/    Launcher icons
└── xml/       Android input-method metadata

app/src/test/
└── java/com/laptopkeyboard/ime/
```

## Technology

- Kotlin
- Android Input Method Service
- Jetpack Compose and Material 3
- AndroidX Lifecycle and SavedState
- Gradle Kotlin DSL

## Testing

Unit tests cover keyboard layouts, sticky modifiers, X+key combinations, and
theme utilities:

```bash
gradle testDebugUnitTest
```
