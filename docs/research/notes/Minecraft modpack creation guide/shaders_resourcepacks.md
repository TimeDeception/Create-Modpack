# Shaders and Resource Packs for a NeoForge 1.21.1 / Create 6 Modpack

Research date: 2026-12-21. Version data was pulled from the Modrinth API (`api.modrinth.com/v2/project/<slug>/version?game_versions=["1.21.1"]&loaders=["neoforge"]`) on that date.

## Shader loaders on NeoForge 1.21.1 (Iris vs Oculus, Sodium, Create 6/Flywheel compat, Distant Horizons)

### Takeaway

Use official **Iris for NeoForge plus Sodium for NeoForge**. Iris has published native NeoForge 1.21.1 builds since 1.8.0 (Nov 2024). Oculus has no NeoForge 1.21.1 release, and its unofficial forks are archived or niche. For Create 6, add exactly one Flywheel/Iris bridge: **Colorwheel** (newer, better pack support, still updated in Dec 2026) **or** **Iris & Oculus Flywheel Compat**. The two are mutually incompatible. Distant Horizons works with Iris only when the shader pack has DH support.

### Cited Findings

- Iris lists Fabric, NeoForge and Quilt as loaders and covers 1.21.x. License is LGPL-3.0-only. — [Modrinth: Iris](https://modrinth.com/mod/iris)
- Iris NeoForge builds for 1.21.1 (Modrinth API): 1.8.0-beta.1 through beta.5 targeted MC 1.21 (Aug–Sep 2024). **1.8.0+1.21.1-neoforge** came out on 2024-11-17, then 1.8.1 (2024-12-02), 1.8.6, 1.8.7/1.8.8 (2025-02-20), **1.8.12** (2025-06-17, changelog "This fixes support for Pixelmon"), and **1.8.14-beta.1+1.21.1-neoforge** (2026-06-13, changelog "Updates to Sodium 0.8, and fixes a few old bugs"; the version string says "beta" but Modrinth marks it as release type). — [Modrinth Iris versions](https://modrinth.com/mod/iris/versions)
- **Sodium is a hard dependency** of every Iris NeoForge build. Iris 1.8.12 pins Sodium **mc1.21.1-0.6.13-neoforge** (version id Pb3OXVqC). Iris 1.8.14-beta.1 pins Sodium **mc1.21.1-0.8.13-neoforge** (uMOpc5uV). Sodium NeoForge 1.21.1 builds go up to 0.8.15 (2026-12-08). — [Modrinth Sodium versions](https://modrinth.com/mod/sodium/versions); the Iris installer also "Automatically downloads and installs Iris and Sodium" — [irisshaders.dev/download](https://www.irisshaders.dev/download)
- Oculus: the Modrinth API returns **0 NeoForge 1.21.1 versions** for the `oculus` slug. Search results show only unofficial forks for 1.21.1. NeOculus is archived ("will not receive any further updates"). ForgeOculus is a port of NeOculus. NeOPoculus requires Embeddium, replaces Iris/Oculus, and reports that some packs do not load. Monocle is an addon that lets Iris render through Embeddium. — [Modrinth NeOculus](https://modrinth.com/mod/neopoculus), [CurseForge ForgeOculus](https://curseforge.com/minecraft/mc-mods/forgeoculus), [Modrinth ForgeOculus](https://modrinth.com/mod/forgeoculus)
- Embeddium's last NeoForge 1.21.1 build is 1.0.15+mc1.21.1, dated 2025-01-24. It declares Rubidium and "textrues-embeddium-options" as incompatible. — Modrinth API, [Embeddium](https://modrinth.com/mod/embeddium)
- **Iris & Oculus Flywheel Compat** ("iris-flw-compat"): client-side, CC0-1.0. Flywheel normally disables its instancing when a shader pack is active. This mod merges Flywheel's shader with the pack's shader so Create entities keep GPU instancing. It "can significantly improve FPS" with many entities. Create 6.0.0–6.0.9 needs 2.0.5+, and Create 6.0.9 needs 2.1.0+. It does not work with Flywheel below 1.0.6. Packs tested include BSL, Complementary (Reimagined), Sildur's Vibrant, SEUS Renewed, Photon and others. — [Modrinth iris-flw-compat](https://modrinth.com/mod/iris-flw-compat)
- iris-flw-compat's latest NeoForge 1.21.1 build is **1.21.1+2.4.0-release** (2026-05-06). It requires Iris and Sodium, with Create as an optional dependency. 2.3.0 fixed Sable/Create Aeronautics issues. 2.3.1 fixed Sable embedded Flywheel rendering and the Veil "Unsupported Uniform Type: unsigned int" error. 2.2.0 added an option to replace Create's checkerboard texture for shader compatibility. — [Modrinth 1.21.1+2.3.0](https://modrinth.com/mod/iris-flw-compat/version/1.21.1+2.3.0-release), Modrinth API
- **Colorwheel** (LGPL-3.0-only, client-required/server-unsupported) "makes Flywheel and Iris compatible… play with Create 6 while using shaders and still have good performance". The author says it has "much better" compatibility than Iris Flywheel Compat and includes the indirect backend ("+30% FPS in large Create factories"). Steam Deck benchmark, BSL Low, 1089 waterwheels: Flywheel off 2 fps, Create Better FPS 5 fps, Colorwheel 50 fps. "Iris/Oculus is the only hard dependency"; Colorwheel disables itself if no Flywheel mod is present. — [Modrinth Colorwheel](https://modrinth.com/mod/colorwheel)
- Colorwheel conflict: "As of version 1.0, Iris Flywheel Compat is incompatible with Colorwheel due to conflicting mixins. This won't be fixed." The Modrinth metadata marks iris-flw-compat as `incompatible`. The latest NeoForge 1.21.1 build is **1.3.3+mc1.21.1** (2026-12-05). Optional dependencies: Create, Sable, colorwheel-patcher, flw-vanillin. — [Modrinth Colorwheel](https://modrinth.com/mod/colorwheel), Modrinth API
- Shader packs that officially support Colorwheel: Complementary Unbound/Reimagined (since r5.7), Photon (v1.4), I Like Vanilla (v1.0.3), Solas (v3.2), Super Duper Vanilla (1.3.9), Euphoria Patches (1.7.0), Glimmer, Just Colored Lighting, RenderPearl, Spooklementary, Steadfast, Bliss (Unstable branch), Eclipse, and Shrimple (WIP). BSL 10.1, Bliss 2.1.1–2.1.2 and Rethinking Voxels 0.1-beta9 work through the separate **Colorwheel-Patcher** mod. Create Better FPS is compatible. — [Modrinth Colorwheel](https://modrinth.com/mod/colorwheel)
- Colorwheel tip: packs often disable Entity Shadows / Block Entity Shadows by default. Enable them so Create contraptions cast shadows and light. — [Modrinth Colorwheel](https://modrinth.com/mod/colorwheel)
- Known issue: the "Flywheel OIT Fix" mod's author reports that Create shafts and cogwheels can render as blown-out white shapes under shader packs on NeoForge 1.21.1. The author attributes this to Flywheel's order-independent-transparency path being duplicated in iris-flywheel-compat and says the fix is meant to go upstream. I did not verify whether it is resolved. — [CurseForge Flywheel OIT Fix](https://www.curseforge.com/minecraft/mc-mods/flywheel-oit-fix)
- **Distant Horizons**: one jar covers NeoForge and Fabric for MC 1.20.6+. "DH 2.1.0+ only works with Iris 1.7+ and only with shaders built with DH support in mind. DH 2.0 and older don't work with Iris." License LGPL-3.0-only. Client-optional/server-optional, and it works client-only in multiplayer. Latest NeoForge 1.21.1 build is 3.4.1-1.21.1 (2026-12-09). — [Modrinth Distant Horizons](https://modrinth.com/mod/distanthorizons), Modrinth API
- Packs that state DH support on their pages: Sildur's Vibrant ("Support for Distant Horizons and Voxy"), Solas (DH, Voxy), Super Duper Vanilla (DH, Voxy, Colorwheel and Physics Mod "through dedicated integrations"). — [Sildur's](https://modrinth.com/shader/sildurs-vibrant-shaders), [Solas](https://modrinth.com/shader/solas-shader), [Super Duper Vanilla](https://modrinth.com/shader/super-duper-vanilla)

### Inferences

- Recommended stack: NeoForge 21.1.x + Sodium (NeoForge) + Iris (NeoForge) + Colorwheel (+ Colorwheel-Patcher if you ship BSL). Pick Iris 1.8.12 with Sodium 0.6.13 for the long-stable pair, or Iris 1.8.14-beta.1 with Sodium 0.8.13 for the newer Sodium 0.8 line. Pin the exact Sodium version Iris declares. Sodium 0.8.14/0.8.15 came out after the last Iris 1.21.1 build, so test before bumping.
- Do not build a 1.21.1 NeoForge pack on Oculus/Embeddium. Many 1.21.1 Create packs ran Embeddium in 2024, but its last 1.21.1 build is from Jan 2025, and Oculus never shipped an official NeoForge 1.21.1 build.
- Choose Colorwheel over iris-flw-compat for a new pack in Dec 2026. It is updated more recently (Dec 2026 vs May 2026), more shader devs officially support it, it has a performance-focused indirect backend, and Create's own ecosystem (Sable/Aeronautics) is listed as optional integration. Keep iris-flw-compat as the fallback if a specific pack misbehaves. Never ship both.
- Without either bridge, Flywheel falls back to its non-instanced path when shaders are on, so big Create builds lose most of Flywheel's performance benefit.

### Gaps

- No official Create/Flywheel GitHub statement on native Iris support was found. Both bridges are third-party.
- I did not confirm whether Iris 1.8.14-beta.1 is formally "beta" or "release" (the name and the Modrinth type disagree).
- The current state of the Flywheel OIT white-shaft bug under Colorwheel was not verified.
- Which DH version range Iris 1.8.x on NeoForge 1.21.1 officially pairs with was not confirmed.

## Shader pack recommendations by hardware tier and redistribution licensing

### Takeaway

Integrated GPUs (Intel UHD 620 class) should use very light packs: MakeUp Ultra Fast (shadows off), Miniature Shader, Complementary Reimagined on its Potato/Low profile, or I Like Vanilla. Mid-range GPUs suit Complementary Reimagined/Unbound (Medium), BSL, Super Duper Vanilla or Sildur's Vibrant (Medium/High). High-end GPUs suit Complementary Unbound (High/Ultra), Photon, Solas or Bliss/Eclipse. Licensing differs a lot. Most packs allow modpack inclusion **only via the Modrinth/CurseForge dependency system**, not by bundling the zip. BSL and Photon are restrictive.

### Cited Findings

Modrinth metadata as of 2026-12-21 (license / all-time downloads / loaders):

- Complementary Reimagined: custom license / 76.7M / Iris, OptiFine. Profiles range "from Potato to Ultra". Officially supports Colorwheel since r5.7. — [Modrinth](https://modrinth.com/shader/complementary-reimagined), [Colorwheel](https://modrinth.com/mod/colorwheel)
- Complementary Reimagined License §1.2: "This Pack is allowed to be added to a Modpack" if it is "visibly credited in the Modpack's description", "The contents of This Pack must not be modified in any way", and it is "added to the Modpack by using Modrinth or [CurseForge]". "It is not allowed to redistribute This Pack using a direct file upload." Anything not granted is All Rights Reserved. — [License.txt](https://github.com/ComplementaryDevelopment/ComplementaryReimagined/blob/main/License.txt)
- Complementary Unbound: custom license (ComplementaryShadersV4 License.txt) / 50.3M. — [Modrinth](https://modrinth.com/shader/complementary-unbound). I did not read the Unbound license text separately. It is likely similar but unverified.
- BSL Shaders: All-Rights-Reserved / 33.5M. Its description says you are not allowed to "Redistribute the shaderpack without my permission". — [Modrinth BSL](https://modrinth.com/shader/bsl-shaders)
- Super Duper Vanilla: FlameRender TM Studios License / 8.7M. §1.3 allows redistribution "as part of a modpack" if "The modpack includes a copy of this license and copyright notice" and the project/author are "visibly credited in the description". It describes itself as a "performance optimized shader pack" with PBR, SSAO/SSR, experimental SSGI, voxel clouds and volumetrics. — [LICENSE](https://github.com/Eldeston/Super-Duper-Vanilla/blob/master/LICENSE), [Modrinth](https://modrinth.com/shader/super-duper-vanilla)
- Miniature Shader: **MIT** / 5.5M. Designed to be "very lightweight… keep with Minecraft's model-like appearance without compromising performance." — [Modrinth](https://modrinth.com/shader/miniature-shader)
- I Like Vanilla: What42's Shader License 2.2 / 3.3M. §2.2 allows redistribution "as part of a larger software package (such as… a Minecraft modpack)" only if the pack and its base packs are "clearly credited everywhere" the modpack is distributed and the copy is "not modified in any way". Supports Colorwheel since v1.0.3. — [LICENSE](https://github.com/What42Pizza/I-Like-Vanilla/blob/main/LICENSE), [Modrinth](https://modrinth.com/shader/i-like-vanilla)
- MakeUp Ultra Fast: **LGPL-3.0-or-later** / 15.3M. "aims to provide the best quality / performance ratio… All the effects are optional". "Shadows and depth of field are resource-intensive effects. You can remove them if you need more performance." — [Modrinth](https://modrinth.com/shader/makeup-ultra-fast-shaders)
- Sildur's Vibrant: All-Rights-Reserved / 0.93M on Modrinth (mostly distributed elsewhere). "high performance and compatibility with many systems, like mac and intel gpus… medium or high should work fine on a GTX 960". Modpack Policy: "Permission is not required for modpacks hosted on CurseForge or Modrinth… as long as you use the platform's built-in system. Do not bundle or re-host the raw .zip file inside your project download." Supports DH and Voxy. — [Modrinth Sildur's](https://modrinth.com/shader/sildurs-vibrant-shaders)
- Solas: All-Rights-Reserved / 19.8M. "fantasy stylized shaderpack… at a moderate performance cost". Has a built-in PBR pack and supports LabPBR/OldPBR, DH and Voxy. Iris is the "Preferred loader". Supports Colorwheel since v3.2. — [Modrinth Solas](https://modrinth.com/shader/solas-shader)
- Photon: custom license / 30.6M. "You may not redistribute Photon Shaders or derivative works on platforms that provide direct or indirect monetary compensation to creators (e.g. Modrinth, CurseForge) without my explicit written permission." The license also mentions modpacks under a separate clause. — [Photon LICENSE](https://github.com/sixthsurge/photon/blob/main/LICENSE)
- Every pack listed supports both Iris and OptiFine loaders and has builds up to the 26.x versions, so 1.21.1 is covered. — Modrinth API project metadata

### Inferences

- Suggested tiers (inferred from the pack descriptions above; I found no benchmark data):
  - **Integrated / iGPU (Intel UHD 620, older APUs):** MakeUp Ultra Fast with shadows/DoF off, or Miniature Shader. Complementary Reimagined Potato is the "nice-looking but light" choice. Turn the render distance down to 6–8 chunks.
  - **Mid (GTX 1060/RX 580 to RTX 3060 class):** Complementary Reimagined (Medium/High), BSL, Super Duper Vanilla, Sildur's Vibrant Medium/High (the dev cites GTX 960 for Medium/High), I Like Vanilla.
  - **High (RTX 3070+/RX 6800+):** Complementary Unbound High/Ultra, Photon, Solas, Bliss/Eclipse. Pair with DH-capable packs if DH is shipped.
- For a Create pack, prefer packs with official Colorwheel support: Complementary, Photon, I Like Vanilla, Solas, Super Duper Vanilla. BSL needs Colorwheel-Patcher.
- Safest legal approach: reference packs as Modrinth/CurseForge dependencies in the modpack manifest (`modrinth.index.json` / CurseForge manifest) rather than embedding the zips in overrides. Only MIT (Miniature) and LGPL (MakeUp) packs clearly allow embedding the file, and they still need license or attribution compliance. Super Duper Vanilla and I Like Vanilla allow redistribution with credit and license copy. Complementary and Sildur's explicitly forbid direct-upload bundling. BSL needs permission. Photon forbids redistribution on Modrinth/CurseForge without written permission.

### Gaps

- No quantitative FPS benchmarks per pack on Intel UHD 620 were found.
- I did not read the Complementary Unbound, Photon (full modpack clause) or MakeUp license texts beyond the metadata and quoted lines.
- Licenses for Bliss, Eclipse and Euphoria Patches were not checked.

## Resource packs: pack_format, old packs, Create-themed packs, Fresh Animations/EMF/ETF, connected textures, permissions

### Takeaway

1.21/1.21.1 use **resource pack format 34** (data pack 48). Older packs show an "incompatible" warning but can usually still be enabled, since texture-only packs mostly still work. Fresh Animations works on NeoForge 1.21.1 via **EMF + ETF**, which both have current native NeoForge builds. For connected textures on NeoForge 1.21.1, **Fusion** is native. Continuity's NeoForge 1.21.1 build needs Sinytra Connector + Forgified Fabric API.

### Cited Findings

- 1.21 and 1.21.1 use resource pack format **34** and data pack format **48**. 1.20.1 uses **15**/15. 1.16.2–1.16.5 use **6**, and 1.16–1.16.1 use **5**. When the number "does not match the game's supported format, Minecraft displays a warning in the pack list". A pack with a higher number shows as "incompatible". `pack.mcmeta` can declare a `supported_formats` range (added around 23w31a/1.20.2) and `overlays`. Since 25w31a, packs use `min_format`/`max_format`. — [Minecraft Wiki: Pack format](https://minecraft.wiki/w/Pack_format)
- **Fresh Animations** (resourcepack, loader "minecraft") latest is 1.11.2 (2026-11-01), declared for 1.20–1.21.11 including 1.21.1. It needs EMF/ETF. Terms: "YOU MAY… include this resource pack in your mod pack or server". "YOU MAY NOT: redistribute this resource pack". Modrinth license field: "See Terms of Use in Description". Download count is 54.9M. — [Modrinth Fresh Animations](https://modrinth.com/resourcepack/fresh-animations), Modrinth API
- **Entity Model Features** latest NeoForge 1.21.1 build is 3.3.17-neoforge-1.21 (2026-12-20). It requires **Entity Texture Features**, whose latest NeoForge build is 7.2.11-neoforge-1.21 (2026-12-20). — Modrinth API, [EMF](https://modrinth.com/mod/entity-model-features), [ETF](https://modrinth.com/mod/entitytexturefeatures)
- **Continuity** NeoForge 1.21.1 has a single build, 3.0.0+1.21.neoforge (2024-12-10). It declares **Sinytra Connector** and **Forgified Fabric API** as required dependencies. — Modrinth API, [Continuity](https://modrinth.com/mod/continuity)
- **Fusion (Connected Textures)** is a native Forge/NeoForge library: "allows resource packs to use additional texture and model types such as connected textures!" Its latest NeoForge 1.21.1 build is 1.3.18-neoforge-mc1.21.1 (2026-12-18). Client-required/server-unsupported, All-Rights-Reserved. It has official companion packs (Fusion Connected Glass, Connected Blocks, Block Transitions). — [Modrinth Fusion](https://modrinth.com/mod/fusion-connected-textures)
- Create-themed resource packs on Modrinth (search "create"), with license and newest MC version: Create: Sophisticated Backpacks (ARR, 1.21.8), Created Simple Storage Network (ARR, 1.21.1), Create Dark Mode (MIT, 1.20.1), Create PBR (ARR, 1.21.1), Create Ultra PBR (ARR), CCC (CC-BY-SA-4.0, 1.20.1). — [Modrinth search API](https://api.modrinth.com/v2/search?query=create&facets=[["project_type:resourcepack"]])
- Solas and other packs support LabPBR resource packs (relevant to Create PBR packs). — [Modrinth Solas](https://modrinth.com/shader/solas-shader)

### Inferences

- Vanilla 1.21.1 still lets you enable an old-format pack after a confirmation that it was made for another version. Texture/model packs from 1.20.1 generally work. 1.16-era packs may have broken textures where files were renamed or split between versions (e.g., 1.19.3 atlas changes, 1.20.x texture renames). Ship only packs that declare format 34 or a `supported_formats` range that includes 34.
- Create Dark Mode and CCC only list 1.20.1. They may load under 1.21.1 with the warning, but Create 6 changed GUI/textures, so test them.
- Prefer Fusion over Continuity in a native NeoForge pack to avoid pulling in Sinytra Connector. Use Continuity only if the pack already runs Connector.
- EMF/ETF and Fusion are client-only (Modrinth server_side "unsupported" for Fusion). They must not go into the server distribution.

### Gaps

- No dedicated "Fresh Animations x Create" pack for 1.21.1 was found on Modrinth.
- Whether EMF/ETF conflict with Create/Flywheel-rendered entities was not researched.
- I did not verify whether an official CTM (Chisel) build exists for NeoForge 1.21.1 (the Modrinth slug "ctm" returned nothing).
- I did not verify the exact wording of the 1.21.1 in-game confirmation for older-format packs from a primary source.

## Bundling and preconfiguration (folders, options.txt, iris.properties, client-only, default-options mods)

### Takeaway

Shader packs go in `shaderpacks/` and resource packs in `resourcepacks/`. Shaders are enabled through `config/iris.properties` (`shaderPack=`, `enableShaders=`), and per-pack settings live in `shaderpacks/<packname>.txt`. Resource packs are enabled through `options.txt` `resourcePacks`. To avoid overwriting user settings on updates, ship defaults through **Default Options** (BlayTheNinth, NeoForge 1.21.1 available) rather than a raw `options.txt`. YOSBR is Fabric-only. All shader and visual mods are client-only.

### Cited Findings

- Iris config keys read from `iris.properties` (Iris 1.21.1 branch source): `shaderPack`, `enableShaders` (on unless set to "false"), `allowUnknownShaders`, `enableDebugOptions`, `disableUpdateMessage`, `maxShadowRenderDistance` (default 32) and `colorSpace` (default SRGB). — [IrisConfig.java](https://github.com/IrisShaders/Iris/blob/1.21.1/common/src/main/java/net/irisshaders/iris/config/IrisConfig.java)
- Iris resolves the shader pack directory as `<gameDir>/shaderpacks` and stores per-pack option values in `shaderpacks/<name>.txt` (`getShaderpacksDirectory().resolve(name + ".txt")`). It logs an error if the configured pack "does not exist in your shaderpacks folder". — [Iris.java](https://github.com/IrisShaders/Iris/blob/1.21.1/common/src/main/java/net/irisshaders/iris/Iris.java)
- **Default Options** (BlayTheNinth): "Ship default options or keybinds without having to overwrite an existing options.txt". Run `/defaultoptions saveAll` to save to `config/defaultoptions`, and "Do not include the options.txt and servers.dat from the root directory". Fresh installs get the defaults and later updates don't override user changes. It requires Balm. The NeoForge 1.21.1 build is 21.1.8+neoforge-1.21.1 (2026-07-24). — [Modrinth Default Options](https://modrinth.com/mod/default-options), Modrinth API
- **YOSBR** copies `config/yosbr/<path>` into place if the target doesn't exist (e.g., `options.txt`, any config). It "Requires Fabric Loader", and the Modrinth API returns 0 NeoForge 1.21.1 versions. — [Modrinth YOSBR](https://modrinth.com/mod/yosbr)
- Iris, Sodium, Colorwheel, Fusion, EMF/ETF are flagged client-required / server-unsupported (Colorwheel, Fusion) or client-side only (iris-flw-compat). — [Colorwheel](https://modrinth.com/mod/colorwheel), [Fusion](https://modrinth.com/mod/fusion-connected-textures), [iris-flw-compat](https://modrinth.com/mod/iris-flw-compat)
- Shader-pack licences (Complementary, Sildur's) require platform dependency references, not bundled zips. — see licensing section above.

### Inferences

- Example `config/iris.properties` to ship (the shaderPack value must exactly match the zip file name in `shaderpacks/`):
  ```
  enableShaders=false
  shaderPack=ComplementaryReimagined_r5.x.zip
  disableUpdateMessage=true
  maxShadowRenderDistance=8
  colorSpace=SRGB
  ```
  Shipping `enableShaders=false` with a preselected pack is a sensible default for packs aimed at mixed hardware: users press the shader toggle key (default K) or open Video Settings > Shader Packs to opt in. Preconfigured pack options can be shipped as `shaderpacks/<packfile>.zip.txt` (e.g., profile set to LOW). Since Iris writes these files, ship them through Default Options or as one-time overrides.
- `options.txt` resource pack lines use the form `resourcePacks:["vanilla","mod_resources","file/FreshAnimations_v1.11.2.zip"]`. The list is bottom-to-top, so later entries take priority. `incompatibleResourcePacks:[...]` holds packs the user accepted despite a format mismatch. This is from my general knowledge of the vanilla options format, not a fetched source. In NeoForge the mod resources entry is `mod_resources`. Put Fresh Animations above vanilla, and put PBR/LabPBR packs and Create-themed packs above general texture packs.
- With Modrinth packs (`.mrpack`), list shader and resource packs as files in `modrinth.index.json` with `env.server: "unsupported"` so they install to `shaderpacks/` and `resourcepacks/` only on clients. CurseForge exports handle client-only via project type. Never ship Iris/Sodium/Colorwheel/EMF/ETF/Fusion in the server pack.
- `server.properties` `resource-pack=` / `require-resource-pack=` (server resource packs) is a separate mechanism for forcing a pack per server. It is not needed for modpack-bundled visuals and does not apply to shaders.

### Gaps

- No primary source was fetched for the `options.txt` `resourcePacks` syntax or the server-resource-pack properties. Verify against the Minecraft Wiki "Options.txt" and "server.properties" pages.
- I did not confirm whether Iris NeoForge also supports a NeoForge-style default-config mechanism, or how Default Options handles `config/iris.properties` (it handles options.txt/keybinds/servers; other configs were not verified).

## Performance notes: shaders + Create contraptions, low-end Iris settings

### Takeaway

The single biggest win for Create + shaders is a Flywheel/Iris bridge. Colorwheel took a 1089-waterwheel scene on Steam Deck from 2 fps to 50 fps under BSL Low. Beyond that, low-end users should cut shadow distance, disable shadows/DoF in the pack, and use the pack's lowest profile.

### Cited Findings

- Steam Deck, BSL Low, 1089 waterwheels: Flywheel off 2 fps, Create Better FPS 5 fps, Colorwheel 50 fps. The indirect backend gives "+30% FPS in large Create factories". — [Modrinth Colorwheel](https://modrinth.com/mod/colorwheel)
- iris-flw-compat "can significantly improve FPS for mods that depend on Flywheel, especially on a strong GPU with many entities." — [Modrinth iris-flw-compat](https://modrinth.com/mod/iris-flw-compat)
- Iris `maxShadowRenderDistance` defaults to 32 chunks and can be lowered in `iris.properties`. — [IrisConfig.java](https://github.com/IrisShaders/Iris/blob/1.21.1/common/src/main/java/net/irisshaders/iris/config/IrisConfig.java)
- MakeUp: shadows and depth of field are the resource-intensive effects to disable for performance. — [Modrinth MakeUp](https://modrinth.com/shader/makeup-ultra-fast-shaders)
- Packs often disable entity/block-entity shadows by default. Enabling them is needed for contraption shadows/lighting but costs performance. — [Modrinth Colorwheel](https://modrinth.com/mod/colorwheel)
- DH requires shaders with DH support and adds LOD rendering. — [Modrinth Distant Horizons](https://modrinth.com/mod/distanthorizons)

### Inferences

- Low-end preset suggestion: pack profile Potato/Low, shadows off (or `maxShadowRenderDistance` 4–8), entity/block-entity shadows off, volumetric light/clouds off, render distance 6–8, no DH. Users can raise these later.
- Mid/high: keep entity shadows on so Create contraptions look right, shadow distance 12–16, and optionally DH with a DH-aware pack (Sildur's, Solas, Super Duper Vanilla, Complementary).

### Gaps

- No independent benchmarks of Colorwheel vs iris-flw-compat beyond the author's own numbers were found.
- No source-backed Iris-specific low-end guide for Intel UHD 620 was found.
