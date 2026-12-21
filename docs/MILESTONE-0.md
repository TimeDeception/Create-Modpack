# Milestone 0: spikes (complete, 2026-12-21)

All three spikes run in **one session in the Prism instance**. `tools/install_into_prism.sh` has already put the dev jar in. Use a **new creative test world**, so your survival world stays untouched.

## S1: live recipe lock in EMI (the mod's own EMI plugin)

Round 1 result: **fail**. Removing recipes needs a full EMI reload. The internal `reloadRecipes()` only waits for the server's next sync, and a real reload (`reload()`) takes about 40 s with this pack. Round 2 switched to a public-API **recipe decorator** that masks locked recipes, checked every frame. It showed nothing because EMI only runs decorators when `show-recipe-decorators: true` is set in `config/emi.css`, which is off by default. The pack now ships it on (round 3).

1. Open EMI and look up the stick's recipes (press R on a stick).
2. Run `/codexspike emi hide minecraft:stick`, then reopen the stick's recipes, or leave the screen open.
   **Pass:** the vanilla stick recipe is covered by a "Locked / Learn it from a Codex" panel, with no reload or relog. Clicking it does nothing.
3. Run `/codexspike emi show minecraft:stick`. **Pass:** the panel disappears.
4. Check that item tooltips under the panel don't reveal ingredients. If they do, note it.

## S2: AStages as the lock (decision D1)

The script is `minecraft/kubejs/server_scripts/codex_spike_astages.js` in the instance. Check `logs/kubejs/server.log` for `[codex spike S2]`, which shows whether both restrictions loaded.

1. Search EMI for `crafting table` and `mechanical press`. Are their recipes and items hidden?
2. Try to craft a crafting table, then run `/give @s create:mechanical_press` and try to place it.
3. Run `/astages add @s codex_crafting_table` and `/astages add @s codex_create_press`. Does EMI update **without relog**? Can you now craft the table and place the press?
4. Run `/astages remove @s codex_create_press`. Is it locked again?

## S3: FTB Quests custom task

1. Open the quest book, and enable edit mode (the pencil, or `/ftbquests editing_mode`).
2. Create a quest, and add a task of type **Custom**.
3. Right-click the task, choose **Edit**, then **Tags**, and add `codex_spike_diamond`. Save, then run `/reload`, or rejoin the world.
4. Leave edit mode and `/give @s diamond`. **Pass:** the task completes within about a second.
   The log line `[spike S3] claimed custom task` confirms the hook.

## Results

| Spike | Result | Notes |
|---|---|---|
| S1 round 1: remove + reload | Fail | Plugin found; internal reload waits for server sync; full reload is about 40 s |
| S1 round 2: decorator mask | Fail (config) | Decorator registered but never called: EMI applies decorators only with `show-recipe-decorators: true` (`config/emi.css`), off by default |
| S1 round 3: decorators enabled | **Pass** | Recipe view masked live 17 s after the command, no reload. EMI id = vanilla recipe id (`minecraft:stick`, `minecraft:stick_from_bamboo_item`). The item grid/search isn't masked, as designed (decorators only apply to recipe views) |
| S2 AStages: EMI hides locked recipe/item | Partial | Recipe lock: crafting table recipe stays **visible** in EMI. Item lock: the press is **removed** from EMI entirely, recipes included. Both restrictions loaded (kubejs server.log 14:45:03) |
| S2 AStages: crafting blocked | **Pass** | Crafting table result stays empty while the stage is missing |
| S2 AStages: machine placement blocked | **Pass** | Mechanical Press can't be placed |
| S2 AStages: live update on stage add/remove | **Pass** | `/astages add` unlocks and `/astages remove` relocks, live, no relog |
| S3 FTB custom task completes | **Pass** | Task claimed on quest load (`[spike S3] claimed custom task`) and completed on picking up a diamond |

Already confirmed (2026-12-21):
- The dedicated server boots with the mod plus FTB Quests: "FTB Quests integration enabled", no client-class errors from this mod.
- AStages documentation: recipe locks cover **vanilla recipe types only**. Mod machine recipes need machine/item locks or another mod.

**Decision D1 (2026-12-21): use AStages for server-side enforcement.** The Codex mod owns knowledge, books, tiers, mastery and the EMI overlay. Learning an entry grants AStages stages. AStages blocks vanilla-type crafting and the placement and use of mod machines. Item locks use `showInRecipeViewer()`, so locked items stay visible behind the Codex overlay instead of vanishing from EMI.

## Notes

- `/reload` with this pack takes about 33 s server-side (11,907 recipes), then about 34 s for EMI's background re-index. It's an admin/dev command; learning a Codex never triggers it.
- After adding a new Custom task tag in FTB Quests, run `/reload` or rejoin. Tasks are claimed when the quest file loads.
- The AStages spike script was removed from the instance (it locked crafting tables in every world). A copy is in `.local/backups/spikes/`.
