# ODD ZOMBIES: LAST SHIFT — Asset Production Plan

**Status:** Approved baseline for asset production  
**Style:** Hybrid 2D — HD painted character sprites + layered illustrated environments + authored VFX  
**Source of truth:** `GAME_DESIGN.md`

## 1. Asset rules

- Every gameplay character is a real authored sprite, not a circle or vector placeholder.
- Transparent PNG master exports; packed PNG/WebP atlases for Android.
- No baked text, logos, HUD, controls, or UI into world art.
- Consistent top-down 3/4 camera, light from upper-left, feet pivot at lower center.
- Keep source files, export files, atlas metadata, license/provenance, and hashes.
- Use original artwork or assets with an explicitly documented permissive license. No ripped game sprites or unverified stock packs.
- First make a small proof set and inspect it at gameplay scale before generating the complete set.

## 2. Coordinate and scale standard

- Reference gameplay viewport: 1280x720.
- World tile: 64x64 logical units.
- Character sprite canvas: 128x128 (some boss frames 192x192 or 256x256).
- Standard survivor body height: approximately 88–104 px within 128x128 frame.
- Standard Drifter: approximately 72–88 px body height within 128x128 frame.
- Brute: 112–120 px within 160x160 frame.
- Warden boss: 220–260 px within 288x288 frame.
- Pivot: bottom-center foot contact; all frames share the same pivot.
- 8 directions: S, SW, W, NW, N, NE, E, SE. Direction order must be fixed in atlas metadata.
- Animation frame rate: 8–12 FPS for locomotion; 10–15 FPS for attacks; state timing can be data-driven.

## 3. Character production matrix

### Survivors (3)
For each survivor: idle (8 dirs x 4 frames), walk (8 x 8), run (8 x 8), aim idle (8 x 2), fire (8 x 4), reload (4 x 8), dash (8 x 5), hit (4 x 3), death (4 x 8). Reuse shared animation timing/skeleton conventions, not identical silhouettes.

- Scout / Nia Vale: compact athletic silhouette, light jacket, utility harness, SMG.
- Tank / Bram Holt: broad silhouette, reinforced work armor, heavy rifle; no giant unreadable shoulder mass.
- Medic / Imani Cross: medium silhouette, medic satchel, teal field markings, service pistol.

### Enemies (4 classes + boss)
- Drifter: idle (4), walk (8 dirs x 6), swipe (4 dirs x 6), hit (4), death (8).
- Runner: idle (4), run (8 dirs x 8), lunge telegraph (4), lunge (8), hit (4), death (8).
- Brute: idle (4), walk (8 dirs x 6), heavy wind-up (6), slam (8), stagger (4), death (10).
- Spitter: idle (4), walk (8 dirs x 6), spit wind-up (6), projectile spit (6), hit (4), death (8).
- Warden boss: idle (6), walk (8 dirs x 6), charge telegraph (8), charge (10), ground slam (10), phase transition (12), hit (6), death (16).

## 4. Environment asset list

### Tile sets
- Concrete floor: 8 variants + 4 edge/corner transitions.
- Painted hazard floor: 6 variants.
- Metal floor/grating: 6 variants.
- Warehouse floor markings: 8 decal variants.
- Walls: straight, inner/outer corners, door frames, broken sections, window/rail segments.
- Collision geometry is defined separately from tile art.

### Props
- Pallet stacks (3), crates (4), cargo containers (3), shelves (3).
- Forklift (1), parked truck (1), generator (1), fuel drums (3), cable reels (2).
- Security booth (1), barrier gate (1), warning signs (4), floodlights (3), lamps (4).
- Rubble piles (4), broken pipes (3), puddles (3), bloodless residue/chemical stains (6), cables (4).
- Each prop needs base sprite and optional top/occlusion layer where the player can walk behind it.

### Background and atmosphere
- Night sky/ambient backdrop for exterior edge.
- Distant factory silhouettes (3 layers for parallax).
- Fog strips (3), dust motes (1 particle set), light cones (4), lamp glow masks (4).
- World lighting uses additive/subtle overlays; avoid reducing gameplay contrast.

## 5. Combat VFX
- Muzzle flashes: pistol, SMG, shotgun, rifle (4).
- Projectile/tracer: pistol, SMG, shotgun pellets, rifle (4).
- Impact sparks (6-frame loop), enemy hit flash, enemy hit particles (non-gory).
- Dash streak (8), dust puffs (6), shell casings (optional).
- Medkit pickup glow, ammo pickup glow, temporary buff aura.
- Acid projectile and impact decal.
- Brute slam shock ring.
- Warden charge trail, ground impact, phase burst, defeat burst.
- Camera shake profiles: light hit, heavy hit, boss slam.

## 6. UI and icon assets
- Survivor portraits (3), weapon icons (4), pickup icons (3), ability icons (3), status icons (4).
- Buttons/panels are scalable UI shapes; no baked words in textures.
- HUD health, ammo, wave progress, boss health, cooldown and objective states.
- Main menu key art (one 16:9 illustration), results background, pause background.

## 7. Audio inventory
- Music: title/ambient, combat loop, boss loop, results sting.
- SFX: four weapons, reload, dash, player hit, four enemy hit/death sets, four enemy telegraphs, acid spit/impact, pickup, ability, wave transition, boss entrance/phase/defeat, UI.
- Deliver OGG for runtime and WAV masters where available.
- Normalize loudness and document loop points.

## 8. File and atlas conventions

```
assets/
  source/
    characters/survivors/{scout,tank,medic}/
    characters/enemies/{drifter,runner,brute,spitter,warden}/
    environment/tiles/
    environment/props/
    environment/backgrounds/
    vfx/
    ui/
    audio/
  runtime/
    atlases/
    maps/
    audio/
  metadata/
    atlas/
    animation/
    collision/
    provenance/
```

File names: lowercase snake_case, stable and semantic (e.g. `scout_walk_south.png`, `warehouse_concrete_01.png`, `vfx_muzzle_smg_01.png`). Atlas metadata records frame rectangles, frame order, pivot, direction, FPS, loop flag, and animation event frames.

## 9. Proof set — first assets to produce

Do not mass-produce until these are reviewed:
1. Scout complete 8-direction idle + walk + fire sample.
2. Drifter idle + 8-direction walk + swipe sample.
3. One 64x64 concrete floor tile family (minimum 8 variants).
4. One pallet stack, one cargo crate, one generator, one floodlight.
5. One muzzle flash, projectile trail, hit effect, and dash effect.
6. One 1280x720 Greyline Depot gameplay composition showing intended scale and contrast.

Proof-set acceptance:
- Silhouette remains readable at 50% and 25% scale.
- Feet pivot remains stable across frames (no foot sliding caused by inconsistent registration).
- No cropped limbs/weapon muzzle in any frame.
- 8-direction rotations remain visually consistent.
- Player and enemy contrast remains clear over every floor tile.
- Assets have alpha, clean edges, no baked UI text, and documented provenance.
- Imported atlas playback is smooth and memory usage is measured.

## 10. Production gates and evidence

1. Inspect existing repository assets before commissioning or generating replacements.
2. Approve the proof-set prompts and visual direction before bulk generation.
3. Preserve prompts, negative prompts, provider/source, license, source files, hashes, and export settings.
4. Validate dimensions, alpha, frame count, atlas metadata, duplicate frames, and file integrity.
5. Test all sprites in the Android renderer at native scale.
6. Keep a manifest of accepted/rejected assets and reasons.
7. No asset is considered game-ready merely because it was generated; it must pass import and in-game visual review.
