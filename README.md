# Nimkeyboard

An Android keyboard (IME) with **English**, **Sinhala (සිංහල)**, symbols and emoji pages.
Pure Kotlin + Android platform SDK, no third-party libraries.

## Build & install

1. Install **Android Studio** (any recent version).
2. `File > Open` and choose this `Nimkeyboard` folder. Let Gradle sync
   (if it asks to upgrade the Android Gradle Plugin, accepting is fine).
3. Plug in a phone (USB debugging on) or start an emulator, then press **Run ▶**.
4. On the phone, open the **Nimkeyboard** app and follow the two steps:
   - *Enable* Nimkeyboard in the keyboard list
   - *Select* Nimkeyboard as the current keyboard

To get an APK: `Build > Build Bundle(s) / APK(s) > Build APK(s)`.

Requirements: Android 8.0+ (API 26), JDK 17 (bundled with Android Studio).

## Features

- English QWERTY with number row, shift / caps-lock (double-tap ⇧), auto-capitalisation
- Sinhala layout
  - page 1: consonants – long-press a key for the letter shown in its corner (ඛ ඝ ඡ ඣ ඨ ඪ ථ ධ ඵ භ ණ ඹ ඤ ඥ ඞ ඟ ශ ෂ ඳ ඬ ෑ)
  - page 2 (tap ⇧): vowels, vowel signs (පිළි), ං ඃ, rakaransaya ්‍ර, yansaya ්‍ය, repaya ර්‍
- Symbols (2 pages), emoji page, language key (long-press = system keyboard picker)
- Double-space = ". ", hold ⌫ to repeat, haptic / sound feedback
- Light / dark / system theme and 3 key heights (in the app's settings screen)
- Enter key adapts to the field (Go / Search / Send / Next / Done)

## Where to change things

| What                         | File                                  |
|------------------------------|---------------------------------------|
| Key layouts (letters/symbols)| `app/src/main/java/.../Layouts.kt`    |
| Colours                      | `.../KeyboardTheme.kt`                |
| Key drawing + touch handling | `.../NimKeyboardView.kt`              |
| Typing into the text field   | `.../NimKeyboardService.kt`           |
| Emoji list                   | `.../Emojis.kt`                       |
| Setup / settings screen      | `.../MainActivity.kt`, `res/layout/activity_main.xml` |

Package name / app id: `com.nim.nimkeyboard` (change in `app/build.gradle.kts` and the Kotlin `package` lines).

## Ideas for later

- Singlish (phonetic) typing: "amma" → අම්මා
- Word suggestions / user dictionary
- Popup key preview, swipe typing, clipboard history
