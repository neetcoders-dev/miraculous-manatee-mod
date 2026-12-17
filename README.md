# Miraculous Manatee Mod

A NeoForge mod for Minecraft 1.21 that adds manatees, penguins, an evil manatee that hunts at night, and the
**Manatee Springs** biome (a swamp replacement with clear spring pools, kelp beds and magical plants).

- **Manatee**: tame it with kelp, then it grazes kelp and lily pads on its own, gets visibly fatter, and stores
  blubber in a 27-slot belly (shift right-click to open, right-click to sit).
- **Blubber**: the manatee's drop. Stack it into piles and blocks, or fire it from the blubber blaster.
- **Evil manatee**: a monster that walks and swims after players, hops, and occasionally rages.
- **Penguin**: a passive land animal that follows fish.
- **Spacebar notice**: a HUD notice about the spacebar that comes back every time you join a world. Hide it
  with `/remove_notice` (solve a differential equation) or `/disable_spacebar` (also no more jumping). Get
  jumping back with `/restore_jump` (solve another differential equation).
- **Manatee jumpscare**: every 30 seconds of play a random jumpscare image screams at you full screen. Contains
  flashing images. `/jumpscare` shows the settings; `/jumpscare interval <seconds>`, `/jumpscare random`
  (every 1-15 seconds), `/jumpscare off` and `/jumpscare now` change them. Images are every PNG in
  `assets/<namespace>/textures/gui/jumpscares/`, any size (cropped to fill the screen), so resource packs can
  add more; F3+T picks up changes. To add images, put them (JPG, PNG, AVIF, WEBP...) in `jumpscare-originals/`
  and run `.\tools\convert-jumpscares.ps1` (needs ffmpeg): it makes lowercase-named PNGs of at most 1280 px.
- **Manatee Autograder**: every player always carries one; it can't be crafted, dropped, stored or lost on death.
  Right-click to grade whatever is in your first inventory slot. Some submissions explode (including the
  autograder itself), some get eaten, and good grades earn a cookie.
- **Pop quizzes**: every few minutes (server config, default about 5) everyone gets a "POP QUIZ" title and three
  seconds later the autograder grades their first slot, ready or not.
- **Inventory loading bar**: opening your inventory shows a manatee loading bar that races to 99% and then sits there.
- **Terms of Service**: every join, you must scroll to the bottom of the Terms and click Accept. Decline sends you
  back to the top. The text is `assets/miraculousmanatee/terms/terms_of_service.txt`.
- **Manatee CAPTCHA**: chests, barrels and shulker boxes sometimes (25%) ask you to select every square with a
  manatee first (the squares are the jumpscare images). Three failures and the chest stays shut.
- **Neutron star**: a nether star in eight iron blocks. Carrying it slows you to a crawl; drop it and it blasts a
  crater where it lands.

## Building and running

Requirements: JDK 21 (the Gradle wrapper downloads Gradle itself; dependencies come from Maven).

```bash
./gradlew build          # jar in build/libs/
./gradlew runClient      # dev client with the mod loaded
./gradlew runServer      # dedicated server (--nogui)
```

The first build downloads and decompiles Minecraft, which takes a few minutes. If your IDE loses
dependencies, run `./gradlew --refresh-dependencies`. Game files (worlds, logs, configs) go under `run/`.

Mappings are Mojang's official names, made friendlier by Parchment. See
https://github.com/NeoForged/NeoForm/blob/main/Mojang.md for the mapping license.

## Publishing to CurseForge

Publishing is automated by `.github/workflows/publish-curseforge.yml`. Before the first release:

1. Create the mod project on CurseForge and copy its numeric project ID.
2. Create a GitHub Actions environment named `curseforge`.
3. Add `CURSEFORGE_PROJECT_ID` as a repository variable and `CURSEFORGE_API_TOKEN` as a repository secret.
   The token must belong to a CurseForge account with permission to upload files to the project.

To publish, update `mod_version` in `gradle.properties`, then publish a GitHub release whose tag is exactly
`v<mod_version>` (for example, `v1.0.0`). The workflow runs the full build and uploads the release jar. The
GitHub release notes become the CurseForge changelog; GitHub prereleases are uploaded as beta files, while
normal releases are uploaded as release files. GeckoLib and TerraBlender are declared as required projects.

## Where things live

```
src/main/java/net/neetcoders/miraculousmanatee/
  MiraculousManateeMod   entry point: wires registers and configs, provides id(path)
  registry/              ModBlocks, ModItems, ModEntities, ModSounds, ModCreativeTabs, ModEventHandlers
  entity/                Manatee, EvilManatee, Penguin, BlubberProjectile, entity/goal/ AI goals
  block/, item/          block and item classes; item/autograder/Grader.java holds the autograder's grading logic
  worldgen/              biome key, TerraBlender region + surface rules, spring pool feature, config-driven spawns
  config/                ModServerConfig / ModCommonConfig / ModClientConfig (NeoForge ModConfigSpec)
  client/                renderers and client-only event handlers (never referenced from common code)
                         client/spacebar/ (notice, commands, quiz), client/jumpscare/

src/main/resources/
  assets/miraculousmanatee/
    geo/entity/<name>.geo.json, geo/item/<name>.geo.json            GeckoLib models
    animations/entity/<name>.animation.json, animations/item/...    GeckoLib animations
    textures/entity/, textures/block/, textures/item/, textures/gui/ (HUD images)
    sounds.json                                                     sound event -> .ogg mapping
    blockstates/, models/, lang/en_us.json
  data/miraculousmanatee/worldgen/                                  biome, configured/placed features
  data/miraculousmanatee/neoforge/biome_modifier/                   attaches ConfigurableSpringsSpawnsModifier
blockbench/                                                         Blockbench source projects (not shipped)
```

Entity and item renderers use GeckoLib's defaulted models, so assets are found **by registry name**: a new
entity `foo` needs `geo/entity/foo.geo.json`, `textures/entity/foo.png` and
`animations/entity/foo.animation.json`. Export from Blockbench straight to those paths.

### Adding something new

1. **Block/item**: register in `ModBlocks` / `ModItems`, add it to the tab in `ModCreativeTabs`, add
   blockstate/model/texture JSON and an `en_us.json` entry.
2. **Entity**: entity class in `entity/`, register the type in `ModEntities`, attributes and spawn placement in
   `ModEventHandlers`, renderer in `client/renderer/` registered from `ClientEventHandlers`, spawn egg in
   `ModItems`, assets as above.
3. **Config option**: add it to the matching `Mod*Config` class and a `config.miraculousmanatee.*` plus
   `miraculousmanatee.configuration.*` entry in `en_us.json`. Never rename existing keys: that silently
   resets users' config files.

## Configuration

NeoForge writes the config files on first launch and there is an in-game screen (Mods > Miraculous Manatee >
Config) that edits the same TOML values.

| File | Scope | Contents |
| --- | --- | --- |
| `serverconfig/miraculousmanatee-server.toml` (per world) | gameplay | natural spawns per mob (`manatee.*`, `penguin.*`, `evilManatee.*`), blubber blaster cooldown, taming chance, manatee fat/grazing, evil manatee rage, pop quiz interval (`popQuiz.intervalMinutes`, 0 = off), neutron star crater power (`neutronStar.craterPower`, 0 = no crater) |
| `config/miraculousmanatee-common.toml` | shared, non-visual | verbose logging toggle (reserved, unused) |
| `config/miraculousmanatee-client.toml` | client only | render blubber projectiles, spacebar notice hidden / spacebar disabled, jumpscare interval (0 = off) / random 1-15 s interval (all set by the commands too), chest CAPTCHA chance in percent (`chestCaptchaChancePercent`, 0 = off) |

Spawn options take effect after a world restart; the common and client toggles after a game restart, except
the spacebar and jumpscare options, which apply immediately.
