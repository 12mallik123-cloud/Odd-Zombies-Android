# ODD ZOMBIES — Android 2D survival

A native Android landscape survival game with an offline arena, three selectable survivors, multitouch movement and fire controls, escalating zombie waves, health/ammo systems, dash, scoring, persistent best score, and restart flow.

## Android project
- Minimum Android: 6.0 / API 23
- Compile / target SDK: 35
- Java 17, Android Gradle Plugin 8.7.3
- Build: `gradle --no-daemon :app:assembleDebug`

## APK
The **Android APK** GitHub Actions workflow builds the debug APK, verifies that the APK exists and is non-empty, and publishes a SHA-256 checksum alongside it. Download the `odd-zombies-debug-apk` artifact from the latest successful Actions run.

## Local multiplayer status
The current host/join mode is an experimental one-peer UDP position-sync prototype for devices on the same Wi-Fi network or phone hotspot. Discovery retries, socket timeouts, stale-peer handling, and host/client state broadcasting are implemented. It is not equivalent to a complete cooperative multiplayer game: zombie AI, bullets, damage, waves, score, and match state are still simulated independently on each phone. Hotspot broadcast behavior varies by Android device and manufacturer.

## Not yet release-ready
This project has not completed two-physical-device testing, device compatibility testing, multiplayer gameplay synchronization, reconnect handling, audio, accessibility, or release signing. A successful CI build confirms compilation and APK packaging; it does not prove runtime behavior on every Android phone. Treat this as a playable development build, not a production release.
