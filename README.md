# ODD ZOMBIES: LAST SHIFT

**Brand promise:** One more shift. One more wave. Don't become one of them.

ODD ZOMBIES is an offline, landscape, top-down survival shooter set in the quarantined Greyline industrial depot. The rebuild now uses real sprite animation, a scrolling tile-based world, touch aiming and multiple enemy/weapon behaviours.

## Product scope

- Android landscape, offline single-player.
- Hybrid 2D: HD-style sprite animation + tiled illustrated environment + layered lighting and combat effects.
- No multiplayer, accounts, servers, ads, or network dependency.
- Gameplay characters and infected are drawn from PNG/WebP assets; primitive circles are reserved for bullets, particles, pickup markers and control indicators, not character bodies.

## Current playable systems in the rebuild branch

- **World:** 1920x1080 connected 2x2 depot map, 64px tile floor, a camera-follow viewport, barriers, cargo stacks, barrels, grates, hazard markings, lamps and toxic leaks. Player and AI movement are blocked by fixed cargo/drum collision areas.
- **Survivors:** Scout uses Hormelz CC0 2DHD eight-direction walk and idle sheets. Tank and Medic use distinct Kenney character atlas poses for idle, weapon and reload states. Their full directional animation sets remain outstanding.
- **Infected:** Riley Gombart CC0 walk (17 frames) and attack (9 frames) animation. Five gameplay archetypes are implemented: Drifter, Runner (lunge), Brute (heavy contact), Spitter (ranged acid projectile) and Warden (boss-sized elite). They currently share one animated base design with size and tint variation; unique class-specific art is still required.
- **Combat:** left movement stick, right-side drag aim, held fire, reload, dash, hit feedback, bullet trails and impact particles. Aim falls back to nearest-target assistance until the player sets a manual aim direction.
- **Weapons:** Pistol, SMG, Shotgun and Rifle firing profiles with independent magazines, cadence, spread, pellet count and damage. Tap the weapon/ammo label in the HUD to cycle.
- **Survival loop:** escalating shifts, enemy spawns, boss encounter, ammunition and medkit pickups, score, streak, best-run persistence, pause, replay and five-shift victory state.
- **Offline only:** experimental LAN code and network permissions were removed from this release branch.

This is still an alpha integration milestone. Some character/weapon combinations reuse available poses, enemy classes share one animation set, and the map uses a repeated 2x2 sector layout rather than a hand-authored campaign of unique rooms.

## Build and verification

- Native Java + Android Canvas, with hardware acceleration enabled.
- Minimum Android 6.0 / API 23; compile / target SDK 35.
- Java 17, Android Gradle Plugin 8.7.3.
- Build: `gradle --no-daemon :app:assembleDebug`.
- GitHub Actions compiles the app, checks the APK's bundled sprite dimensions/counts, runs an Android emulator install/launch/gameplay smoke test, captures a screenshot, and computes SHA-256.

See [THIRD_PARTY_ASSETS.md](THIRD_PARTY_ASSETS.md) for provenance and license terms.

## Remaining before final release

- Distinct animated sprite sets for Tank and Medic, including attack/reload/hit/death poses and weapon attachment alignment.
- Unique sprite/animation designs for Runner, Brute, Spitter and Warden; class-specific hit/death animations.
- Four weapon models/animations with recoil, shell/casing, muzzle and impact effects; original SFX/music and an in-game settings panel.
- More varied authored depot sectors, prop occlusion/Y-sort, additional collision testing and environmental interactions.
- Automated gameplay logic tests, stable emulator smoke run, physical-device install/launch, 20-minute playtest, performance measurements, accessibility and balance review, and release signing.

A successful CI build proves compilation and packaging. Emulator smoke results are recorded separately, and neither replaces physical Android device testing.
