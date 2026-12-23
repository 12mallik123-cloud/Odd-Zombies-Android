# ODD ZOMBIES: LAST SHIFT — Asset Production Plan

**Status:** Proof-set imported; expanding toward production art  
**Style:** Hybrid 2D — 2DHD character sprites + illustrated tile environment + authored combat VFX  
**Source of truth:** `GAME_DESIGN.md`

## 1. Asset rules

- Gameplay characters are authored sprites, never placeholder circles.
- Transparent PNG/WebP master assets; sprite sheets remain unmodified and are decoded using fixed frame layouts.
- No baked text, logos, HUD, controls, or UI into world art.
- Consistent top-down / 3/4 camera, stable foot pivots, and fixed direction ordering.
- Keep source, export, atlas metadata, license/provenance and hashes.
- Ship only assets with an explicit license recorded in `THIRD_PARTY_ASSETS.md`.

## 2. Imported proof set

- **Scout:** 8 directions (Down, DownLeft, Left, UpLeft, Up, UpRight, Right, DownRight), each with 9-frame walk and 14-frame ready-idle sprite sheets. Source cells are 256x256; Android samples sheets at decode time to 128px cells to limit memory.
- **Tank / Medic:** Kenney Topdown Shooter sprite atlas with distinct survivor silhouettes and idle, weapon and reload poses. Full 8-direction walk/run/fire/reload animation is not imported yet.
- **Zombie:** 17-frame walk and 9-frame attack sequence. Imported as source frames and played with timed animation.
- **Environment:** 17 selected 64x64 Kenney tile assets plus the original tile atlas. Runtime builds a cached 1920x1088 tilemap from floor variants and dresses four connected sectors with cargo crates, barrels, fences, grates, hazard strips and warning lamps.
- **Combat:** Kenney pistol and machine-gun sprites; projectile trails, impact bursts, dash trails and acid projectiles are currently rendered by the game.
- **License record:** Kenney, Riley Gombart and Hormelz sources are recorded in `THIRD_PARTY_ASSETS.md` as CC0.

## 3. Current proof acceptance

- Sprite frame dimensions and file signatures are checked by `scripts/verify_game_assets.py` after APK packaging.
- The Scout sheet uses the source's documented 4-column layout and stable foot pivot.
- Zombie walk and attack sequences are decoded from individual frames.
- Tile assets are 64x64 and repeated in the map cache; camera cropping uses the same logical coordinate system as actors.
- The Android emulator smoke test installs the APK, launches the game, starts a run, exercises movement/fire input, captures a screenshot, and scans AndroidRuntime for fatal exceptions.

**Not yet accepted:** user visual review of the emulator screenshot, physical-device testing, distinct Tank/Medic animations, unique enemy art, full effects and audio, and final performance/balance gates.

## 4. Next asset production

### Survivors
For Scout, complete fire/reload/hit/death poses and a correctly registered gun attachment for each direction. For Tank and Medic, produce 8-direction idle/walk/run/aim/fire/reload/dash/hit/death animations with consistent pivots and distinct silhouettes.

### Enemies
Maintain a consistent base style while creating independent Drifter, Runner, Brute, Spitter and Warden silhouettes. Every class needs idle, movement, telegraph, attack, hit and death states; Warden requires phase changes and unique attacks.

### World
Replace repeated sector dressing with four authored depot areas: loading bay, warehouse aisles, generator room and checkpoint. Add wall corners/doors, occlusion layers, transparent light masks, destructible props and collision shapes matching art.

### VFX and audio
Build muzzle flash, shell ejection, weapon-specific bullet/tracer, impact/hit flashes, dash, enemy attack telegraphs, acid impact, boss charge/slam/phase and defeat. Source all SFX/music with documented licenses and deliver compressed OGG runtime files.

## 5. Production gates

1. Review asset provenance and file bytes.
2. Validate image dimensions, alpha, frame layout, frame count and pivots.
3. Import into Android and test at native gameplay scale.
4. Inspect screenshots/recorded motion for readability and foot sliding.
5. Profile bitmap memory and frame time on emulator and physical hardware.
6. Reject or repair any asset that is visually inconsistent, clipped, incorrectly registered or unlicensed.
