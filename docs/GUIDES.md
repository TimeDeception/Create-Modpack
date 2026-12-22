# Mod guides as starter Codices

Reading a mod's own guide teaches that mod's first knowledge entries (blueprint, section 1a). Mods without a guide get a **Codex** book instead.

Scanned 2026-12-21 across the 210 jars in the pack:

| Mod | Guide item | How it's matched |
|---|---|---|
| Apotheosis | Apotheosis Chronicle | `patchouli:guide_book` whose `patchouli:book` is `apotheosis:apoth_chronicle` |
| Bonded | Bonded Field Guide | `patchouli:guide_book` whose `patchouli:book` is `bonded:field_guide` (a Patchouli book, not its own item) |
| Create: Numismatics | Banking Guide | `numismatics:banking_guide` |
| Create Enchantment Industry | Blaze's Enchanting Handbook | `create_enchantment_industry:blazes_enchanting_handbook` |
| Integrated Dynamics (and the Integrated family) | On the Dynamics of Integration | `integrateddynamics:on_the_dynamics_of_integration` |

**Not guides:** the FTB Quests book is the quest book itself, `create_sa:incomplete_book` is a crafting step, `create_marketplace:registration_book` is a shop register, and Apothic Enchanting's tomes are enchanting items.

**No guide item (they get a Codex book):** Create and most Create add-ons (Create's in-game help is Ponder, which has no item), Oritech, Sophisticated Storage and Backpacks, CC: Tweaked, Immersive Aircraft, and the rest.

A knowledge entry names its guide in `taught_by`:

```json
"taught_by": [ { "item": "patchouli:guide_book", "patchouli_book": "apotheosis:apoth_chronicle" } ]
```

## How each guide is obtained (Milestone 9)

A fresh world gives **no free guides**. Each one has to be earned, crafted, or found:

| Guide | How players get it |
|---|---|
| Integrated Dynamics | Reward of the Storage Network submodule's first quest. Its free copy on first spawn is turned off (`obtainOnSpawn = false` in `config/integrateddynamics-common.toml`). |
| Apotheosis Chronicle | Reward of the Gear Forging submodule's first quest (or craft it) |
| Bonded Field Guide | Reward of the Gear That Grows submodule's first quest (or craft it: book + scrap) |
| Banking Guide | Reward of the Mint submodule's first quest (or craft it) |
| Blaze's Enchanting Handbook | Reward of the Enchanting Line submodule's first quest (or craft it) |

Crafting a guide is allowed by the design: knowledge is "found, made, or obtained through a mod".

**Codex loot (Milestone 9):**
- **Chests:** 12% of structure chests (loot tables under `chests/`) get a Codex.
- **Mobs:** 1% of hostile mobs killed by a player drop one.
- **Tier odds:** Uncommon 60 / Rare 25 / Epic 10 / Mythic 5, capped by the player's world tier.
- **Which entry:** knowledge the player doesn't have comes first. Mods of unreleased chapters never drop.
- **Tuning:** `data/codexforknowledge/loot_modifiers/*.json`.
