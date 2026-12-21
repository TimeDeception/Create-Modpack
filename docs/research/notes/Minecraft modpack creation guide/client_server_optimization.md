# Splitting a NeoForge 1.21.1 (Create 6) Modpack into Client and Server Packs, and Which Optimization Mods Go Where

Research date: 2026-12-21. Target: Minecraft 1.21.1, NeoForge 21.1.x, Java 21.
Method note: mod side and version facts were pulled live from the Modrinth v2 API (`/v2/project/<slug>` for `client_side`/`server_side`/loaders, and `/v2/project/<slug>/version?loaders=["neoforge"]&game_versions=["1.21.1"]` for the newest NeoForge 1.21.1 build). The API is the primary source. A WebFetch of the Lithium versions *web page* with the 1.21.1 filter showed only 26.x builds, but the API does return NeoForge 1.21.1 builds, so trust the API.

## How a mod's side is determined, and what happens when it is wrong

### Takeaway
Side is defined in three places. (1) Modrinth's `client_side`/`server_side` metadata, which is also copied into each mrpack file's `env`. (2) The mod's own code: `@Mod(dist=...)`, plus `side=` on dependencies in `neoforge.mods.toml`. (3) NeoForge's network payload negotiation. In NeoForge 1.21.1 the old Forge `displayTest` key is no longer read. A client-only mod on a dedicated server usually crashes it with missing-class errors. A server-only mod on a client is usually harmless and is in fact needed for singleplayer.

### Cited Findings
- **Modrinth metadata:** each project has `client_side` and `server_side`, each set to `required`, `optional` or `unsupported`. The mrpack index repeats this per file as `"env": {"client": ..., "server": ...}`. Example: `{"client":"required","server":"unsupported"}` means "a client-only file. It cannot be installed server side." "server refers to the dedicated server." — [Modrinth mrpack format](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack)
- **mrpack `server-overrides/`:** this folder is applied after `overrides/` and overwrites it, so Modrinth says it removes the need for a separate server pack. A `client-overrides/` folder works the same way for the client. — [Modrinth mrpack format](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack)
- **Do not blindly strip "server: required / client: unsupported" mods from the client pack.** Modrinth labels several worldgen and server-logic mods this way: YUNG's Better Dungeons and Fortresses, Lithostitched, NoisiumForked, Radium, Ksyxis, ServerCore and AI Improvements ([Modrinth search API](https://api.modrinth.com/v2/search)). Their own READMEs say they also run in singleplayer:
  - NoisiumForked: "Only the server needs this mod (but it works on the client too if you're going to host LAN or play singleplayer)" — [Modrinth NoisiumForked](https://modrinth.com/mod/noisiumforked)
  - Ksyxis: "works on the server and on the client in singleplayer. It has no effect on the client when playing multiplayer" — [Modrinth Ksyxis](https://modrinth.com/mod/ksyxis)
  - ServerCore: "Works on both dedicated servers and singleplayer!" — [Modrinth ServerCore](https://modrinth.com/mod/servercore)
- **NeoForge `neoforge.mods.toml` dependency `side`:** "The physical side the dependency must be present on: "CLIENT", "SERVER", or "BOTH"". The default is BOTH. — [NeoForge docs: Mod Files (1.21.1)](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles/)
- **`@Mod(dist = Dist.CLIENT)` / `Dist.DEDICATED_SERVER`** limits which physical side loads a mod's entrypoint class. By default "a @Mod annotation is loaded on both sides." — [NeoForge docs: Mod Files](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles/)
- **Client classes on a dedicated server crash it:** "Calling these classes on the physical server will lead to missing class errors, i.e. crashes." The docs call this one of the most common modding errors. Client-only mods are expected to "verify that the mod actually runs on a physical client, and no-op in the event that it does not." — [NeoForge docs: Sides](https://docs.neoforged.net/docs/1.21.1/concepts/sides/)
- **`displayTest` is a Forge concept.** Its values were MATCH_VERSION (the default), IGNORE_SERVER_VERSION ("accepts anything and sends special SERVERONLY string"), IGNORE_ALL_VERSION ("accepts anything and sends an empty string") and NONE (the mod supplies its own extension point). — [Forge commit #8656](https://git.cubenet.me/vmko/cubenet_mod_core/src/commit/800cd6407e8585ff0fa674847605e284e3b1ec92); [Forge community wiki](https://forge.gemwire.uk/wiki/Mods.toml_file)
- **NeoForge 1.21.1 does not read `displayTest`:**
  - FancyModLoader's 4.x branch `ModInfo.java` (the loader used by NeoForge 1.21.1) only references `displayName`, with no `displayTest` config element. — [FML ModInfo.java (4.x)](https://raw.githubusercontent.com/neoforged/FancyModLoader/4.x/loader/src/main/java/net/neoforged/fml/loading/moddiscovery/ModInfo.java)
  - The NeoForge 1.21.1 modfiles docs and the official MDK-1.21.1 template do not mention it. — [NeoForge docs: Mod Files (1.21.1)](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles/); [NeoForge MDK 1.21.1 template](https://raw.githubusercontent.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle/main/src/main/templates/META-INF/neoforge.mods.toml)
- **NeoForge 1.21.1 decides client/server compatibility through payload (channel) negotiation.**
  - Payloads are registered with an `optional` flag: "If the payload is optional. Any connection with missing non-optional payloads is denied."
  - Unknown or unregistered channels disconnect with `multiplayer.disconnect.incompatible` ("NeoForge %s (No Channel for %s)").
  - So a mod that registers non-optional payloads must be on both sides, while a purely client mod with no payloads can be absent from the server.
  - Source: [NeoForge NetworkRegistry.java (1.21.1 branch)](https://raw.githubusercontent.com/neoforged/NeoForge/1.21.1/src/main/java/net/neoforged/neoforge/network/registration/NetworkRegistry.java)
- **packwiz `side`:** "The side on which this mod should be installed… Server applies to the dedicated server, client applies to the client (and integrated server). Possible values are: both, client, server." — [packwiz mod.pw.toml reference](https://packwiz.infra.link/reference/pack-format/mod-toml/)

### Inferences
- How to check a mod's side, in order of reliability:
  1. Read the mod's README or FAQ.
  2. Check Modrinth `client_side`/`server_side` (`curl https://api.modrinth.com/v2/project/<slug>`).
  3. Look inside the jar at `META-INF/neoforge.mods.toml` for `dist`/`side` hints and the `@Mod(dist=...)` entrypoints.
  4. Test empirically: boot a dedicated server with the full mod set and remove whatever crashes with `NoClassDefFoundError: net/minecraft/client/...` or a "Attempted to load class ... for invalid dist DEDICATED_SERVER" error. Then connect a client that lacks the candidate server-only mods and check for an "incompatible"/"No Channel" disconnect.
- Modrinth's labels are author-set and sometimes wrong. That is why the itzg Docker image ships its own exclude lists (see the last section).
- Rule of thumb for the client pack: keep every mod that is `required`/`optional` on the client, *including* server-logic and worldgen mods, so singleplayer and LAN still work. Strip from the server pack only the mods that are `server: unsupported`.

### Gaps
- I found no NeoForge-authored page that explicitly says "displayTest was removed". That conclusion comes from the FML 4.x source and from its absence in the 1.21.1 docs and MDK. Some mods still ship the key in their toml; it appears to be ignored, but I did not confirm whether FML logs a warning for it.

## Client-only mods to strip from the server pack (rendering, UI, cosmetics)

### Takeaway
For NeoForge 1.21.1, the core client-only optimization and visual set is Sodium, Sodium Extra, Iris, ImmediatelyFast, Entity Culling, More Culling, BadOptimizations, Dynamic FPS, Continuity, Essential, Mouse Tweaks, FancyMenu and its addons, Sodium Dynamic Lights, AsyncParticles, and the Flywheel and Iris compat addons. All are `server: unsupported` on Modrinth. JEI, Jade and AppleSkin are "optional/optional": they work client-only but add features when also on the server.

### Cited Findings
Each line gives the Modrinth `client_side`/`server_side` and the newest NeoForge 1.21.1 build from the Modrinth API (project and version endpoints).

| Mod (slug) | Client / Server | Purpose | Newest NeoForge 1.21.1 build (date) | Notes |
|---|---|---|---|---|
| Sodium (`sodium`) | required / unsupported | Rendering engine rewrite | `mc1.21.1-0.8.15-neoforge` (2026-12-08), 26 NeoForge 1.21.1 builds | Official CaffeineMC NeoForge builds |
| Sodium Extra (`sodium-extra`) | required / unsupported | Extra video options | `mc1.21.1-0.9.7+neoforge` (2026-12-08) | Requires Sodium |
| Iris (`iris`) | required / unsupported | Shaders | `1.8.14-beta.1+1.21.1-neoforge` (2026-06-13) | Requires Sodium |
| Embeddium (`embeddium`) | required / unsupported | Sodium 0.5.8-based fork | `1.0.15+mc1.21.1` (2025-01-24, last update) | Marked incompatible with Rubidium and TexTrue's Embeddium Options. Effectively unmaintained, see below |
| ImmediatelyFast (`immediatelyfast`) | required / unsupported | Immediate-mode rendering optimizations | `1.6.15+1.21.1-neoforge` (2026-10-13) | |
| Entity Culling (`entityculling`) | required / unsupported | Skips rendering hidden entities and block entities | `1.12.3` (2026-12-08) | |
| More Culling (`moreculling`) | required / unsupported | Extra block and leaves culling | `1.0.11` (2026-11-01) | Requires Cloth Config |
| BadOptimizations (`badoptimizations`) | required / unsupported | Micro-optimizations (lightmap, sky, etc.) | `3.0.1` (2026-11-28) | |
| Dynamic FPS (`dynamic-fps`) | required / unsupported | Lowers FPS when the game is unfocused or AFK | `3.11.4` (2026-01-29) | |
| Continuity (`continuity`) | required / unsupported | Connected textures | `3.0.0+1.21.neoforge` (2024-12-10) | NeoForge build *requires Sinytra Connector + Forgified Fabric API*, a heavy dependency. Consider avoiding it in a Create pack |
| Essential (`essential`) | required / unsupported | Social, cosmetics, hosting | `1.5.3` (2026-12-08) | |
| AsyncParticles (`asyncparticles`) | required / unsupported | Async particle ticking and GPU particle rendering, with Create contraption integrations | `21.1.5.1-alpha.2` (2026-12-16, **alpha**) | README warns some modes "may trigger crashes with incompatible mods" |
| Sodium Dynamic Lights (`sodium-dynamic-lights`) | required / unsupported | Dynamic lighting | `2.0.2+1.21.1-neoforge` (2026-12-18) | Requires Sodium Options API + TxniLib |
| Mouse Tweaks (`mouse-tweaks`) | required / unsupported | Inventory mouse gestures | — | |
| FancyMenu (`fancymenu`) / Drippy Loading Screen | required / optional (Drippy: unsupported) | Menu and loading-screen customization | — | |

Sources for the table:
- [Modrinth API: Sodium](https://api.modrinth.com/v2/project/sodium); [Sodium versions](https://modrinth.com/mod/sodium/versions?l=neoforge&g=1.21.1)
- [Sodium Extra](https://modrinth.com/mod/sodium-extra); [Iris](https://modrinth.com/mod/iris); [Embeddium](https://modrinth.com/mod/embeddium); [ImmediatelyFast](https://modrinth.com/mod/immediatelyfast)
- [Entity Culling](https://modrinth.com/mod/entityculling); [More Culling](https://modrinth.com/mod/moreculling); [BadOptimizations](https://modrinth.com/mod/badoptimizations); [Dynamic FPS](https://modrinth.com/mod/dynamic-fps)
- [Continuity](https://modrinth.com/mod/continuity); [Essential](https://modrinth.com/mod/essential); [AsyncParticles](https://modrinth.com/mod/asyncparticles); [Sodium Dynamic Lights](https://modrinth.com/mod/sodium-dynamic-lights)
- [Mouse Tweaks](https://modrinth.com/mod/mouse-tweaks); [FancyMenu](https://modrinth.com/mod/fancymenu)

Other client-only facts:
- **Loot Beams:** the `lootbeams` Modrinth project lists only Fabric and Quilt loaders. No NeoForge 1.21.1 build was found on Modrinth. — [Modrinth API: lootbeams](https://api.modrinth.com/v2/project/lootbeams)
- **"Both" UI mods:** JEI (`19.76.1.484`, 2026-11-29, requires MezzConfig), Jade (`15.11.0+neoforge`, beta, 2026-12-08) and AppleSkin (`3.0.9+mc1.21`) are all optional/optional. — [JEI](https://modrinth.com/mod/jei); [Jade](https://modrinth.com/mod/jade); [AppleSkin](https://modrinth.com/mod/appleskin)
  - The itzg image's CurseForge global exclude list still removes `appleskin` from servers. — [itzg cf-exclude-include.json](https://raw.githubusercontent.com/itzg/docker-minecraft-server/master/files/cf-exclude-include.json)
- **Embeddium status:** no official discontinuation notice was found.
  - Third-party guides say development "wound down after Sodium added official NeoForge support" and recommend Sodium on current NeoForge. — [craftdownunder Embeddium guide](https://craftdownunder.co/guides/mods/embeddium)
  - Modrinth shows its last NeoForge 1.21.1 build dated 2025-01-24, and its README states it is based on "Sodium 0.5.8 and earlier" and "not supported by CaffeineMC". — [Modrinth Embeddium](https://modrinth.com/mod/embeddium)

### Inferences
- For a new 1.21.1 NeoForge pack, use Sodium rather than Embeddium. Sodium has had native NeoForge builds through the 0.6 to 0.8 lines and is updated as of December 2026, while Embeddium is frozen. Never install both.
- Treat every `server: unsupported` mod as removable from the server. Removing JEI, Jade or AppleSkin from the server is optional; keeping them enables server-synced features such as Jade server data and JEI's cheat/give mode.

### Gaps
- I did not verify NeoForge 1.21.1 versions of Mouse Tweaks or FancyMenu via the version endpoint.
- I found no maintained NeoForge 1.21.1 Loot Beams fork on Modrinth. One may exist on CurseForge.

## Client optimization stack for a Create 6 pack (Flywheel, Sodium, Iris)

### Takeaway
Create 6.0.x for 1.21.1 renders through Flywheel 1.0.x, bundled inside the Create jar. Flywheel works with Sodium. For shaders, add Iris plus one Flywheel-to-Iris bridge: either "Iris & Oculus Flywheel Compat" or "Colorwheel", which are mutually incompatible. Vanillin (Flywheel instancing for vanilla entities) is optional.

### Cited Findings
- **Create** (`create`): client optional, server required. Latest is `6.0.10+mc1.21.1` (2026-04-21), with no external Modrinth dependencies listed, so Flywheel and Ponder ship inside the jar. The 6.0.10 changelog includes "Fix older flywheel being loaded when a mod like vanillin is installed" and further contraption-collision optimizations. — [Modrinth API: Create versions](https://api.modrinth.com/v2/project/create/version); [Create](https://modrinth.com/mod/create)
- The standalone Modrinth `flywheel` project is "Flywheel (Legacy)" (Forge only, last updated 2023), so do not add it separately. — [Modrinth API: flywheel](https://api.modrinth.com/v2/project/flywheel)
- **Iris & Oculus Flywheel Compat** (`iris-flw-compat`): client only. Latest is `1.21.1+2.4.0-release` (2026-05-06), requiring Iris and Sodium. — [Modrinth](https://modrinth.com/mod/iris-flw-compat)
  - Version 2.1.0 added support for Create 6.0.9 / Flywheel 1.0.6 and is "not compatible with Flywheel below 1.0.6". 2.3.x fixed Sable-embedded Flywheel rendering issues. — [Modrinth iris-flw-compat 2.3.0](https://modrinth.com/mod/iris-flw-compat/version/1.21.1+2.3.0-release)
- **Colorwheel** (`colorwheel`): client only. Latest is `1.3.3+mc1.21.1` (2026-12-05). It requires Iris and **is declared incompatible with iris-flw-compat**. Its author says it "doesn't replace compatible packs (there WILL BE rendering issues)". — [Modrinth Colorwheel](https://modrinth.com/mod/colorwheel); [CurseForge Colorwheel](https://www.curseforge.com/minecraft/mc-mods/colorwheel/files/8206645)
- **Vanillin** (`flw-vanillin`): client only, "Instanced rendering for entities and block entities using Flywheel". Latest NeoForge 1.21.1 build is `1.1.3` (2025-04-21). — [Modrinth Vanillin](https://modrinth.com/mod/flw-vanillin)
- **Create Sable Dynamic Lights**: bridges Sodium Dynamic Lights with Create and Sable (Aeronautics). — [Modrinth search](https://modrinth.com/mod/create-sable-dynamic-lights)
- **"Both" memory and launch optimizers:**
  - ModernFix (`5.28.0+mc1.21.1`, 2026-11-28) and FerriteCore (`7.0.3-neoforge`, 2026-01-25) are optional/optional and benefit both sides. — [ModernFix](https://modrinth.com/mod/modernfix); [FerriteCore](https://modrinth.com/mod/ferrite-core)
  - AllTheLeaks is CurseForge-only (not on Modrinth). It fixes memory leaks in mods, NeoForge and Minecraft and disables each fix once upstream patches it. An early 1.21.1 build bounded a NeoForge leak fix at NeoForge 21.1.182 and "saves around 250MB on packs like ATM10". A listing reports 1.1.16 as the newest 1.21.1 NeoForge build. — [CurseForge AllTheLeaks](https://www.curseforge.com/minecraft/mc-mods/alltheleaks); [boxtoplay listing](https://www.boxtoplay.com/en/minecraft-hosting/minecraft-server/curseforge-mods/mod-alltheleaks-84)

### Inferences
- Recommended client set for Create 6 on NeoForge 1.21.1:
  - Sodium, Sodium Extra (optional), ImmediatelyFast, Entity Culling, More Culling, BadOptimizations, Dynamic FPS
  - ModernFix, FerriteCore, AllTheLeaks
  - Iris with **one** of iris-flw-compat or Colorwheel, only if shaders are wanted
  - Optionally Vanillin
- Avoid Embeddium and any Rubidium or Oculus-era addons.
- AsyncParticles is alpha. Test it before shipping.

### Gaps
- I did not find a documented, current incompatibility list between Entity Culling and Create contraptions, or between Sodium 0.8 and specific Create addons. Test in-pack.
- The exact Flywheel version embedded in Create 6.0.10 was not confirmed from a primary source. Search results imply at least 1.0.6.

## Server optimization mods for NeoForge 1.21.1

### Takeaway
On NeoForge 1.21.1:
- **Native NeoForge builds that are stable:** Lithium (official CaffeineMC NeoForge build), ModernFix, FerriteCore, ServerCore, Chunky, spark, Clumps, Let Me Despawn, Ksyxis, NoisiumForked, Packet Fixer, Neruina and AllTheLeaks.
- **Available but alpha:** C2ME as `c2me-neoforge`.
- **Legacy:** Radium (an old Lithium fork) is superseded and must not be combined with Lithium.
- **Abandoned:** the original Noisium (use NoisiumForked).
- **Fabric only:** Krypton has no NeoForge build.

### Cited Findings
| Mod (slug) | Client / Server | Purpose | Newest NeoForge 1.21.1 build (date) | Notes |
|---|---|---|---|---|
| Lithium (`lithium`) | optional / optional | Game-logic optimization | `mc1.21.1-0.15.4-neoforge` (2026-06-27), 12 builds | Official CaffeineMC NeoForge build. Useful on both sides |
| ModernFix (`modernfix`) | optional / optional | Launch time, memory, misc fixes | `5.28.0+mc1.21.1` (2026-11-28) | Both sides |
| FerriteCore (`ferrite-core`) | optional / optional | Memory reduction | `7.0.3-neoforge` (2026-01-25) | Both sides |
| C2ME (`c2me-neoforge`) | optional / required | Parallel chunk generation, IO and loading | `0.4.0-alpha.0.124+1.21.1` (2026-10-27, **alpha**), 73 builds | Separate project from `c2me-fabric`. README invites worldgen mod authors to report breakage |
| NoisiumForked (`noisiumforked`) | unsupported / required | Worldgen noise optimization | `2.7.0+mc1.21-1.21.1` (2026-02-03) | Original `noisium` last updated 2025-06-24. Works in singleplayer. Has a compatibility issue tracker |
| ServerCore (`servercore`) | unsupported / required | Server optimizations, dynamic view distance, mob caps, etc. | `1.5.19+1.21.1` (2026-06-24) | "Works on both dedicated servers and singleplayer" |
| Chunky (`chunky`) | optional / optional | World pregeneration | `1.4.23` (2025-04-04) | |
| spark (`spark`) | optional / optional | CPU, memory and tick profiler | `1.10.124-neoforge` (2025-02-23) | |
| Clumps (`clumps`) | optional / optional | Merges XP orbs | `19.0.0.1` (2024-08-13) | |
| Let Me Despawn (`lmd`) | optional / required | Lets mobs that picked up items despawn (drops the items) | `1.26.11.1` (2026-11-03) | Requires Almanac. "server-side mod and is not required on the client" |
| Ksyxis (`ksyxis`) | unsupported / required (per Modrinth) | Faster world loading by skipping spawn-chunk preloading | `1.4.6` (2026-10-08) | Works on server and singleplayer |
| Packet Fixer (`packet-fixer`) | optional / optional | Raises packet, NBT and timeout limits (useful for big modpacks) | `3.3.1` (2025-11-14) | |
| Neruina (`neruina`) | optional / optional | Stops ticking-entity crashes from bricking worlds | `3.3.5` (2026-10-17) | Requires Configurable |
| AI Improvements (`ai-improvements`) | unsupported / required | Mob AI performance tuning | `0.5.3` (2024-06-14) | Not updated since 2024 |
| Radium (`radium`) | unsupported / required | Unofficial Lithium fork for Forge/NeoForge | `0.13.1` beta (2024-09-20) | Superseded by official Lithium NeoForge |
| Krypton (`krypton`) | optional / optional | Network stack optimization | — | **Fabric only.** No NeoForge build |
| FastWorkbench (`fastworkbench`) | required / required | Crafting-table recipe caching | `1.21.1-9.1.3` | Requires Placebo. Must be on both sides |

Sources for the table:
- [Lithium](https://modrinth.com/mod/lithium); [ModernFix](https://modrinth.com/mod/modernfix); [FerriteCore](https://modrinth.com/mod/ferrite-core); [C2ME NeoForge](https://modrinth.com/mod/c2me-neoforge)
- [NoisiumForked](https://modrinth.com/mod/noisiumforked); [Noisium](https://modrinth.com/mod/noisium); [ServerCore](https://modrinth.com/mod/servercore); [Chunky](https://modrinth.com/mod/chunky)
- [spark](https://modrinth.com/mod/spark); [Clumps](https://modrinth.com/mod/clumps); [Let Me Despawn](https://modrinth.com/mod/lmd); [Ksyxis](https://modrinth.com/mod/ksyxis)
- [Packet Fixer](https://modrinth.com/mod/packet-fixer); [Neruina](https://modrinth.com/mod/neruina); [AI Improvements](https://modrinth.com/mod/ai-improvements); [Radium](https://modrinth.com/mod/radium)
- [Krypton API](https://api.modrinth.com/v2/project/krypton); [FastWorkbench](https://modrinth.com/mod/fastworkbench)

Other server-side facts:
- **Canary** (the old Forge Lithium port) is Forge-only with no 1.21.1 build. **Memory Leak Fix** (`memoryleakfix`) has no 1.21.1 build. — [Modrinth API: canary](https://api.modrinth.com/v2/project/canary); [memoryleakfix](https://api.modrinth.com/v2/project/memoryleakfix)
- **C2ME with Create:** no source states that they are incompatible. Crash logs exist for Create 6.0.9/6.0.10 with C2ME 0.3.0-alpha loaded, but C2ME is not proven to be the cause. Several Create 6.0.10 crashes point to Sable (Aeronautics) instead. — [Create issue #9470](https://github.com/Creators-of-Create/Create/issues/9470); [Create issue #9132](https://github.com/Creators-of-Create/Create/issues/9132)

### Inferences
- Safe server baseline: Lithium, ModernFix, FerriteCore, AllTheLeaks, spark, Chunky, Clumps, Let Me Despawn, Neruina and Packet Fixer.
- Add ServerCore and NoisiumForked after testing, and add C2ME only if pregeneration or chunk loading is the bottleneck. C2ME is alpha, and C2ME together with Noisium-style worldgen mixins can conflict with worldgen datapacks.
- Lithium, ModernFix, FerriteCore, Neruina, Clumps and Packet Fixer can be kept in the client pack as well (they help singleplayer). spark and Chunky are useful on both sides too.

### Gaps
- I did not fetch Lithium NeoForge's specific mod-incompatibility list, or ServerCore's default config caveats for Create (for example, whether dynamic view distance or mob caps affect trains or contraptions). Test before shipping.

## Server setup: install, JVM flags, RAM, server.properties, pregeneration

### Takeaway
Install with `java -jar neoforge-<ver>-installer.jar --installServer`, set the heap in `user_jvm_args.txt`, and run `run.sh`. Use Java 21: Minecraft 1.21.x requires Java 21, and that requirement comes from Mojang/NeoForge rather than the sources cited here. For a 150-200 mod Create pack:
- Start with Xms = Xmx at roughly 8-12 GB, using either G1 with Aikar's flags or Generational ZGC.
- Lower view and simulation distance.
- Pregenerate with Chunky.
- Profile with spark.

### Cited Findings
- **NeoForge server install:**
  1. `java -jar /path/to/neoforge-installer.jar --installServer`
  2. Optionally edit RAM in `user_jvm_args.txt`, which the installer creates.
  3. Run `./run.sh` (or `.\run.bat`). The first run stops itself.
  4. Set `eula=true` in `eula.txt`.
  5. Start again.
  - Source: [NeoForge server guide](https://docs.neoforged.net/user/docs/server/)
- **Aikar's flags (current PaperMC docs):** `-Xms10G -Xmx10G -XX:+AlwaysPreTouch -XX:+DisableExplicitGC -XX:+PerfDisableSharedMem -XX:+UnlockExperimentalVMOptions -XX:+UseG1GC -XX:G1HeapRegionSize=8M -XX:G1MaxNewSizePercent=40 -XX:G1MixedGCCountTarget=4 -XX:G1MixedGCLiveThresholdPercent=90 -XX:G1NewSizePercent=30 -XX:G1RSetUpdatingPauseTimePercent=5 -XX:G1ReservePercent=20 -XX:InitiatingHeapOccupancyPercent=15 -XX:MaxTenuringThreshold=1 -XX:SurvivorRatio=32 -XX:+UseCompactObjectHeaders -Dusing.aikars.flags=https://mcflags.emc.gs -Daikars.new.flags=true`. — [PaperMC Aikar's flags](https://docs.papermc.io/paper/aikars-flags)
  - PaperMC also advises keeping "Xms and Xmx the same", reducing heap by about 1000-1500 MB below available RAM for the OS and JVM overhead, and using "at least 6-10GB". — [PaperMC Aikar's flags](https://docs.papermc.io/paper/aikars-flags)
  - **Java 21 caveat:** the current PaperMC set includes `-XX:+UseCompactObjectHeaders`. As far as I know (background knowledge, not from a fetched source) this flag exists only on JDK 24+, as experimental in 24 and a product flag in 25, and an unrecognized `-XX` option stops the JVM from starting. **Remove it when running NeoForge 1.21.1 on Java 21.** The rest of the set works on Java 21.
- **itzg Docker JVM options:**
  - `USE_AIKAR_FLAGS=true` (adjusted when `MEMORY` is at least 12G).
  - `USE_MEOWICE_FLAGS=true`: "based on Aikar's flags but with support for optimizations for Java 17 and above", G1 by default.
  - `USE_MEOWICE_ZGC_FLAGS=true`, recommended for servers with 32 GB or more of heap and many cores.
  - `USE_MEOWICE_GRAALVM_FLAGS` is optional.
  - `MEMORY` sets both Xms and Xmx. `INIT_MEMORY`/`MAX_MEMORY` set them separately. Pass `-XX` options through `JVM_XX_OPTS`.
  - Leave "An extra 25%" of container memory for non-heap memory.
  - Source: [itzg JVM options](https://docker-minecraft-server.readthedocs.io/en/latest/configuration/jvm-options/)

### Inferences
- **RAM for 150-200 mods with Create:** 8-10 GB of heap is a typical start for 1-10 players. Watch spark's `/spark heapsummary` and GC pause reports, and raise toward 12-16 GB if old-gen GC is frequent. Size the container or host for heap plus about 25% more. This is an inference from the PaperMC and itzg guidance, not a measured figure for this pack.
- **G1 vs ZGC:** G1 with Aikar's flags (minus `UseCompactObjectHeaders`), or itzg's MeowIce G1 set, is the conservative default. Generational ZGC (`-XX:+UseZGC -XX:+ZGenerational` on Java 21) mainly pays off with large heaps (32 GB or more) and many cores, which matches the itzg recommendation.
- **server.properties for a Create pack** (common practice, not from a fetched source):
  - `view-distance=8-10` and `simulation-distance=6-8`. Create contraptions and trains only tick inside simulation distance, so do not go too low if players run remote farms.
  - `network-compression-threshold=256`, or `-1`/higher on LAN or proxy setups to save CPU.
  - `sync-chunk-writes=false`. This lowers IO stalls at a slight risk of chunk loss on a hard crash.
  - `max-tick-time=-1` is often set for modded servers so the watchdog does not kill the server during long worldgen or saves.
- **Pregeneration:** with Chunky (both sides, NeoForge 1.21.1 build available), run `chunky radius 3000`, then `chunky start`, once per dimension before players join. Run spark (`/spark profiler start`, then `/spark profiler stop` for a web report) to find lag sources such as Create contraptions or entity counts.

### Gaps
- No fetched primary source covers `UseCompactObjectHeaders` JDK availability, Generational ZGC flags, or default server.properties values. These are stated from background knowledge and should be verified against JDK and Minecraft wiki documentation.
- No authoritative RAM benchmark for 150-200 mod Create packs was found.
- spark documentation was not fetched.

## Practical workflow to produce client and server packs (packwiz, mrpack, server zip, Docker)

### Takeaway
Keep one source of truth, either a packwiz repo with a `side` tag on every mod or a Modrinth mrpack whose files carry `env` fields. From it, derive the client pack (everything) and the server pack (everything except `side=client` / `server: unsupported` mods, plus `config/`, `defaultconfigs/`, `kubejs/` and any server-only overrides). For Docker, the itzg image can install a Modrinth mrpack directly. It applies the `env` fields plus its own built-in client-mod exclude list, and lets you add `MODRINTH_EXCLUDE_FILES` for mods that are mislabeled.

### Cited Findings
- **packwiz:** each `mod.pw.toml` has `side = "both" | "client" | "server"`. "Server applies to the dedicated server, client applies to the client (and integrated server)". — [packwiz mod.pw.toml reference](https://packwiz.infra.link/reference/pack-format/mod-toml/)
- **mrpack:** per-file `env` uses `required/optional/unsupported` for `client` and `server`. `server-overrides/` is layered on top of `overrides/` for servers, which Modrinth says "eliminate[s] the need for server packs". — [Modrinth mrpack format](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack)
- **itzg/minecraft-server with NeoForge:** `TYPE=NEOFORGE`, `VERSION=<mc>`, and `NEOFORGE_VERSION` (a specific version, "latest" or "beta"). It defaults to "the latest, non-beta NeoForge version available for the requested Minecraft version". — [itzg Forge/NeoForge docs](https://docker-minecraft-server.readthedocs.io/en/latest/types-and-platforms/server-types/forge/)
- **itzg Modrinth modpacks:**
  - Set `TYPE=MODRINTH` (or `MODPACK_PLATFORM`/`MOD_PLATFORM`).
  - `MODRINTH_MODPACK` takes a slug, ID, project or version URL, a hosted `.mrpack` URL, or a local `.mrpack` path.
  - Version selection: `MODRINTH_VERSION` (an ID, number or wildcard) or `MODRINTH_MODPACK_VERSION_TYPE`.
  - `MODRINTH_LOADER` narrows resolution. The documented values are "forge", "fabric" or "quilt", and NeoForge is not mentioned on that page. The installer also installs the mod loader.
  - `MODRINTH_EXCLUDE_FILES` / `MODRINTH_FORCE_INCLUDE_FILES` take comma- or newline-separated substrings or `/regex/`. Set `MODRINTH_FORCE_SYNCHRONIZE=true` while iterating.
  - A default exclude/include list ships with the image; set `MODRINTH_DEFAULT_EXCLUDE_INCLUDES=""` to disable it.
  - `MODRINTH_OVERRIDES_EXCLUSIONS` uses ant-style paths to drop files from `overrides`.
  - Source: [itzg Modrinth modpacks](https://docker-minecraft-server.readthedocs.io/en/latest/types-and-platforms/mod-platforms/modrinth-modpacks/)
- **itzg's built-in Modrinth `globalExcludes` list** includes BadOptimizations, continuity, colorwheel, entityculling, ImmediatelyFast, iris, iris-flywheel, fancymenu, lootbeams, gpumemleakfix, bobby, citresewn and euphoriapatcher, among others. — [itzg modrinth-exclude-include.json](https://raw.githubusercontent.com/itzg/docker-minecraft-server/master/files/modrinth-exclude-include.json)
- **itzg's CurseForge `globalExcludes`** has 179 entries, for example `sodium`, `sodium-extra`, `sodium-options-api`, `embeddium`, `rubidium`, `oculus`, `irisshaders`, `iris-flywheel-compat`, `entityculling`, `mouse-tweaks`, `fancymenu`, `drippy-loading-screen`, `appleskin`, `controlling`, `configured`, `ctm`, `skin-layers-3d`, `sound-physics-remastered` and `zoomify`. It also force-includes `simply-tooltips`, `sdm-ui-lib` and `geckolibbetterfps`. — [itzg cf-exclude-include.json](https://raw.githubusercontent.com/itzg/docker-minecraft-server/master/files/cf-exclude-include.json)

### Inferences
- Concrete workflow:
  1. Author the pack in Prism or packwiz, tagging each mod's side.
  2. Export the client pack as `.mrpack` with `env` filled in (Prism, packwiz `modrinth export`, or the Modrinth app).
  3. For a manual server zip, copy `mods/` minus client-only jars, plus `config/`, `defaultconfigs/`, `kubejs/` (server scripts and data), `datapacks/` if used, and any `server-overrides`. Do not include `options.txt`, `shaderpacks/` or `resourcepacks/`, which are client only. Datapack-style resource reloads are the exception.
  4. Boot the server once headless to catch crashes from mislabeled mods. Use `MODRINTH_EXCLUDE_FILES` in Docker for any found.
- Because `MODRINTH_LOADER` is documented only for forge, fabric and quilt, the safest Docker route for a NeoForge pack is to let the mrpack's `dependencies` (`neoforge` version) drive the loader install. The alternative is to set `TYPE=NEOFORGE` and mount a prepared server `mods/` folder. Test which works with the current image.
- Watch the itzg default lists. They strip AppleSkin, Configured and Controlling even though some of these are harmless on servers, and they strip both Colorwheel and iris-flywheel. That is correct for those two, since they are client-only.

### Gaps
- I did not fetch the packwiz `modrinth export` / `curseforge export` docs that describe exactly how `side` maps to `env`. The [packwiz-installer](https://github.com/packwiz/packwiz-installer) `-s server` flag behavior is also unverified here.
- The itzg docs page does not explicitly confirm that NeoForge mrpacks auto-install NeoForge.
