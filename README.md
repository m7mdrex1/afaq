# Afaq

An open-source Android prayer-times application for Muslims, maintained by Muhammad Ala Mdah Mkhlf.

## Overview

**Afaq** (`com.afaq.prayer`) is a free, privacy-focused Android application designed to provide accurate prayer times and Qibla direction without ads, accounts, or tracking. All location calculations, settings, and prayer history remain locally on your device.

## Features

- **Kotlin & Jetpack Compose:** Modern native Android app (`com.afaq.prayer`) built with Kotlin and Jetpack Compose.
- **Prayer Times & Hijri Calendar:** Calculates daily prayer times on-device using your location, selected city, and preferred calculation method, alongside Hijri calendar support.
- **Qibla Compass:** Determines the Qibla direction locally using device sensors.
- **Adhan Notifications & Foreground Playback:** Plays scheduled Adhan audio via a foreground service with a persistent notification and a **Stop Adhan** control.
- **Adhkar, Duas, Tasbih & Special Modes:** Includes Adhkar, Duas, Tasbih counter, Sunnah prayers, Ramadan, Fasting, and Travel modes.
- **Home-Screen Widgets & Customization:** Configure your city, calculation method, local "prayed" history, and home-screen widget options.
- **Arabic & English UI:** Full bilingual interface supporting Arabic and English.
- **Automated Unit Tests:** Includes unit tests covering prayer time calculations, Iqama, Ramadan, calibration, navigation, and app modes.
- **Privacy-First & Ad-Free:** No user accounts, no ads, no trackers, and no analytics or personal data collection (see [Privacy Policy](docs/privacy.html)).

## Download / Releases

Pre-built Android APK releases (including the latest release, **Afaq 1.7.0**) are available on the [Releases](https://github.com/m7mdrex1/afaq/releases) page.

## Build from Source

1. **Clone the repository:**
   ```bash
   git clone git@github.com:m7mdrex1/afaq.git
   cd afaq
   ```
2. **Open in Android Studio or build with Gradle:**
   Open the project in Android Studio (with Android SDK & NDK installed), or build from the command line using the `direct` or `play` product flavor:
   ```bash
   ./gradlew assembleDirectDebug
   # or
   ./gradlew assemblePlayDebug
   ```
3. **Run automated unit tests:**
   ```bash
   ./gradlew testDirectDebugUnitTest
   # or run all unit tests
   ./gradlew test
   ```
   
## Contributing

Contributions are welcome! Please see [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines on reporting bugs, requesting features, and submitting pull requests.

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
