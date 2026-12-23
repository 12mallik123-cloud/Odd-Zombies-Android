# ODD ZOMBIES: LAST SHIFT

**Brand promise:** One more shift. One more wave. Don't become one of them.

ODD ZOMBIES is an offline, landscape, top-down survival shooter set in the quarantined Greyline industrial depot. The current rebuild focuses on a real 2D presentation: character sprites, animated infected, textured tiles, readable props and combat feedback.

## Approved product scope

- Android landscape, offline single-player.
- Hybrid 2D: authored sprite art + 2D tile/prop environment + layered lighting and effects.
- No multiplayer, accounts, server, ads, or network dependency in this release.
- No use of placeholder circles as the final player or zombie artwork.

## Current implementation in the rebuild branch

- Scout: Hormelz CC0 2DHD character with 8-direction walk and ready-idle sprite sheets; direction mapping and frame playback are integrated.
- Tank and Medic: Kenney Topdown Shooter character atlas variants with distinct idle, weapon and reload poses. Full directional animation for these two survivors remains outstanding.
- Zombie: Riley Gombart CC0 movement sequence (17 frames) and attack sequence (9 frames) wired into timed animation playback.
- World: Kenney 64x64 tile assets loaded from Android assets and drawn as a textured depot floor.
- Depot dressing: crates, barrels, fences, grates, hazard markings, lamps and a toxic spill lighting cue.
- Existing survival loop retained as a development base: movement, nearest-target firing, ammo/reload, dash, pickups, health, waves, score and local best score.
- Experimental LAN play has been removed; the selected release scope is strictly offline single-player.

This is an early art-integration milestone, not a completed game. The current animated Scout asset is not yet a full weapon-specific combat set; distinct enemy classes, a Warden-specific boss art set, and complete survivor combat animations remain to be produced.

## Build

- Native Java + Android Canvas.
- Minimum Android 6.0 / API 23; compile / target SDK 35.
- Java 17, Android Gradle Plugin 8.7.3.
- Build: `gradle --no-daemon :app:assembleDebug`.
- GitHub Actions builds the debug APK, verifies packaged game assets, and computes SHA-256.

## Asset provenance

See [THIRD_PARTY_ASSETS.md](THIRD_PARTY_ASSETS.md) for asset origins and licenses. The imported Kenney Topdown Shooter pack, Riley Gombart's animated zombie, and Hormelz's 8-direction character are identified as CC0 sources. A public repository without an explicit license is not treated as reusable code.

## Outstanding before final release

- Full Greyline Depot tilemap with authored collision, occlusion layers and camera follow.
- Right-hand drag aim; the current combat aim still assists toward the nearest enemy.
- Full directional movement/combat animations for Tank and Medic, weapon-specific Scout shooting/reload, and distinct enemy classes (Runner, Brute, Spitter) plus Warden boss art/behaviors.
- Weapon variety, muzzle flash/projectile/hit/death effects, original audio and settings.
- Full five-shift campaign, progression, persistence review and balancing.
- Automated game logic tests, APK install/launch and 20-minute real-device playtest, performance measurements, crash review and release signing.

A successful CI build means the Android project compiled and an APK was packaged. It does not prove gameplay has been tested on a physical Android device.
