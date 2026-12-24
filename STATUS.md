# Development status — 2026-12-24

## Branch
`rebuild/hybrid-2d-single-player`

## Latest implementation
- Fixed the asset loader to use `getContext().getAssets()`.
- Added reproducible Pillow-based art generation.
- Added unique 4×4 directional walking sheets for Scout, Tank and Medic.
- Added separate directional walking sheets for Drifter, Runner and Brute infected classes.
- Added an 8-object industrial prop atlas.
- Expanded the world to 1800×1200 with camera follow and obstacle collision.
- Added bullet trails, muzzle flashes and hit feedback.
- Added Carbine, Shotgun, SMG and Heavy weapon profiles with separate fire rates, damage, spread and magazines.
- Added Walker, Runner, Brute and Brute boss enemy classes, with visible wind-up telegraphs and timed melee attacks.
- Added a five-shift campaign finale after defeating the fifth Brute boss.
- Updated menu presentation for offline single-player.
- Bumped the Android package version to 0.3.0.
- CI now includes Android emulator install/launch smoke testing before artifact upload.

## QA status
- Previous run #90 succeeded through build, APK checksum and artifact upload.
- The new run must pass the additional Android emulator launch test.
- Real-phone touch feel, sustained performance and a complete campaign playthrough are not yet certified.
- Directional walk cycles are in place; dedicated multi-frame attack, reload and death sheets remain a limitation.


## Final packaging gate
- The artifact workflow verifies all six role/enemy sprite atlases and the industrial prop atlas are inside the APK before checksum and upload.
- No network permission is requested; the shipping branch is single-player/offline.
- APK is a debug build; store signing and physical-device QA are not part of this delivery.
