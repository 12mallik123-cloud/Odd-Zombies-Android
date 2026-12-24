# Development status — 2026-12-24

## Branch
`rebuild/hybrid-2d-single-player`

## Implemented in this pass
- Verified the previous failed CI compile error and confirmed the asset loader now calls `getContext().getAssets()`.
- Added a reproducible Pillow art generator at `tools/generate_art.py`.
- Added original 4×4 directional walk atlases for Scout and Drifter: four directional rows and four walk frames per row.
- Added an 8-object industrial environment atlas: crate, barrel, barricade, generator, warning beacon, wrecked vehicle, wall and floor drain.
- Expanded the world to 1800×1200 with camera follow.
- Added player and enemy collision checks against environment objects.
- Added directional sprite-sheet playback for player and zombies, muzzle flashes, projectile trails and hit feedback.
- Added four weapons: Carbine, Shotgun, SMG and Heavy, with different cadence, magazine sizes, damage and spread.
- Added four enemy archetypes: Walker, Runner, Brute and a Brute boss.
- Converted menu presentation to offline single-player.

## Verification still required
- The new GitHub Actions run must pass asset generation, Android build, APK integrity and checksum validation.
- Physical Android installation, touch response, frame pacing and a full play session remain unverified.
- Art sheets currently include walking cycles only; dedicated attack, reload, hit and death sheets remain unfinished.
