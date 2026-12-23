# ODD ZOMBIES: LAST SHIFT — Game Design Document

**Document status:** Approved production baseline  
**Version:** 1.0  
**Target:** Android landscape, offline single-player  
**Art direction:** Hybrid 2D (painted HD characters + stylized 2D environments + layered lighting/VFX)  
**Camera:** Top-down, 3/4 top-down readability  
**Build policy:** No APK is a delivery candidate until all release gates in this document pass.

## 1. Product definition

A polished, offline, top-down 2D survival-action game. The player is the last active member of a night-shift containment crew in the industrial quarantine district of Greyline. A containment failure has released several infected variants. Each shift is a compact combat challenge: explore a readable arena, kite and fight infected, collect supplies, survive escalating waves, and defeat a shift boss.

**Player promise:** Responsive movement, readable enemies, satisfying weapon feedback, deliberate survival decisions, and a coherent atmospheric world.

**Not the product:** a static HUD mock-up, circles used as character art, a grid-only arena, a multiplayer demo, or an endless feature list with unfinished mechanics.

## 2. Platform and technical target

- Android 6.0+ (API 23+), landscape orientation.
- Offline-first; no account, server, ads, or network permission required for the single-player release.
- Native Android Java renderer is retained for the first rebuild unless profiling proves it cannot meet the target. Rendering uses authored PNG/WebP atlases and tile/prop assets, not primitive shapes as final character art.
- Logical viewport: 1280x720 (16:9); aspect-fit/letterbox with touch coordinates transformed into world/UI space.
- Target 60 FPS on mid-range Android devices; graceful 30 FPS floor on low-end devices.
- Fixed-step simulation (60 Hz) separated from variable render timing.
- All content bundled locally. Audio compressed as OGG; sprite atlases PNG/WebP with alpha.

## 3. Core loop

1. Select a survivor and load into Greyline Depot.
2. Move through an arena using a left virtual stick.
3. Aim using right-side aim control (or optional aim-assist); fire, reload, dash, and use one character ability.
4. Eliminate infected, avoid telegraphed attacks, collect ammo/medical supplies.
5. Complete the wave objective and defeat the elite mutation.
6. Receive a score/rank summary, unlock a cosmetic/record, and continue to the next shift or replay.

## 4. Controls and UX

- Left thumb: 8-way movement stick with dead zone and normalized diagonal speed.
- Right thumb: drag-to-aim stick; aim direction is explicit and independent from movement.
- Fire: hold-to-fire; weapon cadence and recoil are weapon-specific.
- Reload: explicit button; reload can be cancelled by dash or hit (configurable).
- Dash: short invulnerability window only if explicitly balanced; cooldown visible.
- Ability: survivor-specific active skill with cooldown.
- Pause: pause icon and Android Back; pause freezes simulation.
- UI buttons must have touch targets >= 48dp; no critical control overlap on 16:9 and 20:9 screens.
- Settings: master/music/SFX volume, aim assist, haptics, left-handed layout, language-ready strings.

## 5. Survivors

All survivors share a common skeleton/animation contract and distinct silhouettes, palettes, weapon poses, and abilities.

| Survivor | Role | Movement | Passive | Active ability |
|---|---|---:|---|---|
| Scout / Nia Vale | Mobility | Fast | Faster weapon handling | Quickstep dash with shorter cooldown |
| Tank / Bram Holt | Frontline | Slow | Reduced knockback | Brace: brief damage reduction |
| Medic / Imani Cross | Sustain | Medium | Slow out-of-combat recovery | Pulse: small area heal |

No survivor is strictly superior. Stats and cooldowns are data-driven and balance-tested.

## 6. Enemy roster and behavior

- **Drifter:** baseline pursuer; approaches and performs a short telegraphed swipe.
- **Runner:** fragile, fast flanker; winds up before lunging.
- **Brute:** slow armored unit; clear heavy attack tell and high stagger resistance.
- **Spitter:** ranged unit; maintains distance and fires a visible acid projectile with impact decal.
- **Warden (boss):** multi-phase elite with arena telegraphs, summon/charge patterns, health bar, and distinct defeat animation.

AI states: spawn/enter, idle/seek, approach, wind-up, attack, recover, stagger, death. Enemies must avoid stacking into one unreadable point; use separation steering and attack slots. Damage must be communicated by animation, flash, sound, and/or hit VFX.

## 7. Weapons and combat

Release weapon set:
- Service pistol: reliable starter, moderate cadence.
- SMG: high cadence, low per-shot damage.
- Pump shotgun: short-range spread and strong knockback.
- Heavy rifle: slower cadence, piercing rounds.

Combat requirements:
- Aim direction controls projectile direction; target selection is assist only.
- Projectiles have speed, lifetime, collision radius, and weapon-defined damage.
- Muzzle flash, casing/ejection or equivalent, projectile/tracer, hit spark, enemy hit reaction, and death effect are distinct.
- Reload timing and ammo are visible and consistent.
- Damage numbers optional; never substitute for hit reactions.
- Boss phases and telegraphs must be learnable and fair.

## 8. World and level

**Setting:** Greyline Depot, a quarantined industrial logistics site at night.

One complete launch arena, designed as a connected playable space:
- Loading bay / spawn pocket.
- Warehouse aisles with pallet stacks and cargo.
- Generator room with hazard lighting.
- Security checkpoint and blocked service corridor.
- Exterior loading apron visible at map edge.

Environment layers: base floor tiles, decals, collision walls/obstacles, props, foreground occluders, lights/glows, particles. Use authored collision shapes separate from decorative art. Player and enemies sort by foot/pivot Y so actors pass behind/around props naturally.

World target: 3072x2048 world units, 64-unit tile grid, with camera follow, camera bounds, collision, and mild look-ahead. Arena is intentionally bounded for first release.

## 9. Progression and replay

- 5 shifts in the first complete campaign slice; difficulty rises by enemy composition, spawn budget, and boss phase.
- Each shift has a clear objective and wave/boss transition.
- Pickups: ammunition, medkit, temporary damage boost.
- End-of-run summary: shifts cleared, kills, accuracy, damage taken, time survived, score, rank.
- Persist best score, highest shift, settings, and unlock flags locally.
- No paid progression or online dependency.

## 10. Art and animation direction

Hybrid 2D: characters are hand-authored/painted HD sprites with crisp silhouettes and controlled texture; environments are layered 2D painted tiles/props; lighting and effects add depth without 3D gameplay assets.

Visual rules:
- Camera-facing top-down 3/4 view; head/shoulders/weapon readable.
- Character feet/pivot at lower center; consistent scale and lighting direction.
- No emoji faces, circles, placeholder silhouettes, AI-photo collage, or baked-in UI text.
- No gore. Infected are eerie and stylized, suitable for broad teen audiences.
- Palette: midnight navy/charcoal, oxidized steel, muted teal, toxic lime accents, amber hazard light, restrained rust.
- Contrast must preserve enemy/projectile readability over floor art.

## 11. Audio

Original or properly licensed SFX/music only. Required cues: pistol/SMG/shotgun/rifle, reload, dash, player hit, enemy hit/death per class, enemy telegraph, pickup, wave transition, boss entrance/phase/defeat, UI confirm/back, ambient industrial loop. Mix priorities: critical telegraphs > player damage > weapon > ambience/music.

## 12. Architecture

Suggested packages:
- `core`: GameLoop, FixedStepClock, GameState, GameConfig.
- `render`: WorldRenderer, Camera2D, SpriteBatch/Atlas, AnimationPlayer, Lighting/VFX layers.
- `world`: TileMap, CollisionWorld, Prop, SpawnDirector.
- `entities`: Entity, Survivor, Enemy, Projectile, Pickup.
- `combat`: Weapon, DamageSystem, HitResolver, StatusEffect.
- `ai`: EnemyBrain and state implementations.
- `ui`: HUD, VirtualStick, AimStick, Menus, Pause, Results.
- `audio`: AudioBus and cue map.
- `save`: versioned local save repository.

Simulation owns authoritative state. Rendering reads snapshots and never mutates gameplay. Content stats live in JSON or typed data definitions rather than hard-coded drawing code.

## 13. Production phases and gates

### P0 — Design and art bible
Deliver this GDD, asset manifest, visual targets, coordinate conventions, and acceptance tests. Gate: approved baseline.

### P1 — Art proof
Create one survivor, one Drifter, one tile cluster, one prop cluster, and a combat FX sample. Import into a throwaway scene and inspect at native gameplay scale. Gate: user-visible art review; no mass production before this passes.

### P2 — Rendering foundation
Atlas loading, animation playback, camera, tilemap, Y-sort, collision, resolution scaling, frame pacing. Gate: animated player walks around a blocked, detailed arena without visual/collision errors.

### P3 — Player and combat
8-way locomotion, aim, fire, reload, dash, weapon data, projectile collision, damage feedback. Gate: complete combat loop against one enemy.

### P4 — Enemy AI
Drifter/Runner/Brute/Spitter, attack telegraphs, hit/death reactions, spawn director. Gate: each enemy is visually distinct and behaviorally testable.

### P5 — Level, boss, progression
Greyline Depot arena, props, hazards, five shifts, Warden boss, pickups, local save. Gate: full campaign slice playable start-to-results.

### P6 — UX, audio, optimization
Menus, survivor select, HUD, pause, settings, sound, haptics, accessibility and performance. Gate: no blocking bugs; performance target met.

### P7 — QA and release
Automated tests, static asset validation, APK build, install/launch/playtest on physical Android device, screen-ratio checks, soak test, crash review, final checksum. Gate: all release criteria below.

## 14. Release acceptance criteria

- No placeholder circles/primitive-only character art in the release gameplay scene.
- At least 3 survivor visual variants with idle, 8-direction locomotion, aim/fire, reload, dash, hit, and death animation states.
- At least 4 enemy classes plus boss; each has appropriate movement/attack/hit/death states.
- Detailed bounded arena with tiles, props, collision, occlusion, and camera follow.
- Aim direction, firing, projectile collision, reload, damage, death, pickups, wave transitions, and boss defeat work end-to-end.
- Pause truly freezes gameplay; save survives app restart.
- Touch controls work on tested aspect ratios and multitouch.
- No crash in a 20-minute continuous playtest; no P0/P1 gameplay defects.
- 60 FPS target on reference mid-range device; documented results on available devices.
- CI build, APK integrity, package id/version, and SHA-256 verified.
- Physical-device install/launch test recorded. If unavailable, APK must be labelled unverified and not described as release-ready.

## 15. Scope exclusions for this release

Online multiplayer, co-op, accounts, leaderboards, monetization, cloud saves, procedural campaign, and additional maps are explicitly out of scope. These can be considered only after the single-player release is stable.
