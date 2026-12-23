# ODD ZOMBIES: LAST SHIFT

**Brand promise:** One more shift. One more wave. Don't become one of them.

ODD ZOMBIES is a compact, landscape arcade survival game set in a quarantined industrial district. You are part of the night crew. The containment line is failing, the infected are adapting, and every shift ends with one question: how long can you hold?

## Brand identity
- **Name:** ODD ZOMBIES: LAST SHIFT
- **Personality:** tense, strange, resilient, darkly playful; never gory or realistic-horror
- **Visual system:** midnight blue-black, oxidized steel, toxic acid-lime, warm amber warning lights
- **Signature mark:** a broken containment ring with three infected eyes and a cracked jaw
- **Typography:** condensed, heavy arcade headlines with clean readable HUD labels
- **Brand line:** ONE MORE SHIFT. ONE MORE WAVE.

## Game loop
1. Choose a survivor.
2. Move, aim automatically toward the nearest infected, and fire.
3. Keep distance, dash through danger, and reload deliberately.
4. Collect med kits and ammunition dropped by defeated enemies.
5. Survive escalating shifts and defeat the elite mutant that appears at the shift threshold.
6. Beat your personal best score.

## Survivors
- **Scout:** fastest movement and fastest firing cadence.
- **Tank:** slower movement, stronger shots, higher durability is not granted; positioning matters.
- **Medic:** balanced movement and periodic passive healing.

## Controls
- Left virtual stick: move.
- FIRE: shoot toward the nearest visible enemy.
- DASH: short burst of speed, with a cooldown.
- RELOAD: refill the magazine.
- Top-right pause control or Android Back: pause/resume.
- Pickups: walk over green med kits or amber ammo packs.

## Current modes
- **Offline Survival:** fully local single-player arcade loop.
- **Host / Join Local Game:** experimental one-peer UDP position sync over the same Wi-Fi/hotspot. This currently displays the other player but does not synchronize enemies, bullets, damage, waves, score, or victory state. It is not yet a complete co-op mode.

## Android project
- Native Java + Android Canvas; no game engine dependency.
- Minimum Android: 6.0 / API 23.
- Compile / target SDK: 35.
- Java 17, Android Gradle Plugin 8.7.3.
- Build: `gradle --no-daemon :app:assembleDebug`.

## APK workflow
GitHub Actions builds the debug APK, verifies that the file exists and is non-empty, computes SHA-256, and uploads the APK plus checksum as `odd-zombies-debug-apk`. Download the artifact from the latest successful Actions run.

## Honest release status
This is a development build, not a store-ready release. CI success verifies compilation and APK packaging, not physical-device runtime. Still outstanding: real-device playtesting across screen sizes, two-device multiplayer testing, full co-op simulation, reconnect and hotspot compatibility work, balance testing, accessibility review, and release signing. Do not advertise local multiplayer as fully playable co-op until those tests pass.
