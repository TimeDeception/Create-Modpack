# Chapter One: open questions (Milestone 6 content)

The systems are built: mastery, quest tags, Codex books and guides, locks. These answers decide the **content**: the quest book, the Codex entries and the submodules. Each has a recommended default. Answering "default" is fine.

## A. Quest book structure

| # | Question | Recommended default |
|---|---|---|
| A1 | How are FTB chapters laid out? | **One FTB chapter per submodule** (18) plus "Getting Started" and "Create Core". Submodules unlock off the Core chapter. |
| A2 | What does the first quest do, and does the starter kit stay a first-join gift? | Keep the first-join kit. First quests: read the Field Notes, put maps in the Atlas, then the first Create item (Andesite Alloy). |
| A3 | Linear or open? | **Hub.** Core quests to Kinetics, then every submodule opens; each submodule needs only its own prerequisites. |
| A4 | Hint style? | Short and practical, in a light solarpunk voice, naming the machine to build but not the full recipe; EMI shows that. |
| A5 | Who writes the quest files? | **Generated:** you describe quests in a simple list file and I generate the FTB Quests `.snbt` files, so they're reviewable in git. You fine-tune in the in-game editor. |

## B. Mastery and rewards

| # | Question | Recommended default |
|---|---|---|
| B1 | Keep the mastery weights (knowledge 0.5 / quests 0.3 / crafting 0.2)? | Yes |
| B2 | Does 100% mean "everything released so far", re-scaling each chapter, or "everything ever"? | **Released so far.** Chapter One mastery tops out at Master for Chapter One content, and each chapter update adds new content, so 100% becomes reachable again. |
| B3 | Rewards at each rank (Apprentice, Journeyman, Expert, Master)? | Coins (Numismatics), the next Codex book, skill points (once Milestone 7 lands) and one themed item per rank |
| B4 | Rough coin amounts? | Apprentice 1 cog, Journeyman 1 crown, Expert 2 crowns, Master 1 sun (Numismatics coins) |
| B5 | Quests are shared by FTB team, but knowledge is per player. OK for the quest part of mastery to be team-wide? | Yes, so co-op still feels shared |

## C. Codex content and tiers

| # | Question | Recommended default |
|---|---|---|
| C1 | What's Common (open to all) and what's Uncommon (needs a Codex) in Create? | Common = the andesite age (shafts, cogs, belts, basic machines). Uncommon = the brass age (brass, mechanical crafters, deployers, trains) |
| C2 | Same rule for submodules? | Each submodule's **first machine** is Uncommon (needs its Codex); its basic materials are Common |
| C3 | Where do Codex books come from in Chapter One? | Guides where they exist. Otherwise **quest rewards** for the first book of each submodule, plus structure loot for spare copies (Milestone 9). |
| C4 | Does each submodule's Codex need a Create Core entry first? | Yes: submodule intros require Create "Kinetics Basics" |

## D. Submodules (`CHAPTERS.md`)

| # | Question | Recommended default |
|---|---|---|
| D1 | Do the 18 submodules and their machine use cases stand? | Yes, as listed |
| D2 | Which submodules must you finish to "complete" Chapter One? | Create Core, plus any 8 submodules of the player's choice (mix and match) |
| D3 | Integrated Dynamics early storage: what opens in Chapter One? | Logic cables, item interface, storage terminal and variable store. Everything else waits for Chapter Two |
| D4 | Transportation exploration quests: what targets? | Visit 10 biomes, find a village, a shipwreck and a trail ruin, and travel 2,000 blocks from spawn. Rewards: coins and Aeronautics parts |
| D5 | Order of submodules in the quest book? | Storage and energy first (Integrated Dynamics, Crafts & Additions, New Age), then economy, then gear, then food, then transport |

## E. Other items for Milestone 6

| # | Question | Recommended default |
|---|---|---|
| E1 | Show mastery ranks somewhere besides `/codex mastery`? | A quest-book "Mastery" chapter whose tasks are the mastery thresholds (doubles as a progress screen) |
| E2 | Announce rank-ups? | A chat message and toast for the player; no server-wide broadcast |
