# Codex for Knowledge

A NeoForge 1.21.1 mod and the Create-based modpack it powers. Recipes and mod guides are unlocked by finding Codex books. The quest book tracks mastery of each mod, and players grow skills to keep up with Apotheosis world tiers.

- **Release notes (1.0.0):** [docs/RELEASE-1.0.0.md](docs/RELEASE-1.0.0.md)
- **Set up and daily commands:** [docs/SETUP.md](docs/SETUP.md)
- **Authoring references:** [docs/QUESTS.md](docs/QUESTS.md) (quest tags), [docs/CHAPTERS.md](docs/CHAPTERS.md), [docs/GUIDES.md](docs/GUIDES.md)
- **Design plan, checklists and research:** kept in the author's private notes (moved out of the repo 2026-12-26)

```sh
nix develop            # JDK 21, jdtls, packwiz
cd mod && ./gradlew build runClient
```
