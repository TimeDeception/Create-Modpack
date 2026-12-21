# Modpack Configuration & Tooling (NeoForge 1.21.1, Prism Launcher)

Research date: 2026-12-21. Some items below were checked against the user's local Prism instance (`~/.local/share/PrismLauncher/instances/1.21.11`), which is the most direct primary source for the Prism file layout.

## Config file types and locations on NeoForge 1.21.1 (config/, serverconfig, defaultconfigs, library configs, in-game screens)

### Takeaway
NeoForge 1.21.1 has four config types: STARTUP, CLIENT, COMMON and SERVER. All four load from `config/` by default and use the file suffixes `-startup`, `-client`, `-common` and `-server`. SERVER configs can also be overridden per world in `saves/<world>/serverconfig`, and they are the only type synced to clients. When a config file is missing, FML copies it from the defaults folder (`defaultconfigs/`) before falling back to the mod's built-in defaults.

### Cited Findings
- The four types, for 1.21.1:
  - STARTUP (`-startup`): loaded on both sides from the config folder and read immediately on registration. Not synced, and it "can cause desyncs between the client and server" if used to toggle content.
  - CLIENT (`-client`): loaded only on the physical client. Read just before `FMLCommonSetupEvent`. Not synced.
  - COMMON (`-common`): loaded on both sides. Read just before `FMLCommonSetupEvent`. Not synced.
  - SERVER (`-server`): loaded on both sides from the config folder, can be overridden per world, read just before `ServerAboutToStartEvent`, and synced to the client.
  — [NeoForge docs 1.21.1: Configuration](https://docs.neoforged.net/docs/1.21.1/misc/config/)
- Default locations are `.minecraft/config` on the client and `<server_folder>/config` on the server. Per-world SERVER overrides go in `.minecraft/saves/<world_name>/serverconfig` on the client and `<server_folder>/world/serverconfig` on a dedicated server. — [NeoForge docs 1.21.1](https://docs.neoforged.net/docs/1.21.1/misc/config/)
- Some config values only take effect after the world restarts. — [NeoForge docs (1.21.x config page, via search snippet)](https://docs.neoforged.net/docs/1.21.3/misc/config)
- **How defaults are seeded.** FML's `ConfigTracker` resolves a defaults directory with `FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath())`. If a config file doesn't exist yet, `setupConfigFile` copies the same-named file from that directory ("Loading default config file from path {}"). Otherwise it writes the spec defaults. The copy step does not check config type, so it applies to any file-backed config. A corrupt or unreadable config is backed up, deleted and recreated through the same path, which means from defaults when present. An override directory (`configOverrideBasePath`, the world `serverconfig` folder for SERVER configs) takes precedence when it already contains the file. — [FancyModLoader ConfigTracker.java (main)](https://raw.githubusercontent.com/neoforged/FancyModLoader/main/loader/src/main/java/net/neoforged/fml/config/ConfigTracker.java)
- In-game config screens: mods register `IConfigScreenFactory`, usually `ConfigurationScreen::new`, and players open them from Mods → select mod → "Config". STARTUP, COMMON and CLIENT options are always editable. SERVER options can only be edited "when playing on a world locally" and are disabled on a remote server or another player's LAN world. — [NeoForge docs 1.21.1](https://docs.neoforged.net/docs/1.21.1/misc/config/)
- The YOSBR docs show a library-style JSON5 config path (`config/roughlyenoughitems/config.json5`). Non-NeoForge config libraries write their own files under `config/`, not the TOML spec system. — [YOSBR on Modrinth (via search snippet)](https://modrinth.com/mod/yosbr)
- Seeding new-world settings: the World Config mod lets server admins set initial values for new worlds from `config/worldconfig.toml`. It supports NeoForge 1.21.1 (21.1.226+). — [World Config on Modrinth](https://modrinth.com/mod/world-config)

### Inferences
- Practical rule for packs: put the configs you want enforced in `config/`. Put SERVER-type configs that should be defaults (rather than forced values) in `defaultconfigs/`, where they are copied only when the target file is missing. On 1.21.1 SERVER configs live in `config/` globally, and `saves/<world>/serverconfig` is only an override layer. This differs from older Forge (1.20.1 and earlier), where per-world serverconfig was the primary location. Pack authors porting older guides should expect this.
- The default value of `FMLConfig.defaultConfigPath()` is believed to be `defaultconfigs`, set in `config/fml.toml` as `defaultConfigPath`. The user's local instance does have a `minecraft/defaultconfigs/` folder, which supports this, but I did not fetch the FMLConfig source to confirm it.
- Updating a mod's config in a pack update does not overwrite users' existing files if you ship it only in `defaultconfigs/`. Ship it in `config/` (an override) to force it.

### Gaps
- I did not verify the exact file locations and formats for Cloth Config (typically `config/<modid>.json` or `.toml`), YACL (`config/<modid>.json5`), owo-lib (`config/<modid>.json5`), Fzzy Config (`config/<modid>/...toml`) or Konfig. These come from general knowledge and should be checked per mod.
- Whether FML copies per-world SERVER defaults into `saves/<world>/serverconfig` on world creation (the older Forge behavior) on 1.21.1 was not confirmed. The ConfigTracker code suggests defaults are copied into whichever path is being loaded.

## Shipping default settings: options.txt, keybinds, servers.dat

### Takeaway
Don't ship a raw `options.txt` as an override, because it clobbers user settings on every update. Use a "defaults copied once if missing" mod instead. On NeoForge, YOSBR ("Your Options Shall Be Neoforged") copies `config/yosbr/options.txt` to `options.txt` and mirrors nested config files only when the target is missing.

### Cited Findings
- YOSBR "will copy /config/yosbr/options.txt into /options.txt if it doesn't exist". The same applies to nested paths: `config/yosbr/config/roughlyenoughitems/config.json5` goes to `config/roughlyenoughitems/config.json5` when that target is missing. — [YOSBR Modrinth (search snippet)](https://modrinth.com/mod/yosbr)
- A NeoForge port called "Your Options Shall Be Neoforged (YOSBR)" exists. — [Minecraft Bible listing](https://www.minecraftbible.com/mods/project/yosbr-neo)
- "Your Options Must Be Respected" is a separate fork aimed at launchers that pre-create `options.txt`. It advises that the default `options.txt` contain the correct `version` key (data version), for example 3955 for 1.21.1. — [CurseForge: Your Options Must Be Respected](https://www.curseforge.com/projects/1574981)
- Default Options (CurseForge project 232131) is another option for shipping default options and keybinds. — [CurseForge: Default Options](https://www.curseforge.com/projects/232131)

### Inferences
- Because Prism and some other launchers may create `options.txt` before first launch, a plain YOSBR "if missing" check can be defeated. Test on a fresh install from your exported pack. If needed, use the "Must Be Respected" fork or Default Options.
- `servers.dat` (multiplayer server list) can be shipped in overrides. That overwrites players' own server list on update. YOSBR-style mirroring (`config/yosbr/servers.dat`) may work, since YOSBR mirrors arbitrary files, but this is unverified.

### Gaps
- Exact Default Options behavior on 1.21.1 NeoForge (keybind-only vs full options, `config/defaultoptions/`) was not verified.
- Whether YOSBR-Neo mirrors non-config root files like `servers.dat` was not confirmed.

## Content tweaking without coding: KubeJS, datapacks/global datapacks, CraftTweaker, FTB Quests

### Takeaway
KubeJS 2101.x (7.x, for 1.21) handles most pack customization:
- `server_scripts/` covers recipes and tags and reloads with `/reload`.
- `startup_scripts/` covers registries.
- `client_scripts/` covers client-side changes.
- `kubejs/data` and `kubejs/assets` act as always-loaded datapacks and resource packs.
- On 1.21+, JEI, REI and EMI are all controlled through the unified `RecipeViewerEvents`.

Global datapack loaders (Open Loader, Paxi, Global Packs) apply datapacks to every world.

### Cited Findings
- KubeJS folder structure: `startup_scripts/`, `server_scripts/`, `client_scripts/`, `data/`, `assets/`, `config/` and `exported/`. The `data` folder "acts just like the data folder inside of a datapack – however, it will always load". `assets` does the same for resource packs. `config/` is KubeJS's own config storage. — [KubeJS wiki: Folder Structure](https://kubejs.com/wiki/folder-structure)
- Recipe scripts go in `server_scripts/` and are applied with `/reload`. Syntax (inside `ServerEvents.recipes(event => {...})`):
  - Remove by output: `event.remove({ output: 'minecraft:stone_pickaxe' })`
  - Remove by recipe ID: `event.remove({ id: 'minecraft:glowstone' })`
  - Remove by mod: `event.remove({ mod: 'farmersdelight' })`
  - Remove by type: `event.remove({ type: 'minecraft:campfire_cooking' })`
  - A single object requires all of its conditions to match. An array of objects matches any of them.
  - Shaped: `event.shaped(Item.of('minecraft:stone', 3), ['A B', ' C ', 'B A'], { A: ..., B: ..., C: ... })`
  - Shapeless: `event.shapeless(output, [inputs])`, maximum 9 inputs.
  - Replace an ingredient: `event.replaceInput({ input: 'minecraft:stick' }, 'minecraft:stick', '#minecraft:saplings')`. `replaceOutput` takes the same three arguments.
  - Find recipe IDs with advanced tooltips (F3+H).
  — [KubeJS wiki: Editing Recipes](https://kubejs.com/wiki/tutorials/recipes)
- KubeJS 7.0 is the 1.21 major update, and it merged all mod integration into one system. — [KubeJS wiki: 7.0 (1.21)](https://kubejs.com/wiki/other/major-updates/7.0)
- Recipe-viewer hiding:
  - `RecipeViewerEvents` is only on 1.21+. Older versions use `JEIEvents` and `REIEvents`.
  - `addEntries`, `removeEntries` and `removeEntriesCompletely` work for item and fluid entries in JEI, REI and EMI.
  - `groupEntries` works in REI only.
  - The events can run from `client_scripts/` or `server_scripts/`, but server-side "only 'item' and 'fluid' types will work".
  — [KubeJS wiki: RecipeViewerEvents](https://kubejs.com/wiki/events/RecipeViewerEvents); [KubeJS wiki: JEI addon page](https://kubejs.com/wiki/addons/jei)
- Global datapack options for 1.21.1:
  - Open Loader loads datapacks from `config/openloader/data` and resource packs from `config/openloader/resources`. Both zipped and unpacked packs work. A `OpenLoader-neoforge-1.21.1-21.1.5` build exists.
  - Global Packs is configured with `global_packs.toml`.
  - Paxi (NeoForge, "1.20.4 – 1.21.1 ONLY") uses a `paxi` folder in config for data and resource packs applied to every world.
  — [Open Loader (CurseForge)](https://www.curseforge.com/projects/354339); [Paxi NeoForge (CurseForge)](https://www.curseforge.com/projects/1015157); [Global Packs file listing](https://www.curseforge.com/minecraft/mc-mods/globalpacks/files/6523247)

### Inferences
- For 1.21.1 recipe and tag work, KubeJS `server_scripts` plus `kubejs/data` covers most datapack needs without a separate global-datapack mod. Use Open Loader or Paxi when you want plain datapack zips, such as third-party datapacks.
- Hide removed items client-side with `RecipeViewerEvents.removeEntriesCompletely` in `client_scripts/` (or `server_scripts/` for items and fluids). This keeps JEI, EMI and REI consistent.
- Tag editing uses `ServerEvents.tags('item', event => { event.add(...)/event.remove(...) })` in `server_scripts`. This comes from general knowledge; the wiki has a separate "Editing Tags" page I did not fetch.

### Gaps
- I did not fetch exact `RecipeViewerEvents.removeEntries` argument syntax (it is on wiki subpages), `ServerEvents.tags` syntax, or `startup_scripts` item-registration syntax for 2101.x.
- CraftTweaker (ZenScript, `scripts/*.zs`) on 1.21.1 NeoForge was not researched. Its availability and status for 1.21.1 are unverified.
- FTB Quests on 1.21.1 was not researched in this pass. From general knowledge: quests are edited in-game in edit mode and stored as SNBT under `config/ftbquests/quests/`. Verify before relying on this.

## Pack tooling: Prism instance layout, packwiz, mrpack, CurseForge export, Prism export

### Takeaway
A Prism instance has these parts:
- `instance.cfg`: settings.
- `mmc-pack.json`: component versions (Minecraft and NeoForge).
- `minecraft/`: the game directory.
- `minecraft/mods/.index/*.pw.toml`: Prism-written, packwiz-compatible metadata, including `side`.

packwiz manages the same metadata in a git-friendly repo, exports to `.mrpack` or CurseForge format, and can self-update clients and servers through `packwiz-installer-bootstrap`. `.mrpack` is a zip containing `modrinth.index.json` plus `overrides/`, `client-overrides/` and `server-overrides/`.

### Cited Findings
- **Prism instance layout** (observed in the local instance):
  - Instance root files: `instance.cfg` (`[General]` with `InstanceType=OneSix`, `name`, Java path and version, play time), `mmc-pack.json`, plus `minecraft/` and the icon.
  - `mmc-pack.json` has `formatVersion: 1` and `components`. In this instance the components are `org.lwjgl3` 3.3.3, `net.minecraft` 1.21.1 (`important: true`) and `net.neoforged` 21.1.268 (`cachedRequires` `equals 1.21.1`).
  - `minecraft/` contains `config/`, `defaultconfigs/`, `mods/`, `resourcepacks/`, `saves/`, `shaderpacks/`, `logs/` and other folders.
  — Local file: `~/.local/share/PrismLauncher/instances/1.21.11/{instance.cfg,mmc-pack.json}`
- **Prism-written `.pw.toml`** (observed in `minecraft/mods/.index/advanced-core-info.pw.toml`):
  - Standard packwiz fields: `filename`, `name`, `side = 'both'`, `[download]` with `hash`, `hash-format = 'sha512'`, `mode = 'url'` and `url = 'https://cdn.modrinth.com/...'`, and `[update.modrinth]` with `mod-id` and `version`.
  - Prism-specific extension keys: `x-prismlauncher-dependencies`, `x-prismlauncher-loaders = ['neoforge']`, `x-prismlauncher-mc-versions`, `x-prismlauncher-release-type` and `x-prismlauncher-version-number`.
  — Local file: `~/.local/share/PrismLauncher/instances/1.21.11/minecraft/mods/.index/advanced-core-info.pw.toml`
- **packwiz workflow:**
  - Work in a dedicated folder. `packwiz init` creates `pack.toml` (name, MC version, loader version; a version is needed for Modrinth export) and `index.toml` (file list with hashes).
  - Add mods with `packwiz modrinth install <mod>` or `packwiz curseforge install <mod>`. Update with `packwiz update <mod>` or `packwiz update --all`.
  - Run `packwiz refresh` after manually editing, adding or removing files.
  - `packwiz curseforge import <zip>` imports a CurseForge pack and overwrites files, so use git. `packwiz curseforge detect` switches files to CurseForge downloads.
  - Export with `packwiz modrinth export` or `packwiz curseforge export`.
  — [packwiz: Getting started](https://packwiz.infra.link/tutorials/creating/getting-started/)
- **packwiz `.pw.toml` spec:**
  - `name` and `filename` are required. `filename` is relative to the toml file and may not escape the pack root.
  - `side` is `both`, `client` or `server`. `server` means the dedicated server; `client` means the client including its integrated server.
  - `[download]` requires `url`, `hash` and `hash-format` (sha256, sha512, sha1, md5 or murmur2).
  - `[update.modrinth]` takes `mod-id` and `version`. `[update.curseforge]` takes `project-id` and `file-id`.
  - `[option]` takes `optional`, `default` and `description` for user-selectable optional mods.
  — [packwiz: mod toml format](https://packwiz.infra.link/reference/pack-format/mod-toml/)
- **packwiz-installer-bootstrap:**
  - Client (MultiMC/Prism): put the jar in the instance's `.minecraft` folder (next to `options.txt`). Set the pre-launch command to `"$INST_JAVA" -jar packwiz-installer-bootstrap.jar https://[your-server]/pack.toml`. Then export the instance zip for players to import; the installer updates the pack on each launch.
  - Server: `java -jar packwiz-installer-bootstrap.jar -g -s server https://[your-server]/pack.toml`, where `-g` means no GUI and `-s server` downloads server-side files only.
  - itzg docker-minecraft-server supports packwiz via `PACKWIZ_URL`.
  - Hosting needs any HTTP(S) host; Netlify, GitHub Pages and GitLab Pages are suggested. `packwiz serve` serves `http://localhost:8080/pack.toml` for local testing.
  — [packwiz: packwiz-installer](https://packwiz.infra.link/tutorials/installing/packwiz-installer/)
- **.mrpack format:**
  - Zip with `.mrpack` extension, MIME `application/x-modrinth-modpack+zip`. `modrinth.index.json` sits at the root.
  - Index fields: `formatVersion` (1), `game` (`minecraft`), `versionId`, `name`, optional `summary`, `files[]` and `dependencies`.
  - Each `files[]` entry has `path` (relative, no `..`), `hashes` (must include sha1 and sha512), optional `env` with `client`/`server` values of `required`, `optional` or `unsupported` (optional files are offered as a user choice), `downloads` and `fileSize`.
  - On Modrinth, allowed download hosts are `cdn.modrinth.com`, `github.com`, `raw.githubusercontent.com` and `gitlab.com`.
  - `dependencies` keys are `minecraft`, `forge`, `neoforge`, `fabric-loader` and `quilt-loader`.
  - `overrides/` is copied to the instance root. `server-overrides/` and `client-overrides/` are applied afterward on their side and overwrite matching files.
  — [Modrinth support: Modrinth Modpack Format (.mrpack)](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack)
- **CurseForge packs:**
  - Mods hosted on CurseForge must be referenced in `manifest.json`, not bundled.
  - `overrides/` holds config, scripts and other folders.
  - Non-CurseForge mods may go in `overrides/mods` only if they are on CurseForge's approved third-party list. "Personal permissions will not be accepted", and unlisted mods get the pack rejected. The policy wording was labeled "provisional".
  — [CurseForge support article 9000197908](https://support.curseforge.com/support/solutions/articles/9000197908)
- Some CurseForge authors opt out of third-party distribution, and tools like Curse Maven will not serve those files. This is a secondary claim. — [Modrinth "downloader" mod page (search snippet)](https://modrinth.com/mod/downloader); [Modrinth blog: modpack changes](https://blog.modrinth.com/p/modpack-changes)
- **Prism export:** MultiMC, Prism's upstream, exports instances as a zip or as a Modrinth pack, with fields for name, version and description and a file-inclusion picker. Prism's official wiki export page was not found (404). — [MultiMC wiki: Export Instance](https://www.github.com/MultiMC/Launcher/wiki/Export-Instance)

### Inferences
- Because Prism writes packwiz-format `.pw.toml` files into `mods/.index/`, a Prism instance's `minecraft/` folder is close to a packwiz pack. You can run `packwiz init` there, or copy the `.index` files into a packwiz repo, then `packwiz refresh`. packwiz tolerates the extra `x-prismlauncher-*` keys, though I did not verify this. Set `side = 'client'` on client-only mods (shaders loaders, minimaps, HUD mods) so `packwiz modrinth export` and `-s server` exclude them from servers.
- Distribution options:
  - Modrinth-only packs: `packwiz modrinth export`, or Prism's export to `.mrpack`.
  - CurseForge: `packwiz curseforge export`. Check that every non-CF mod is on the approved list.
  - Private friend packs: GitHub Pages plus `packwiz-installer-bootstrap` as a Prism pre-launch command gives auto-updates.

### Gaps
- Prism's own export dialog details (CurseForge export support, optional-file handling, how `side` maps to `env`) were not confirmed from Prism docs; the Prism wiki URL returned 404.
- The exact `manifest.json` schema (`minecraft.modLoaders[].id` such as `neoforge-21.1.x`, `files[].projectID/fileID/required`, `overrides`) was not fetched from a primary source. A GDLauncher manifest-format doc exists: https://gdlauncher.com/docs/modpack-manifest-format
- How packwiz maps `side` to `.mrpack` `env` (believed: client→client required/server unsupported) was not verified. The GitHub Pages hosting tutorial URL 404'd.

## Versioning, changelogs, git, testing workflow

### Takeaway
Keep the pack in git, which packwiz is designed for: its import warns that files are overwritten, so use version control. Set the pack version in `pack.toml` because Modrinth export requires it. Share logs through mclo.gs, which Prism's log viewer uploads to directly.

### Cited Findings
- packwiz recommends version control such as Git, since import overwrites files. A pack version in `pack.toml` is needed for Modrinth export. — [packwiz: Getting started](https://packwiz.infra.link/tutorials/creating/getting-started/)
- Prism log upload: right-click the instance, open the logs view, pick a file from `logs/` (for example `latest.log`) in the dropdown and click Upload, which goes to mclo.gs. — [Modrinth support: Minecraft logs](https://support.modrinth.com/en/articles/9005261-minecraft-logs)
- About mclo.gs:
  - It does not support JVM crash logs (`hs_err_pid`) and won't remove access tokens from them; sanitize those by hand.
  - Uploads are deleted 90 days after last view.
  - It redacts sensitive information such as IP addresses.
  — [Modrinth support: Minecraft logs](https://support.modrinth.com/en/articles/9005261-minecraft-logs)
- Crash reports are in `crash-reports/` and named `crash-yyyy-mm-dd_hh.mm.ss-client.txt`. — [MultiMC wiki: Crash reports](https://www.github.com/MultiMC/Launcher/wiki/Crash-reports)
- `packwiz serve` lets you test the full download and update flow locally before publishing. — [packwiz-installer docs](https://packwiz.infra.link/tutorials/installing/packwiz-installer/)

### Inferences
- Suggested workflow:
  1. Keep the packwiz repo in git, with one commit per mod add or update.
  2. Tag releases that match the `pack.toml` `version`. Use semver-ish numbering: bump major for world-breaking changes such as mod removals or worldgen changes.
  3. Generate changelogs from the git diff of `.pw.toml` files.
  4. Before each release, test in a fresh Prism instance via the bootstrap and on a dedicated server with `-s server`.
- To find a bad mod, use a binary search: disable half the mods (Prism's mod page can toggle mods, which renames them to `.jar.disabled`), relaunch, and narrow down, keeping dependencies enabled. This is general community practice, not sourced here.

### Gaps
- I found no authoritative source on changelog tooling for packwiz (for example, git-diff-based generators) or on formal pack-versioning conventions.
- Prism's own documentation on the log uploader and mod toggling was not retrieved.
