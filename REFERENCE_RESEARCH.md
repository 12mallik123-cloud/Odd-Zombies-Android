# Open-source project and asset research

**Purpose:** Speed up the ODD ZOMBIES rebuild without importing code or art whose reuse rights are unclear.

## Similar game projects reviewed

### WinaXL / libgdx-z-shooter
- Repository: https://github.com/WinaXL/libgdx-z-shooter
- Relevance: top-down Java/LibGDX zombie shooter; useful comparison for entities, camera, spawn loops and combat organization.
- Decision: reviewed as a reference only. No source code or assets were copied because a clear reuse license was not established during review.

### Aunmag / shooter-java
- Repository: https://github.com/Aunmag/shooter-java
- License: Apache License 2.0 in the repository.
- Relevance: Java shooter implementation with movement, projectiles and camera-related code.
- Decision: desktop/OpenGL-oriented structure does not drop into this native Android Canvas project cleanly. No source code was copied; it was used only as a design reference.

## Reusable asset sources imported

- Kenney Topdown (Shooter) Pack — CC0; imported character atlas, pistol/machine-gun sprites and selected floor tiles. See `THIRD_PARTY_ASSETS.md`.
- Riley Gombart, Animated Top-Down Zombie — CC0; imported movement and attack frames.
- Hormelz, 8-Directional 2DHD Character — CC0-1.0; imported Scout walk and ready-idle sheets in all eight directions.

## Tooling decision

- Native Android Canvas remains the runtime renderer so the existing Android project can be reused without introducing an unverified engine migration.
- PNG/WebP sprite sheets are loaded as runtime assets; the Scout's large source sheets are sampled at decode time to reduce bitmap memory.
- The environment available for this build did not include Tiled or LibreSprite, so the current tilemap is assembled and cached by Java code rather than claiming a TMX/LibreSprite workflow.
- A concept-art image was generated for visual direction only; it is not bundled or represented as a finished in-game sprite sheet.

## Reuse policy

A repository being public does not make its code or assets open-source. Future imports require an explicit license review and a source record before they enter the APK.
