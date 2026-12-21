# Milestone 0: spikes

All three spikes run in **one session in the Prism instance**. `tools/install_into_prism.sh` has already put the dev jar in. Use a **new creative test world**, so your survival world stays untouched.

## S1: EMI refresh without relog (the mod's own EMI plugin)

1. Open EMI, search `stick`, and note that the stick recipe shows.
2. Run `/codexspike emi hide minecraft:stick`. Chat should say "EMI reloading".
3. Search `stick` again. **Pass:** the crafting recipe is gone, without relogging.
4. Run `/codexspike emi show minecraft:stick`. **Pass:** the recipe is back.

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
| S1 EMI refresh | | |
| S2 AStages: EMI hides locked recipe/item | | |
| S2 AStages: crafting blocked | | |
| S2 AStages: machine placement blocked | | |
| S2 AStages: live update on stage add/remove | | |
| S3 FTB custom task completes | | |

Already confirmed (2026-12-21):
- The dedicated server boots with the mod plus FTB Quests: "FTB Quests integration enabled", no client-class errors from this mod.
- AStages documentation: recipe locks cover **vanilla recipe types only**. Mod machine recipes need machine/item locks or another mod.

**Decision D1:** to be filled in after S2.
