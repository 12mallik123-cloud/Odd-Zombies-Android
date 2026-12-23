# ODD ZOMBIES — Android 2D survival

A native Android landscape survival game. The initial playable milestone includes an offline arena, multitouch movement and fire controls, escalating zombie pressure, a health system, persistent best score, kill counter and restart flow. An experimental local host/join discovery flow and remote-player marker are being developed.

## Android project
- Minimum Android: 6.0 / API 23
- Compile / target SDK: 35
- Java 17, Android Gradle Plugin 8.7.3
- Debug build: `gradle --no-daemon :app:assembleDebug`

## Build artifact
GitHub Actions workflow: **Android APK**. On a successful run, download the `odd-zombies-debug-apk` artifact from the Actions run.

## Roadmap
- Four distinct survivors and character-specific skills
- Expanded enemy roster, boss encounters and balanced wave progression
- Local multiplayer over Wi-Fi / phone hotspot (experimental UDP discovery; one remote player prototype)
- Sound, accessibility, device profiling and physical-device QA

## Important status note
This repository currently contains the first playable offline foundation. Local multiplayer is an experimental one-peer UDP prototype and has not been tested between physical phones or across hotspot implementations. Four-player rooms, host-authoritative gameplay, reconnect handling, and release-grade device testing are not complete. Do not treat the project as a finished release until those milestones pass.