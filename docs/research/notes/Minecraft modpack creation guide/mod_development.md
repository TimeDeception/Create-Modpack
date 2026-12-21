# Getting Started with Minecraft Java Mod Development (NeoForge 1.21.1 focus, Fabric for comparison)

Research date: 2026-12-21. Version numbers were pulled live from official Maven repositories, meta APIs, and the Modrinth/GitHub APIs where noted. Context: the newest Minecraft release is **26.4.1** ([Fabric meta API, game versions](https://meta.fabricmc.net/v2/versions/game)). Minecraft now uses year-based version numbers (26.x), and NeoForge publishes 26.4.1 betas (`26.4.1.x-beta`) ([NeoForged Maven metadata](https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml)). 1.21.1 is therefore an older but still very active target.

## Loader landscape (late 2026): which loader for 1.21.1, and multiloader options

### Takeaway
For 1.21.1, NeoForge is the leading loader. It has the most 1.21.1 mods on Modrinth (about 23.8k, against about 21.3k for Fabric), and Create 6 for 1.21.1 ships only for NeoForge. Legacy Forge and Quilt are small players on 1.21.1. Teams that want to support several loaders use Architectury or MultiLoader-Template. Sinytra Connector, which runs Fabric mods on NeoForge, is still active, but its current releases target 26.x.

### Cited Findings
- Modrinth search counts of mods tagged for game version 1.21.1, queried 2026-12-21: NeoForge **23,767**, Fabric **21,267**, Forge **5,991**, Quilt **5,160**. Modrinth's tags overlap (many Quilt mods are Fabric mods also tagged Quilt), and CurseForge is not included. — [Modrinth API search](https://api.modrinth.com/v2/search?facets=[["project_type:mod"],["categories:neoforge"],["versions:1.21.1"]])
- Modrinth modpack counts by game version: 1.20.1 **7,406**, 1.21.1 **5,383**, 1.21.11 **3,034**, 26.1.2 **1,437**. 1.21.1 is the second-largest modpack target, behind only 1.20.1. — [Modrinth API search](https://api.modrinth.com/v2/search?facets=[["project_type:modpack"],["versions:1.21.1"]])
- Create's 1.21.1 builds are **NeoForge-only**. The latest is `6.0.10+mc1.21.1` (loaders: `neoforge`, published 2026-04-21). Create's 1.20.1 builds support both Forge and NeoForge. — [Modrinth API: Create versions](https://api.modrinth.com/v2/project/create/version)
- The Fabric port of Create ("create-fabric") is still on 1.20.1 only. Its latest build is `6.0.8.1+build.1744-mc1.20.1` (fabric/quilt, 2025-12-02). — [Modrinth API: Create Fabric versions](https://api.modrinth.com/v2/project/create-fabric/version)
- NeoForge 26.1 was released 2026-03-24. A NeoForge team member wrote that "there are strong indications that 26.1 will be the next stable modding version, replacing 1.21.1", and described this as a personal educated guess rather than an official statement. — [NeoForged blog: NeoForge for Minecraft 26.1](https://neoforged.net/news/26.1release/)
- NeoForge is still publishing 1.21.1 builds: the latest is **21.1.268**, and the official 1.21.1 MDK was updated on 2026-12-20 and pins `neo_version=21.1.268`. — [NeoForged Maven metadata](https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml); [MDK-1.21.1-ModDevGradle gradle.properties](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle)
- The NeoForge docs mark the "1.21 - 1.21.1" docs version as no longer maintained, and the current docs version is 26.1. — [NeoForge docs 1.21.1 Getting Started](https://docs.neoforged.net/docs/1.21.1/gettingstarted/)
- A third-party 2026 guide recommends NeoForge for new modpacks and new mod development. It describes Forge as having the largest historical library but slowing development, and Fabric as the lightweight, performance-focused option (Sodium, Lithium, FerriteCore). This is a blog source of moderate reliability. — [tech-insider.org: Forge vs Fabric vs NeoForge 2026](https://tech-insider.org/forge-vs-fabric-vs-neoforge-2026/)
- Sinytra Connector ("A compatibility layer that allows running Fabric mods on NeoForge") is not archived, and its GitHub repo was last pushed on 2026-11-27. Its newest Modrinth builds are `3.0.0-beta.7+26.1.2` and `3.1.0-beta.4+26.2` (NeoForge, 2026-10-30). It needs the companion **Forgified Fabric API**, whose latest build is `0.161.0+26.2+4.0.2`. — [GitHub API: Sinytra/Connector](https://github.com/Sinytra/Connector); [Modrinth API: connector](https://api.modrinth.com/v2/project/connector/version); [Modrinth API: forgified-fabric-api](https://api.modrinth.com/v2/project/forgified-fabric-api/version)
- **Architectury API** is current. Version 23.3.4 was released for both NeoForge and Fabric on 26.4.1 (2026-12-19). — [Modrinth API: architectury-api](https://api.modrinth.com/v2/project/architectury-api/version)
- **MultiLoader-Template** (by jaredlll08) has a dedicated `1.21.1` branch, plus branches up to `26.1.1`. Its default branch is `26.4.1`, last pushed 2026-12-19. — [GitHub: jaredlll08/MultiLoader-Template](https://github.com/jaredlll08/MultiLoader-Template)
- Mods built for one loader do not run on another, and a Minecraft instance runs exactly one loader. Bridges such as Connector exist but do not cover everything. — [tech-insider.org](https://tech-insider.org/forge-vs-fabric-vs-neoforge-2026/)

### Inferences
- Several factors keep 1.21.1 a common modpack target. Create 6 and its large addon ecosystem are NeoForge 1.21.1-only. NeoForge 1.21.1 is still being patched (21.1.268). There are many 1.21.1 modpacks (5.4k). Newer versions (1.21.2 to 26.x) broke many APIs, including the 26.1 removal of obfuscation and renames such as `GuiGraphics` to `GuiGraphicsExtractor`, which slowed ports.
- For a beginner targeting a 1.21.1 / Create-style pack, start with NeoForge using ModDevGradle. Choose Fabric only when the audience is Fabric performance or client-side packs.
- Multiloader setup: MultiLoader-Template keeps a `common` module that compiles against vanilla, with thin `fabric`/`neoforge` modules and no runtime dependency. Architectury adds a runtime API library that users must install. Both add Gradle complexity, so beginners should learn on a single loader first.

### Gaps
- No authoritative CurseForge loader-share statistics for 1.21.1 were found. The Modrinth counts above are a proxy.
- I could not confirm from the two newest builds whether Sinytra Connector still ships 1.21.1 builds or what its last 1.21.1 version is. Check https://modrinth.com/mod/connector with a 1.21.1 filter.
- Quilt's current development status (whether it is still actively developed in late 2026) was not verified.
- The state of legacy Forge (MinecraftForge) on 1.21.x and 26.x was not verified from primary sources.

## Toolchain: JDK, IDE, Gradle, NeoForge ModDevGradle vs NeoGradle, MDKs, Fabric Loom

### Takeaway
For 1.21.1, install a **64-bit Java 21 JDK** and **IntelliJ IDEA**. Start from the official **MDK-1.21.1-ModDevGradle** template, which pins NeoForge 21.1.268, ModDevGradle 2.0.151, and Parchment 2024.11.17. On Fabric, use the template generator at fabricmc.net/develop/template with Loom. Newer Minecraft versions (26.1+) need Java 25.

### Cited Findings
- NeoForge 1.21.1 needs a 64-bit **Java 21 JDK**, and Microsoft's OpenJDK builds are recommended. "Minecraft does not support 32-bit JVMs." — [NeoForge docs: Getting Started (1.21.1)](https://docs.neoforged.net/docs/1.21.1/gettingstarted/)
- IntelliJ IDEA and Eclipse are the officially supported IDEs. Other IDEs work, but source browsing is only supported in IntelliJ and Eclipse. The first Gradle import can take up to an hour because it downloads and decompiles Minecraft. — [NeoForge docs: Getting Started](https://docs.neoforged.net/docs/1.21.1/gettingstarted/)
- There are two official MDK flavors, each a GitHub template ("Use this template"): **ModDevGradle** and **NeoGradle**. — [NeoForge docs: Getting Started](https://docs.neoforged.net/docs/1.21.1/gettingstarted/); [NeoForgeMDKs/MDK-1.21.1-ModDevGradle](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle); [NeoForgeMDKs/MDK-1.21.1-NeoGradle](https://github.com/NeoForgeMDKs/MDK-1.21.1-NeoGradle)
- Contents of the current 1.21.1 MDK (ModDevGradle flavor):
  - `plugins { id 'net.neoforged.moddev' version '2.0.151' }`
  - `java.toolchain.languageVersion = JavaLanguageVersion.of(21)`
  - a Parchment block
  - run configs `client`, `server`, `gameTestServer`, and `data`, with datagen output to `src/generated/resources/`
  - `gradle.properties`: `minecraft_version=1.21.1`, `neo_version=21.1.268`, `parchment_minecraft_version=1.21.1`, `parchment_mappings_version=2024.11.17`, `loader_version_range=[1,)`, `mod_license=All Rights Reserved` (the default, which you should change)
  - Gradle settings: `org.gradle.configuration-cache=true`, `org.gradle.caching=true`

  — [MDK-1.21.1-ModDevGradle build.gradle / gradle.properties](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle)
- Latest plugin releases (Maven, 2026-12-21): ModDevGradle **2.0.151**; NeoGradle userdev **7.1.39**. — [NeoForged Maven: moddev plugin](https://maven.neoforged.net/releases/net/neoforged/moddev/net.neoforged.moddev.gradle.plugin/maven-metadata.xml); [NeoForged Maven: NeoGradle userdev](https://maven.neoforged.net/releases/net/neoforged/gradle/userdev/maven-metadata.xml)
- NeoForge 26.1+ requires **Java 25** and **Gradle 9.1.0+**. — [NeoForged blog 26.1](https://neoforged.net/news/26.1release/)
- Mod name and version go in `gradle.properties`, and you edit `build.gradle` only if you know what you are doing. `gradlew build` writes `<archivesBaseName>-<version>.jar` to `build/libs`. NeoGradle docs: https://docs.neoforged.net/neogradle/docs/ — [NeoForge docs: Getting Started](https://docs.neoforged.net/docs/1.21.1/gettingstarted/)
- Fabric: the **Template Mod Generator** at https://fabricmc.net/develop/template/ produces a project zip from the mod name, package, and Minecraft version, with optional Kotlin and data generation. Loom and dependency versions are listed at https://fabricmc.net/develop/. The Fabric docs currently default to Minecraft 26.4.1 and offer older versions back to 1.20.4 in a version selector. — [Fabric docs: Creating a Project](https://docs.fabricmc.net/develop/getting-started/creating-a-project)
- Current Fabric versions: Fabric Loader **0.20.1** (stable); Fabric API for 1.21.1 **0.116.19+1.21.1**; latest Loom plugin release **1.20.2**. — [Fabric meta: loader](https://meta.fabricmc.net/v2/versions/loader); [Fabric Maven: fabric-api](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml); [Fabric Maven: loom plugin](https://maven.fabricmc.net/fabric-loom/fabric-loom.gradle.plugin/maven-metadata.xml)

### Inferences
- Beginners should choose ModDevGradle. It is the default first MDK listed in the docs, the 1.21.1 MDK is actively maintained with it, and it is simpler than NeoGradle. NeoGradle mainly matters for older projects or complex multi-project builds.
- Use the Gradle wrapper (`./gradlew`) that ships in the MDK rather than a system Gradle install. Set IntelliJ's Gradle JVM to JDK 21 for 1.21.1 projects. Developers who work on both 1.21.1 and 26.x need both JDK 21 and JDK 25 installed.

### Gaps
- The neoforged.net project generator (mentioned in the brief as "MDK generator at neoforged.net") could not be confirmed. The 1.21.1 Getting Started page links only the GitHub MDK templates. Check https://neoforged.net/mod-generator/ manually.
- The IntelliJ **Minecraft Development** plugin (by the minecraft-dev team), which provides project wizards and Mixin/AT support, was not verified from a primary source in this session.
- The Loom version appropriate for 1.21.1 specifically (versus the latest, 1.20.2) and its Gradle requirements were not verified. Use the version that the template generator emits for 1.21.1.

## Project anatomy: mods.toml, main class, event buses, registries, datagen, data components, networking, sides, configs

### Takeaway
A NeoForge 1.21.1 mod is built from a few parts:
- `neoforge.mods.toml` metadata file
- a single `@Mod` class whose constructor receives the mod `IEventBus`
- `DeferredRegister`s attached to that bus
- event handlers on the mod bus or the game bus (`NeoForge.EVENT_BUS`)
- datagen providers registered in `GatherDataEvent`
- record-based `CustomPacketPayload` networking
- `ModConfigSpec` configs
- strict separation of client-only code

### Cited Findings
**Metadata (`neoforge.mods.toml`)**
- Location: `src/main/resources/META-INF/neoforge.mods.toml`. Required top-level keys: `modLoader="javafml"`, `loaderVersion` (currently `1` for javafml), and `license`. Each `[[mods]]` entry needs `modId` and optionally `version` (for example `${file.jarVersion}`), `displayName`, `description`, `logoFile`, and `authors`. Dependencies are declared as `[[dependencies.<modid>]]` with `type` (`required` / `optional` / `incompatible` / `discouraged`), `versionRange`, `ordering`, and `side`. Mixins go in `[[mixins]] config=...` and access transformers in `[[accessTransformers]] file=...`. — [NeoForge docs: Mod Files](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles)
- In the ModDevGradle MDK, the TOML file actually lives at `src/main/templates/META-INF/neoforge.mods.toml`. A `generateModMetadata` task expands `${mod_id}`-style properties from `gradle.properties` and runs on every IDE sync. — [MDK-1.21.1-ModDevGradle build.gradle](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle)
- Properties in `gradle.properties`: `mod_id`, `mod_name`, `mod_version`, `mod_license`, `mod_authors`, `mod_description`, `mod_group_id`, `minecraft_version`, `neo_version`, and version ranges. If you change `mod_id`, you must update the `@Mod` annotation by hand. — [NeoForge docs: Mod Files](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles)

**Main class**
- The entry class is annotated `@Mod("modid")` and must have exactly one public constructor. The constructor can take, in any order, `IEventBus` (the mod bus), `ModContainer`, `FMLModContainer`, and `Dist`. `@Mod(value=..., dist = Dist.CLIENT)` makes a client-only entry class. — [NeoForge docs: Mod Files](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles)
- The 1.21.1 MDK ships three classes: `ExampleMod.java`, `ExampleModClient.java`, and `Config.java`. — [GitHub: MDK source tree](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle/tree/main/src/main/java/com/example/examplemod)

**Event buses**
- **Game bus**: `NeoForge.EVENT_BUS` carries gameplay events and supports priorities. The **mod bus** is passed to the constructor and carries `IModBusEvent`s, many of them lifecycle events that run in parallel, where priorities are ignored.
- Handlers are registered with `addListener(Class::method)`, with `@SubscribeEvent` plus `register(...)`, or automatically with `@EventBusSubscriber(modid=..., bus=Bus.MOD, value=Dist.CLIENT)`. The default bus is the game bus.
- Lifecycle order: `FMLConstructModEvent` → registry events → `FMLCommonSetupEvent` → `FMLClientSetupEvent` / `FMLDedicatedServerSetupEvent` → `FMLLoadCompleteEvent`. Use `event.enqueueWork(...)` to get back onto the main thread.

  — [NeoForge docs: Events (1.21.1)](https://docs.neoforged.net/docs/1.21.1/concepts/events)

**Registries**
- `DeferredRegister.create(BuiltInRegistries.BLOCK, MOD_ID)` creates a register. `register("name", () -> new Block(...))` returns a `DeferredHolder` (a `Supplier`). Attach the register in the constructor with `BLOCKS.register(modBus)`. Under the hood this wraps `RegisterEvent`. — [NeoForge docs: Registries](https://docs.neoforged.net/docs/1.21.1/concepts/registries)
- Item helpers: `DeferredRegister.createItems(MOD_ID)` returns `DeferredRegister.Items`, which offers `registerItem(name, factory, props)`, `registerSimpleItem(name)`, and `registerSimpleBlockItem(name, block)`. `Item.Properties` covers `stacksTo`, `durability`, `rarity`, `food`, `fireResistant`, and similar.
- To add to vanilla creative tabs, listen for `BuildCreativeModeTabContentsEvent` on the mod bus. It fires only on the logical client. For a custom tab, register a `CreativeModeTab` built with `CreativeModeTab.builder()` (title, icon, `displayItems`) in a `DeferredRegister<CreativeModeTab>`.

  — [NeoForge docs: Items (1.21.1)](https://docs.neoforged.net/docs/1.21.1/items/)

**Data components**
- Items carry default data components, and each `ItemStack` has its own component map accessed with `get` / `set` / `remove`. For example, two swords can have different durability. — [NeoForge docs: Items](https://docs.neoforged.net/docs/1.21.1/items/)

**Data generation**
- Register providers in `GatherDataEvent` on the mod bus and gate each one with `event.includeClient()` (assets) or `event.includeServer()` (data). Output defaults to `src/generated/resources`. The providers are:

  | Output | Provider | Side |
  |---|---|---|
  | Block states and models | `BlockStateProvider` | client |
  | Item models | `ItemModelProvider` | client |
  | Translations | `LanguageProvider` | client |
  | Recipes (`buildRecipes(RecipeOutput)`) | `RecipeProvider` | server |
  | Loot tables | `LootTableProvider` | server |
  | Tags (`addTags`) | `TagsProvider` subclasses | server |

  — [NeoForge docs: Resources / Data Generation](https://docs.neoforged.net/docs/1.21.1/resources/)
- The MDK's `data` run passes `--mod <id> --all --output src/generated/resources/ --existing src/main/resources/`, and the generated directory is added as a resource source dir. — [MDK build.gradle](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle)

**Networking**
- A payload is a record that implements `CustomPacketPayload`, with a `Type` (a `ResourceLocation`) and a `StreamCodec` (for example `StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ..., MyData::new)`).
- Payloads are registered in `RegisterPayloadHandlersEvent` with `event.registrar("1").playToClient` / `playToServer` / `playBidirectional` (and the matching `configuration*` / `common*` variants).
- Send with `PacketDistributor.sendToServer`, `sendToPlayer`, `sendToPlayersTrackingChunk`, or `sendToAllPlayers`.
- Handlers run on the main thread by default. `executesOn(HandlerThread.NETWORK)` with `context.enqueueWork` is the alternative.
- Size limits: up to 1 MiB to clients, under 32 KiB to the server.

  — [NeoForge docs: Payloads (1.21.1)](https://docs.neoforged.net/docs/1.21.1/networking/payload)

**Sides**
- **Physical side** (`Dist`, `FMLEnvironment.dist`): client JAR versus dedicated server JAR. **Logical side**: `level.isClientSide()`. Run game logic only when `isClientSide()` is false.
- Referencing `net.minecraft.client` classes on a dedicated server causes `NoClassDefFoundError` / `ClassNotFoundException`, one of the most common modding errors. Always test on a dedicated server.
- Put client-only code in `@Mod(dist = Dist.CLIENT)` classes or `@EventBusSubscriber(value = Dist.CLIENT)` classes.

  — [NeoForge docs: Sides](https://docs.neoforged.net/docs/1.21.1/concepts/sides); [NeoForge docs: Events](https://docs.neoforged.net/docs/1.21.1/concepts/events)

**Configs**
- Build a config with `ModConfigSpec.Builder`, using `push` / `pop` for sections, `define`, `defineInRange`, `defineEnum`, and `defineList`, plus `comment` / `translation` / `worldRestart`. Finish with `build()`. Register it with `container.registerConfig(ModConfig.Type.COMMON, SPEC)`.
- Config types:

  | Type | Loaded on | Synced to client | Notes |
  |---|---|---|---|
  | STARTUP | both sides | no | do not use it to toggle content |
  | CLIENT | client only | no | |
  | COMMON | both sides | no | |
  | SERVER | both sides | yes | per-world, under `saves/<world>/serverconfig` |

- Files live in `config/`. Listen for `ModConfigEvent.Loading` / `Reloading`. For an in-game config screen, register the `IConfigScreenFactory` extension point with `ConfigurationScreen::new`.

  — [NeoForge docs: Configuration (1.21.1)](https://docs.neoforged.net/docs/1.21.1/misc/config)

**Fabric comparison**
- In a Fabric project, edit `id` / `name` / `description` in `fabric.mod.json`. The current Fabric docs use the official (unobfuscated, Mojang) names in code examples. Projects on other mappings should see the porting docs. — [Fabric docs: Creating a Project](https://docs.fabricmc.net/develop/getting-started/creating-a-project)

### Inferences
- Since 1.20.5, data components replace stack NBT tags. New mods should store custom per-stack data in a registered `DataComponentType` (with a Codec and a StreamCodec), not in NBT. (Well-known 1.20.5 change; not directly confirmed on the fetched page, see Gaps.)
- A beginner's sequence: rename the MDK package and mod id → register one item → add it to a creative tab → write datagen for its model, lang, and recipe → run `runData` → `runClient` → add a config → test with `runServer`.

### Gaps
- The dedicated NeoForge "Data Components" page (https://docs.neoforged.net/docs/1.21.1/items/datacomponents) was not fetched. Registering custom components with `DeferredRegister.DataComponents` is not cited here.
- The Fabric side of project anatomy (entrypoints `ModInitializer` / `ClientModInitializer` in `fabric.mod.json`, `DataGeneratorEntrypoint`, and Fabric API networking) was not verified from Fabric docs in this session.

## Mixins and access transformers: when to use, risks

### Takeaway
Use events and NeoForge hooks first. Reach for an **access transformer** when you only need to widen visibility or remove `final`. Use a **mixin** to inject or alter vanilla code, accepting that it is the most fragile option.

### Cited Findings
- Access transformers widen the visibility of classes, methods, and fields, and add or remove `final`. The default file is `META-INF/accesstransformer.cfg`. A `[[accessTransformers]]` TOML entry is needed only for non-default paths. Refresh Gradle after editing.
- AT syntax: `public-f net.minecraft.SomeClass someField`, and methods use JVM descriptors such as `method(I)V`.
- AT risks: a transform affects only the exact member named. A more restrictive non-transformed override can cause JVM errors. Widening `private` methods can cause accidental overrides in subclasses.

  — [NeoForge docs: Access Transformers (1.21.1)](https://docs.neoforged.net/docs/1.21.1/advanced/accesstransformers)
- In the ModDevGradle MDK, ATs are enabled by uncommenting `accessTransformers = project.files('src/main/resources/META-INF/accesstransformer.cfg')` in `build.gradle`. — [MDK build.gradle](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle)
- Mixin configs are declared in `neoforge.mods.toml` via `[[mixins]] config="modid.mixins.json"`. — [NeoForge docs: Mod Files](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles)

### Inferences
- Mixins (SpongePowered Mixin, bundled with both NeoForge and Fabric) are the main way Fabric mods change vanilla behavior, because Fabric has few built-in hooks. NeoForge mods need them less because NeoForge patches in many events.
- Mixin risks: conflicts with other mods that target the same method, breakage on every Minecraft update, hard-to-read crash reports, and `@Overwrite` destroying compatibility. Prefer `@Inject`, or MixinExtras (`@WrapOperation`, `@ModifyExpressionValue`).
- These points come from general community knowledge and were not verified against a primary source in this session.

### Gaps
- No NeoForge or Fabric primary-source page on Mixin usage or best practices was fetched. Fabric's mixin docs (https://wiki.fabricmc.net/tutorial:mixin_introduction) and the MixinExtras wiki are the recommended references.

## Running, debugging, and mappings

### Takeaway
Use these Gradle tasks:

| Task | Purpose |
|---|---|
| `runClient` | dev client in `runs/client` |
| `runServer` | dedicated server in `runs/server`; accept the EULA and set `online-mode=false` |
| `runData` | datagen into `src/generated/resources` |
| `runGameTestServer` | runs all gametests, then exits |
| `build` | jar into `build/libs` |

1.21.1 uses official Mojang mappings plus **Parchment** for parameter names and javadocs. From 26.1 on, the game ships unobfuscated and Parchment is optional.

### Cited Findings
- `gradlew runClient` launches from `runs/client`, and `gradlew runServer` launches from `runs/server`. The server stops until you set `eula.txt` to true. Set `online-mode=false` so the dev player can join. IDE run configurations are generated too. — [NeoForge docs: Getting Started](https://docs.neoforged.net/docs/1.21.1/gettingstarted/)
- The MDK defines runs `client`, `server`, `gameTestServer` ("launches GameTestServer and runs all registered gametests, then exits… the server will crash when no gametests are provided"), and `data`. With ModDevGradle these become the `runClient`, `runServer`, `runGameTestServer`, and `runData` tasks. — [MDK build.gradle](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle)
- Parchment for 1.21.1 is configured through `parchment { mappingsVersion; minecraftVersion }`, with `parchment_mappings_version=2024.11.17` in the MDK. — [MDK gradle.properties](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle)
- From 26.1, Mojang removed obfuscation, so official parameter names are available. Parchment is no longer needed, although you can keep it for its javadocs. — [NeoForged blog 26.1](https://neoforged.net/news/26.1release/)
- Fabric's Yarn mappings still exist for 1.21.1 (`1.21.1+build.3`), but the current Fabric docs use Mojang names. — [Fabric meta: yarn 1.21.1](https://meta.fabricmc.net/v2/versions/yarn/1.21.1); [Fabric docs](https://docs.fabricmc.net/develop/getting-started/creating-a-project)

### Inferences
- Debug by running the generated IntelliJ run configs in Debug mode. Hot-swap works for method bodies. Check `runs/client/logs/latest.log` and crash reports.
- For a Fabric 1.21.1 project, the generator lets you choose Mojang mappings or Yarn. Mojang plus Parchment makes code and knowledge transferable with NeoForge.

### Gaps
- Fabric's run task names (`runClient`, `runServer`, `runDatagen`) and its gametest setup were not verified from the Fabric docs page fetched.

## Learning resources

### Takeaway
Use the version-pinned NeoForge docs (docs.neoforged.net/docs/1.21.1/), Fabric docs (docs.fabricmc.net), Kaupenjoe's NeoForge 1.21.X tutorial series and repo, and the official MDKs and porting primers.

### Cited Findings
- NeoForge docs for 1.21.1: https://docs.neoforged.net/docs/1.21.1/gettingstarted/. These are frozen; the latest docs are at /docs/gettingstarted/ (26.1). — [NeoForge docs](https://docs.neoforged.net/docs/1.21.1/gettingstarted/)
- Fabric developer docs: https://docs.fabricmc.net/develop/ (version selector from 1.20.4 to 26.4.1). — [Fabric docs](https://docs.fabricmc.net/develop/getting-started/creating-a-project)
- Kaupenjoe's "NeoForge Modding Tutorials for Minecraft 1.21.X" repo is https://github.com/Tutorials-By-Kaupenjoe/NeoForge-Tutorial-1.21.X. It is MIT-licensed, has one branch per tutorial, and links to the YouTube playlist. It starts at 1.21.1. This information comes from an aggregator listing, not the repo itself. — [ecosyste.ms listing](https://awesome.ecosyste.ms/projects/github.com%2Ftutorials-by-kaupenjoe%2Fneoforge-tutorial-1.21.x)
- A community "1.21.1 to 26.1 NeoForge Porting Guide" exists for when you later port up. — [Porting Primers](https://leclowndu93150.github.io/Porting-Primers/)
- The NeoForge source repo: https://github.com/neoforged/NeoForge. — [GitHub](https://github.com/neoforged/NeoForge)

### Inferences
- Reading open-source mods on the same version (for example Create on NeoForge 1.21.1) is an effective way to learn real patterns. Pair it with the docs and the Kaupenjoe branches.

### Gaps
- NeoForged and Fabric Discord invite links (commonly linked from neoforged.net and fabricmc.net) were not verified here.

## Publishing: Modrinth, CurseForge, metadata, licensing, Gradle publish plugins

### Takeaway
Before release, set a real license in `gradle.properties` (the MDK default is "All Rights Reserved"). Create projects on Modrinth and CurseForge, then wait through moderation; Modrinth says this can take weeks. Automate uploads with **mod-publish-plugin** (`me.modmuss50.mod-publish-plugin`), which publishes to both sites from one `publishMods` task.

### Cited Findings
- `license` is mandatory in `neoforge.mods.toml`. The MDK default is `mod_license=All Rights Reserved`. — [NeoForge docs: Mod Files](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles); [MDK gradle.properties](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle)
- Modrinth moderation aims to review within two days, but it can take "upwards of four weeks, sometimes over two months". Projects flagged by the malware scanner get a manual technical review. — [Modrinth support article](https://support.modrinth.com/en/articles/8793355-modrinth-content-rules)
- Modrinth content rules:
  - The description must explain what the mod does and why, and include English.
  - The summary is short, unformatted, and does not repeat the title. The title is the project name only.
  - License, environment (client/server), and tags must be accurate.
  - Every version must list all its dependencies.
  - Cheats are banned, along with undisclosed remote data upload and reuploads without permission.
  - A "Contains AI-generated content" disclosure is required where it applies. Gallery images, icons, and descriptions may not be AI-generated.

  — [Modrinth Content Rules](https://modrinth.com/legal/rules)
- CurseForge submission guidelines:
  - Submissions go through automated plus manual review. Do not delete and re-upload a rejected project; appeal instead.
  - The project name must be in English, without game names or version numbers. The summary is about one sentence.
  - Forks are allowed only if the license permits, with credit to the original.
  - Updates need a changelog. External download links are not allowed, and promotional links belong at the bottom of the description.

  — [CurseForge Project Submission Guidelines](https://support.curseforge.com/en/support/solutions/articles/9000197279-project-submission-guidelines)
- **mod-publish-plugin**: plugin id `me.modmuss50.mod-publish-plugin`. The README examples use version `2.2.1` and recommend pinning an exact version. Docs: https://modmuss50.github.io/mod-publish-plugin/. A `publishMods { file; changelog; type = STABLE; modLoaders.add(...); curseforge { projectId; accessToken = env CURSEFORGE_TOKEN; minecraftVersions; client/server } modrinth { projectId; accessToken = env MODRINTH_TOKEN; minecraftVersions } }` block is run with `./gradlew publishMods`. — [GitHub: modmuss50/mod-publish-plugin](https://github.com/modmuss50/mod-publish-plugin)

### Inferences
- On NeoForge the file to publish is the `jar` task output (`build/libs/*.jar`). The README's `remapJar` is Fabric/Loom-specific, and NeoForge 1.21.1 jars need no remapping because the game runs on Mojang names at runtime.
- Common license choices are MIT, LGPL-3.0, GPL-3.0, or MPL-2.0. A permissive license makes it easier for modpack authors to include the mod. Note that Modrinth modpacks reference files rather than reuploading them, so redistribution concerns mostly apply to CurseForge or offline packs.
- Keep API tokens in environment variables or GitHub Actions secrets, never in `gradle.properties` committed to git.

### Gaps
- The legacy single-platform plugins **Minotaur** (Modrinth, `com.modrinth.minotaur`) and **CurseForgeGradle** were not checked for current versions or maintenance status in this session.
- The CurseForge rewards program and project-creation UI steps, and the Modrinth project-creation UI and its required "environment" fields, were not verified beyond the rules pages.
- Whether either site requires source code to be public or forbids obfuscation was not covered by the pages fetched.
