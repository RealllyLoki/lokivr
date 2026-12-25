# LokiVR

VR-style body & hand tracking, a Meta-Quest-like shell, grab & throw, Gorilla-Tag
movement, a Backrooms chase mode, friends, photos and three themes — for
**Minecraft Java 1.21.11 on Fabric**.

| | |
|---|---|
| Mod id | `lokivr` |
| Target | Minecraft 1.21.11 (Fabric), also builds for 1.21.10 |
| Environment | client (jar is safe to have on a server, it just stays idle) |
| License | MIT |
| Mappings | Yarn `1.21.11+build.1` — see the migration note below |

## Build

```bash
./gradlew :mc-1.21.11:build      # -> mc-1.21.11/build/libs/lokivr-0.1.0+1.21.11.jar
./gradlew :mc-1.21.10:build      # -> same tree, 1.21.10 adapter
./gradlew :core:test             # headless engine tests (no Minecraft needed)
python tools/gen_textures.py     # regenerate every texture procedurally
```

## Layout

```
core/       pure Java engine  (config, tracking, physics, minigames, social,
            media, backrooms, networking, themes, texture generation)
mc-common/  Minecraft-facing shared code (keybinds, screens, mixins, packets)
mc-1.21.11/ thin adapter + release jar
mc-1.21.10/ thin adapter
docs/       ARCHITECTURE.md (full design), STONECUTTER.md, OPENXR.md
tools/      gen_textures.py (procedural art), MediaPipeBridge.py (tracking bridge)
```

## Keys

| Key | Action |
|---|---|
| `Insert` | camera + skeleton overlay |
| `Home` | Meta Quest shell |
| `F9` | `VR: ON` / `VR: OFF` (singleplayer) |
| `F2` | take a photo |

## Mappings note (important for 1.21.11)

1.21.11 is the **last obfuscated Minecraft version**. Yarn and Intermediary stop
after it, and 26.1 ships unobfuscated. Migrate to Mojang mappings *before* porting
to 26.1 — `mc-common` and `core` do not change, only the build script and a new
`mc-26.1` adapter module. Details in `docs/ARCHITECTURE.md` §1.2.

## Credits

Engine and design: [Your name]. Built on Fabric Loader 0.18.1 / Fabric API
0.139.5+1.21.11, Loom 1.14.


## Showcase

UI mock'ları (8 ekran × 3 tema):

![LokiVR showcase](docs/gallery/LokiVR-showcase.png)

Tek tek: `docs/gallery/showcase_<ekran>_<tema>.png`
— ekranlar: quest, insert, settings, tablet, backrooms, minigames, friends, photos
— temalar: monochrome, horizon, amber
