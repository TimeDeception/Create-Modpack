# Development environment

Everything lives in one repo. Tools come from the Nix dev shell, so nothing is installed system-wide.

```
codex-for-knowledge/
├── flake.nix            dev shell: JDK 21, jdtls, packwiz, python3, jq, client runtime libs
├── mod/                 the Codex for Knowledge mod (NeoForge 21.1.268, MC 1.21.1, ModDevGradle)
├── pack/                the modpack as a packwiz manifest (published to GitHub Pages)
├── server/              Docker Compose for the dedicated server (itzg/minecraft-server)
├── tools/               sync_from_prism.py, release_mod.sh, install_into_prism.sh
├── docs/                SETUP.md (this file), QUESTS, CHAPTERS, GUIDES, release notes
└── .github/workflows/   mod-build.yml (CI build), pack-pages.yml (publish pack/)
```

## Daily loop

```sh
cd ~/Projects/codex-for-knowledge
nix develop                         # enter the dev shell (JAVA_HOME = JDK 21)

cd mod
./gradlew build                     # jar -> mod/build/libs/
./gradlew runClient                 # dev client: your mod + EMI only, player "Dev"
./gradlew runServer                 # dev server (first run: accept the EULA in mod/run/eula.txt)
./gradlew runData                   # datagen -> src/generated/resources (commit the output)
./gradlew runGameTestServer         # headless tests; exits non-zero on failure (also runs in CI)
```

`runClient` is fast but almost empty. To test inside the real 200-mod pack:

```sh
tools/install_into_prism.sh         # builds, copies the jar into the Prism instance
```

Then launch the instance from Prism as usual.

## Where the pack is authored

The Prism instance (`~/.local/share/PrismLauncher/instances/Create- JustTheBeginning`) stays the place you add, remove and test mods. When it's in a good state, mirror it into the repo:

```sh
python3 tools/sync_from_prism.py    # mods/resourcepacks/shaderpacks metadata + config, defaultconfigs, kubejs
tools/release_mod.sh                # put the current mod jar into pack/mods/
git add pack && git commit -m "pack: ..."
```

`sync_from_prism.py` marks client-only mods `side = 'client'`, so the server skips them. It uses the same rules as `tools/prism/build_packs.py`. Run that script once after adding mods, so the side cache knows the new jars.

## Neovim + jdtls

jdtls is on the dev shell's PATH. Start Neovim from inside `nix develop`, so jdtls sees JDK 21. Open files under `mod/` and use `mod/` as the project root, since that's where `settings.gradle` lives.

Run `./gradlew build` once before opening the editor. ModDevGradle generates the Minecraft sources jar that jdtls indexes.

With nvim-jdtls, a minimal `ftplugin/java.lua`:

```lua
require('jdtls').start_or_attach({
  cmd = { 'jdtls' },
  root_dir = vim.fs.root(0, { 'settings.gradle', 'gradlew' }),
})
```

To browse decompiled Minecraft code, use go-to-definition on a Minecraft class. The source jar is attached through Gradle.

## Publishing the pack (once)

1. Create an empty GitHub repo named `codex-for-knowledge`, then:
   `git remote add origin git@github.com:<user>/codex-for-knowledge.git && git push -u origin main`
2. On GitHub, open the repo's **Settings → Pages → Source** and choose **GitHub Actions**.
3. Each push that changes `pack/` publishes it. The pack URL is
   `https://<user>.github.io/codex-for-knowledge/pack.toml`

## Players: install and auto-update

1. In Prism, choose **Add Instance**, then **Vanilla 1.21.1**. Under **Version → Install Loader**, pick **NeoForge 21.1.268**.
2. Download `packwiz-installer-bootstrap.jar` from
   https://github.com/packwiz/packwiz-installer-bootstrap/releases into the instance's `minecraft/` folder.
3. Open the instance's **Settings → Custom commands**, then set **Pre-launch command** to:
   `"$INST_JAVA" -jar packwiz-installer-bootstrap.jar https://<user>.github.io/codex-for-knowledge/pack.toml`
4. Launch. The first start downloads every mod. Later starts download only what changed.

## Dedicated server (Docker)

```sh
cd server
cp .env.example .env     # set EULA=TRUE (after reading the EULA), PACKWIZ_URL, MEMORY
docker compose up -d
docker compose logs -f   # first start installs NeoForge and ~175 server-side mods
```

The world and configs persist in `server/data/`. To update the server, push the pack, then run `docker compose restart`. packwiz-installer fetches what changed.

**Local server against your working copy**, before publishing:

```sh
(cd pack && packwiz serve)                                   # http://localhost:8080/pack.toml
(cd mod && ./gradlew build)
cd server && docker compose -f docker-compose.yml -f docker-compose.dev.yml up
```

The dev override mounts `mod/build/libs` as extra mods and turns off online mode, so the `runClient` "Dev" player can join at `localhost`.

## Versions in use

| Component | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.268 |
| Java | 21 |
| ModDevGradle / Parchment | from the MDK (see `mod/build.gradle`, `mod/gradle.properties`) |
| EMI / FTB Quests / Apotheosis / Apothic Attributes / KubeJS (compile-only) | 1.1.24 / 2101.1.42 / 8.9.1 / 2.11.0 / 2101.7.2 |

## Versions and branches

| Version | Meaning | Git |
|---|---|---|
| `1.0.0-alpha.N` | Playable alpha: Codex locks enforced, EMI hints, guides, starter kit (Milestones 0–5) | tag `v1.0.0-alpha.N` on `main` |
| `1.0.0-beta.N` | Feature-complete beta: mastery, quests, skills, classes, food, world tiers, loot, economy (Milestones 6–11) | branch `beta`, tags `v1.0.0-beta.N` |
| `1.0.0` | Chapter One release (Milestone 12) | tag `v1.0.0` on `main` |

The mod version lives in `mod/gradle.properties` (`mod_version`) and the pack version in `pack/pack.toml` (`version`). Change both together.

## Playtests through GitHub

Friends install and update from the `playtest` branch of the GitHub repo. It holds only download
links (plus our own mod and the MIT-licensed tfmg jar), so no mods are re-uploaded.

- **Server:** `server/friend-host/` (Docker). Its `PACKWIZ_URL` is
  `https://raw.githubusercontent.com/TimeDeception/Create-Modpack/playtest/pack/pack.toml`.
  It re-syncs on every start. Guide: `server/friend-host/README.md`.
- **Players:** `python3 tools/prism/build_playtest_instance.py` builds a Prism instance zip whose
  pre-launch command runs packwiz-installer against the same URL. Players import it once and
  it updates on every launch. Guide to paste: `docs/PLAYTEST-PLAYERS.md`.
- **Releasing a build to friends:** when `main` is ready (tests pass, `pack/` refreshed), run
  `git push origin main:playtest`, then tell the host to run `docker compose restart`.
  Pushing to `main` alone changes nothing for them. GitHub's raw files can be cached for about
  5 minutes.
