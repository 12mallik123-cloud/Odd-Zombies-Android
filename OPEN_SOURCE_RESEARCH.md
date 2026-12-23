# Open-source research and integration decisions

Research date: 2026-12-23  
Target: ODD ZOMBIES: LAST SHIFT, Android, offline single-player, hybrid 2D.

## Candidate codebases inspected

| Repository | Public project focus | License status from repository metadata | Decision |
|---|---|---|---|
| https://github.com/WinaXL/libgdx-z-shooter | Java + LibGDX top-down survival shooter; camera follow, pooled objects, procedural textures and particles | GitHub API currently reports no license | Do not copy code or assets. Use only as a design/architecture reference until a clear license is added. |
| https://github.com/bcompter/Zombie-Rush | Java + LibGDX real-time zombie defense | GitHub API currently reports no license; old project, last push 2016 | Do not copy code/assets. Reference only. |
| https://github.com/shuen-05/Zombie_Survivor_JAVA | LibGDX top-down zombie survival, waves and boss | GitHub API currently reports no license | Do not copy code/assets. Reference only. |
| https://github.com/LibreSprite/LibreSprite | Open-source sprite editor and animation tool | GPL-2.0 | Use as an optional external art-production tool; do not embed its source in the Android game. |

## Art and production tools

- Kenney Top-down Shooter: https://kenney.nl/assets/top-down-shooter — CC0. Includes character/object sprites and a 64x64 tile sheet. Suitable for rapid greybox/prototype integration and selected props; its simple visual style is not sufficient as the final hybrid-HD hero art without repainting/augmentation.
- GDevelop pack mirror/catalog: https://gdevelop.io/asset-store/free/kenney-top-down-shooter-kenney-top-down-shooter — identifies the pack as CC0 and lists 40 assets. This is a secondary catalog, not the original asset authority.
- LibreSprite: https://github.com/LibreSprite/LibreSprite — GPL-2.0 editor; use the application as a tool, not as game runtime code.
- Besprited: https://github.com/veritaware/Besprited — LibreSprite-derived GPL-2.0 editor; use as an optional tool, not as runtime code.

## Engine decision

The current app is a small native Android Canvas implementation. The approved target requires atlas animation, camera/world rendering, collision layers, sprite sorting, particles and robust input. Evaluate a migration to LibGDX on a feature branch rather than expanding the current single-view Canvas renderer. LibGDX framework is Apache-2.0; verify each dependency and asset independently before shipping.

## Legal and provenance rules

1. A public GitHub repository is not automatically open source. No license means no permission to reuse its code or artwork.
2. Do not vendor code from the three unlicensed zombie-game repositories above.
3. Keep third-party asset packs and their license/provenance files together in the repository.
4. Kenney CC0 assets may be used and modified; document the exact pack and date in the in-game credits and asset manifest as a courtesy.
5. Generated artwork is not automatically production-ready: inspect transparency, frame alignment, anatomy consistency, scale and in-game readability before acceptance.
6. Never present a concept illustration or a single sprite as a complete animation set.

## Immediate integration sequence

1. Create a feature branch for the engine migration and preserve the approved design branch.
2. Obtain a licensed CC0 starter pack for environment/props and a first character/enemy proof set.
3. Build an asset import/validation script: dimensions, alpha channel, frame grid, JSON metadata, duplicate-frame check and provenance manifest.
4. Build a LibGDX Android renderer prototype with one animated survivor, one animated infected, a small tiled arena, camera follow and touch movement.
5. Only after that prototype passes build and visual inspection, expand combat, AI, level content and campaign.
