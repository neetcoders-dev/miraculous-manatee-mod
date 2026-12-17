# Miraculous Manatee Development

## Environment

- Minecraft 1.21, NeoForge 21.1, and Java 21.
- Use the checked-in Gradle wrapper; do not use a system Gradle installation.
- Do not edit generated files under `build/`.

## Commands

- Build: `./gradlew build`
- Run the development client: `./gradlew runClient`
- Run the dedicated server: `./gradlew runServer`
- Generate data: `./gradlew runData`

Run the narrowest relevant check after a change. Run `./gradlew build` before considering a contribution complete.

## Architecture

- Common code must never reference classes under `client/`.
- Register content through the existing classes under `registry/`.
- Use `MiraculousManateeMod.id(...)` for mod resource locations.
- Keep registry names synchronized with their assets and data files.
- GeckoLib entity and item assets are resolved by registry name.
- Never rename an existing config key; doing so resets users' configuration.
- Prefer data-driven world generation and tags over hard-coded lists.

## Change Guidelines

- Read neighboring implementations before introducing a new pattern.
- Keep changes minimal and avoid speculative abstractions.
- Reuse existing dependencies; do not add one without justification.
- Update `en_us.json` for user-visible names and configuration options.
- Keep Blockbench source files under `blockbench/`.
- Do not commit files produced under `run/`, `build/`, or `repo/`.

## Definition of Done

- Code compiles with Java 21.
- `./gradlew build` passes.
- Client-only code remains isolated.
- Required models, textures, translations, and data files are present.
- Documentation is updated when behavior or development commands change.
# CLAUDE.md

Repository map for AI assistants. Read this before exploring so you can go straight to the right file.
See `README.md` for the player-facing description, config table, and "adding something new" recipes.

## KEEP THIS FILE CURRENT

**Whenever you make a significant change, update this file in the same commit.** Significant means:
adding, removing, renaming or moving a Java class, package, resource folder, registered block/item/entity,
config key, worldgen feature, dependency, Gradle task, or CI step. Also update it when a workflow rule below
stops being true. Keep entries short: one line per file or folder, saying what it owns. Do not duplicate
README content; link to it. Update `README.md` too when the change is player- or contributor-visible.

## What this is

NeoForge mod for Minecraft 1.21 (`neo_version` 21.1.150). Mod id `miraculousmanatee`, base package
`net.neetcoders.miraculousmanatee`. Adds manatees, an evil manatee, penguins, blubber items/blocks, the
Manatee Springs biome (replaces vanilla swamp via TerraBlender), and five magical spring plants.
Dependencies: GeckoLib (entity/item models + animations) and TerraBlender (biome placement). Versions live
in `gradle.properties`. There are no unit tests or gametests; verification is `./gradlew build` and playtesting.

## Build and run

```bash
./gradlew build          # jar in build/libs/, also what CI runs (.github/workflows/build.yml)
./gradlew runClient      # dev client
./gradlew runServer      # dedicated server, --nogui
./gradlew runData        # datagen into src/generated/resources (currently unused, folder absent)
```

Java 21 toolchain is auto-provisioned (foojay). The Gradle launcher itself needs a modern JDK on `JAVA_HOME`.
First build decompiles Minecraft (minutes). `run/`, `build/`, `.gradle/`, `.idea/` are gitignored.
`.github/workflows/publish-curseforge.yml` builds and uploads the jar when a GitHub release named for the
current `mod_version` is published; setup and release instructions are in README.md.
`src/main/templates/META-INF/neoforge.mods.toml` is a template; `${...}` placeholders are filled from
`gradle.properties` by the `generateModMetadata` task. Edit the template, never the generated copy.

## Source layout (`src/main/java/net/neetcoders/miraculousmanatee/`)

| Path | Owns |
| --- | --- |
| `MiraculousManateeMod.java` | Entry point. Registers all `DeferredRegister`s and the three configs. `id(path)` builds mod `ResourceLocation`s. |
| `registry/ModBlocks.java` | `blubber_pile`, `blubber_block`, five spring plants (`luminous_cattail`, `mistveil_fern`, `springheart_bloom`, `azure_dewcap`, `moonlit_lotus`) via `registerSpringPlant`. |
| `registry/ModItems.java` | `blubber`, `blubber_blaster`, `manatee_autograder`, `neutron_star`, block items for every block, three spawn eggs. |
| `registry/ModSounds.java` | Sound events (`manatee_jumpscare`); the .ogg files are mapped in `sounds.json`. |
| `registry/ModEntities.java` | `manatee` (WATER_CREATURE), `evil_manatee` (MONSTER), `penguin` (CREATURE), `blubber_projectile`. |
| `registry/ModCreativeTabs.java` | Single tab `main`; contents are added in `ModEventHandlers`. |
| `registry/ModEventHandlers.java` | Mod-bus events: manatee belly `ItemHandler` capability, entity attributes, spawn placements, creative tab contents. |
| `entity/Manatee.java` | Tameable water animal: kelp taming, grazing, fat level, 27-slot belly inventory, sit. |
| `entity/EvilManatee.java` | Hostile amphibious monster. Dual navigation (water/ground) swapped per tick, custom move control, hop, rage. Large javadoc explains pathfinding. |
| `entity/Penguin.java` | Passive land animal, follows fish. |
| `entity/BlubberProjectile.java` | Projectile fired by the blubber blaster. |
| `entity/goal/ManateeGrazeGoal.java` | AI goal: find reachable water plant, travel, eat. Javadoc documents the phase lifecycle. |
| `block/BlubberPileBlock.java` | Snow-layer style pile; full pile becomes `BlubberBlock`. |
| `block/BlubberBlock.java` | Solid blubber block. |
| `item/BlubberBlasterItem.java` | GeckoLib-animated gun, cooldown from server config. |
| `item/NamedBlockItem.java` | BlockItem with its own item translation key. |
| `item/ManateeAutograderItem.java` | Right-click: `gradeFirstSlot` (shared with `PopQuiz`) builds a `Submission` from inventory slot 0 (can be the autograder itself; plus dimension and health), shows the `Grade` in chat, then eats or confiscates (throws on the ground) the submitted stack (never the autograder) / gives the reward item if asked, then explodes (no block damage) if asked. Catches grader exceptions. Refuses Q-drops. No recipe (uncraftable). |
| `item/AutograderBinding.java` | Game-bus events that bind one autograder to every player: given on join and re-given within a second if missing, toss cancelled, kept out of death drops, swept back out of closed containers, blocked from item frames, armor stands, allays and decorated pots. |
| `item/autograder/` | `Submission`, `Grade` (3-arg short form, or with `rewardItemId`/`eatsHomework`/`confiscatesHomework`) records and `Grader.grade` (first-match `if` rules, then score modifiers; deliberately silly, the "curve" is intentionally broken). Plain Java, no Minecraft imports. |
| `item/PopQuiz.java` | Server tick timer: every `popQuiz.intervalMinutes` (randomised +-50%) titles "POP QUIZ" to every player, then grades their slot 0 three seconds later via `ManateeAutograderItem.gradeFirstSlot`. |
| `item/NeutronStarItem.java` | Slowness IV while carried (`inventoryTick`); as a dropped item, one TNT-style crater explosion on first ground contact (`craterPower`), immune to explosions. Recipe: nether star in 8 iron blocks. |
| `worldgen/ModWorldgen.java` | Registers biome modifier codec and `spring_pool` feature; registers TerraBlender region + surface rules in common setup. |
| `worldgen/ModBiomes.java` | `MANATEE_SPRINGS` biome resource key. |
| `worldgen/ModOverworldRegion.java` | TerraBlender region: vanilla layout with swamp replaced by Manatee Springs. |
| `worldgen/ModSurfaceRules.java` | Surface blocks for the biome (sand/gravel/clay beds, moss shoreline). |
| `worldgen/ConfigurableSpringsSpawnsModifier.java` | Biome modifier that reads natural spawns from server config. |
| `worldgen/feature/SpringPoolFeature.java` | Carves bowl-shaped spring pools with a bubble column vent. |
| `config/ModServerConfig.java` | Per-world gameplay: spawn settings per mob (`SpawnConfig` helper), blaster cooldown, taming, fat/grazing, rage, `popQuiz.intervalMinutes`, `neutronStar.craterPower`. |
| `config/ModCommonConfig.java` | `enableVerboseLogging` (reserved, unused). |
| `config/ModClientConfig.java` | `renderBlubberProjectile`, `spacebarNoticeHidden`, `spacebarDisabled`, `jumpscareIntervalSeconds`, `jumpscareRandomInterval`, `chestCaptchaChancePercent` (all but the last are written at runtime by commands). |
| `client/ClientEventHandlers.java` | Client mod-bus: registers entity renderers, HUD layers (spacebar notice, then jumpscare on top) and the `JumpscareImages` reload listener. `Dist.CLIENT` only. |
| `client/spacebar/SpacebarNotice.java` | Notice HUD layer (shown again on every world join), `/disable_spacebar`, `/remove_notice` and `/restore_jump` client commands, jump suppression. Opens the quiz one tick after the command. |
| `client/spacebar/DiffEqQuizScreen.java` | Quiz screen for `/remove_notice` and `/restore_jump` (`Purpose` enum picks title, prompt and what a correct answer does). Counts wrong attempts (difficulty = attempts / 2), special replies, unhelpful hints, a deliberately off-by-one hint after 8 misses, equation drawn at 1.75x. |
| `client/spacebar/DiffEqGenerator.java` | Plain-Java random initial-value problems with integer answers; `next(difficulty)` widens ranges (capped at 5); rare word-answer "neutron star" question from difficulty 3. |
| `client/jumpscare/ManateeJumpscare.java` | Tick timer (fixed `jumpscareIntervalSeconds` or random 1-15 s), cover-fit full-screen HUD layer, scream, and the `/jumpscare` client command (`interval`, `random`, `off`, `now`, no args = status). |
| `client/jumpscare/JumpscareImages.java` | Reload listener: every PNG under `textures/gui/jumpscares/` in any namespace, any size (read from the PNG header), rescanned on F3+T; `pick()` avoids repeats. |
| `client/loading/FakeLoadingBar.java` | Overlays a 1.5-3 s loading bar (races to 99%, then stalls) on the survival and creative inventory; swallows input except Escape. |
| `client/terms/` | `TermsOfService` opens `TermsOfServiceScreen` on every join: text from `assets/miraculousmanatee/terms/terms_of_service.txt`, Accept only after scrolling to the bottom, Decline scrolls back to the top, Escape ignored. |
| `client/captcha/` | `ManateeCaptcha` swaps chest/barrel/shulker screens (`chestCaptchaChancePercent`) for `ManateeCaptchaScreen`: 3x3 grid of jumpscare images and vanilla block decoys, one fake failure, three strikes closes the container. |
| `client/ClientConfigScreenHooks.java` | Registers the NeoForge config screen; called from the entry point behind a client check. |
| `client/renderer/*Renderer.java` | GeckoLib renderers. `EvilManateeRenderer` reuses the manatee geo/animations with an alt texture plus glow mask layer. |

**Rule:** nothing in `client/` may be referenced from common code except through the `FMLEnvironment.dist`
guard in the entry point, or the dedicated server crashes.

## Resources (`src/main/resources/`)

```
assets/miraculousmanatee/
  geo/entity/{manatee,penguin}.geo.json        GeckoLib models (evil_manatee shares manatee)
  geo/item/blubber_blaster.geo.json
  animations/entity/{manatee,penguin}.animation.json
  animations/item/blubber_blaster.animation.json
  textures/entity/  manatee, penguin, evil_manatee, evil_manatee_glowmask
  textures/block/   one png per plant + blubber_block
  textures/item/    blubber, blubber_blaster, manatee_autograder, neutron_star (placeholder) (16x16)
  textures/gui/     spacebar_notice (512x256), jumpscares/ (any number of PNGs, any size; made by tools/convert-jumpscares.ps1)
  sounds.json       manatee_jumpscare -> vanilla ghast screams
  terms/terms_of_service.txt   Terms of Service text, plain text, blank line = paragraph break
  blockstates/, models/block/, models/item/     one json per block / item
  lang/en_us.json   all names + config.miraculousmanatee.* and miraculousmanatee.configuration.* keys
data/miraculousmanatee/
  worldgen/biome/manatee_springs.json
  worldgen/configured_feature/  magical_spring_plants, spring_azalea_tree, spring_pool
  worldgen/placed_feature/      dense_kelp, magical_spring_plants, spring_pool, trees_manatee_springs
  neoforge/biome_modifier/configurable_springs_spawns.json   attaches the config-driven spawn modifier
  recipe/blubber_block.json, recipe/neutron_star.json
data/minecraft/tags/worldgen/biome/   is_overworld, spawns_warm_variant_frogs (adds the biome to vanilla tags)
```

GeckoLib assets are resolved **by registry name** (`DefaultedEntityGeoModel`). A new entity `foo` needs
`geo/entity/foo.geo.json`, `animations/entity/foo.animation.json`, `textures/entity/foo.png`.

`blockbench/` holds Blockbench source projects (`.bbmodel`, not shipped; excluded by `build.gradle`).
Export from there directly to the asset paths above.

`tools/convert-jumpscares.ps1` (needs ffmpeg) turns images in the git-ignored `jumpscare-originals/` into lowercase-named
PNGs, max 1280 px, in `textures/gui/jumpscares/`. Resource file names must be lowercase and textures must be PNG.

## Conventions and gotchas

- Registry names are snake_case and must match asset file names and `en_us.json` keys exactly.
- Config keys are user-facing TOML. **Never rename an existing key**; it silently resets user configs.
  Every new key needs both a `config.miraculousmanatee.<key>` and a `miraculousmanatee.configuration.<key>`
  lang entry.
- Spawn settings apply after world restart; common/client toggles after game restart, except the spacebar and
  jumpscare keys, which apply immediately. Config values written from code (`set` + `save`) must not use
  `gameRestart()`, or `get()` keeps returning the old cached value.
- Worldgen JSON is hand-written, not datagen. Keep `configured_feature` and `placed_feature` ids in sync
  with the biome json.
- Mappings are Mojang official + Parchment. Use Mojang names when searching vanilla code.
- Commit messages: plain descriptive subject. Do not add a `Co-Authored-By` trailer (owner preference).

## Checklist for common changes

Follow the README "Adding something new" section, then update the tables above. Quick reference:

- **Block/item**: `ModBlocks`/`ModItems` -> `ModEventHandlers.onBuildCreativeTabContents` -> blockstate,
  block model, item model, texture -> `en_us.json`.
- **Entity**: `entity/` class -> `ModEntities` -> attributes + spawn placement in `ModEventHandlers` ->
  renderer in `client/renderer/` registered in `ClientEventHandlers` -> spawn egg in `ModItems` -> geo,
  animation, texture -> `en_us.json` -> optional spawn config in `ModServerConfig` and the spawns modifier.
- **Config option**: matching `Mod*Config` class -> two lang keys -> read it where used (never cache at
  class-load time; configs load after registration).
- **Worldgen**: feature class under `worldgen/feature/` registered in `ModWorldgen`, JSON under
  `data/.../worldgen/`, reference from `manatee_springs.json`.
