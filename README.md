# ODD ZOMBIES: LAST SHIFT

**Brand promise:** One more shift. One more wave. Don't become one of them.

ODD ZOMBIES is an offline, landscape, top-down survival shooter set in the quarantined Greyline industrial depot. The current rebuild focuses on a real 2D presentation: character sprites, animated infected, textured tiles, readable props and combat feedback.

## Approved product scope

- Android landscape, offline single-player.
- Hybrid 2D: authored sprite art + 2D tile/prop environment + layered lighting and effects.
- No multiplayer, accounts, server, ads, or network dependency in this release.
- No use of placeholder circles as the final player or zombie artwork.

## Current implementation in the rebuild branch

- Kenney Topdown Shooter character atlas wired into the Android Canvas renderer for Scout, Tank and Medic.
- OpenGameArt CC0 zombie movement sequence (17 frames) and attack sequence (9 frames) wired into timed frame playback.
- Kenney 64x64 tile assets loaded from Android assets and drawn as a textured depot floor.
- Depot dressing: crates, barrels, fences, grates, hazard markings, lamps and a toxic spill lighting cue.
- Existing survival loop retained as a development base: movement, nearest-target firing, ammo/reload, dash, pickups, health, waves, score and local best score.

This is an early art-integration milestone, not a completed game. The current survivor atlas provides a small set of weapon/idle/reload poses; it is not yet a full 8-direction animation set. The animated zombie pack currently supplies one infected design with walk and attack frames; distinct enemy classes and boss-specific animations remain to be produced.

## Build

- Native Java + Android Canvas.
- Minimum Android 6.0 / API 23; compile / target SDK 35.
- Java 17, Android Gradle Plugin 8.7.3.
- Build: `gradle --no-daemon :app:assembleDebug`.
- GitHub Actions builds the debug APK, checks the package file and computes SHA-256.

## Asset provenance

See [THIRD_PARTY_ASSETS.md](THIRD_PARTY_ASSETS.md) for asset origins and licenses. The imported Kenney Topdown (Shooter) pack and Riley Gombart's animated top-down zombie are identified as CC0 sources. A public repository without an explicit license is not treated as reusable code.

## Outstanding before final release

- Full Greyline Depot tilemap with authored collision and camera follow.
- Right-hand drag aim; the current combat aim still assists toward the nearest enemy.
- Complete independent survivor animations and distinct enemy classes (Runner, Brute, Spitter) plus Warden boss art/behaviors.
- Weapon variety, muzzle flash/projectile/hit/death effects, original audio and settings.
- Full five-shift campaign, progression, persistence review and balancing.
- Automated game logic tests, APK install/launch and 20-minute real-device playtest, performance measurements, crash review and release signing.

A successful CI build means the Android project compiled and an APK was packaged. It does not prove gameplay has been tested on a physical Android device.
