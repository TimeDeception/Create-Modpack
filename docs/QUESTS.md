# Quests: hooking FTB Quests into the Codex

Build quests in the normal FTB Quests editor (quest book, then the pencil icon or `/ftbquests editing_mode`). The Codex hooks in through **tags**: right-click a quest, task or reward, choose **Edit**, then **Tags**.

| Tag | Put it on | Effect |
|---|---|---|
| `codex/mod/<mod>` | a **quest** | Completing it counts toward that mod's **mastery** (the quest share) |
| `codex/mastery/<mod>/<percent>` | a **Custom task** | Completes at that mastery %. The progress bar shows the current %. Example: `codex/mastery/create/25` |
| `codex/knows/<namespace>/<path>` | a **Custom task** | Completes once the player has learned that knowledge entry |
| `codex/teach/<namespace>/<path>` | a **Custom reward** | Teaches the entry directly |
| `codex/book/<namespace>/<path>` | a **Custom reward** | Gives a Codex book containing the entry, which the player can lend to others |
| `codex/challenge/<mod>` | a **quest** | A challenge or puzzle for that mod. Challenges are the last 20% of mastery (80% → 100%, Grandmaster) |
| `codex/class_hint/<ns>/<class>` | a **Custom task** | Completes once that class has been hinted (both its skills at level 10) |
| `codex/skill_level/<skill>/<n>` | a **Custom task** | Completes at that skill level (progress bar = level) |
| `codex/class_tier/<tier>/<ns>/<class>` | a **Custom task** | Completes when the player's class reaches that tier |
| `codex/class_unlock/<ns>/<class>` | a **Custom reward** | Unlocks the class (chosen on the skills screen, K → Classes) |
| `codex/random_book/<tier>` | a **Custom reward** | A Codex for a random entry of that tier the player hasn't learned (entries the player can read right away first). Falls back to a skill point if none are left |
| `codex/skill_points/<n>` | a **Custom reward** | Adds unspent skill points, which are spent in the skill tree (Milestone 7) |
| `codex/starter_kit` | a **Custom reward** | The starter kits (Field Notes, Atlas, maps), once per player |

**Bonus chapter "What's that Recipe??"** (`quests/90_whats_that_recipe.toml`): repeatable quests consume materials and roll an FTB reward table (`type = "random"`). The tables mix skill points, artifacts (abilities from gear), random Codices, coins and items. Classes join the tables in Milestone 7.

Examples for the starter entry `codexforknowledge:scribing/basics`: `codex/knows/codexforknowledge/scribing/basics` and `codex/book/codexforknowledge/scribing/basics`.

After adding or changing a Custom task's tag, run `/reload` or rejoin. Tasks are claimed when the quest file loads.

## Mastery (0–100% per mod)

`/codex mastery` shows your top mods; ops can run `/codex mastery <player> <mod>`. A mod's mastery mixes the sources it has:

| Source | Weight | Measures |
|---|---|---|
| Knowledge | 0.5 | Codex points learned out of that mod's total (`mastery` field of each entry) |
| Quests | 0.3 | Quests tagged `codex/mod/<mod>` completed by the player's FTB team |
| Crafting | 0.2 | How many different craftable items of the mod the player has crafted |

A source that doesn't apply to a mod is left out and the rest are rescaled, so every mod can reach 100%.

| Rank | Mastery |
|---|---|
| Novice | 0% |
| Apprentice | 25% |
| Journeyman | 50% |
| Expert | 75% |
| Master | 100% |
