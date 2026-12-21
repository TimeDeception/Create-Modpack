# Mod guides as starter Codices

Reading a mod's own guide teaches that mod's first knowledge entries (blueprint, section 1a). Mods without a guide get a **Codex** book instead.

Scanned 2026-12-21 across the 210 jars in the pack:

| Mod | Guide item | How it's matched |
|---|---|---|
| Apotheosis | Apotheosis Chronicle | `patchouli:guide_book` whose `patchouli:book` is `apotheosis:apoth_chronicle` |
| Bonded | Bonded Field Guide | `bonded:bonded_field_guide` |
| Create: Numismatics | Banking Guide | `numismatics:banking_guide` |
| Create Enchantment Industry | Blaze's Enchanting Handbook | `create_enchantment_industry:blazes_enchanting_handbook` |
| Integrated Dynamics (and the Integrated family) | On the Dynamics of Integration | `integrateddynamics:on_the_dynamics_of_integration` |

**Not guides:** the FTB Quests book is the quest book itself, `create_sa:incomplete_book` is a crafting step, `create_marketplace:registration_book` is a shop register, and Apothic Enchanting's tomes are enchanting items.

**No guide item (they get a Codex book):** Create and most Create add-ons (Create's in-game help is Ponder, which has no item), Oritech, Sophisticated Storage and Backpacks, CC: Tweaked, Immersive Aircraft, and the rest.

A knowledge entry names its guide in `taught_by`:

```json
"taught_by": [ { "item": "patchouli:guide_book", "patchouli_book": "apotheosis:apoth_chronicle" } ]
```
