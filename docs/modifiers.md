# Modifiers

Weapon/spear/tool/armor/bow modifiers are data, not code. They live as one YAML file per modifier under
two directories in the plugin data folder:

```
plugins/UcucraftSkills/modifiers/positive/   # blacksmith rewards
plugins/UcucraftSkills/modifiers/negative/   # legacy debuffs a smith can fix
```

A seed set is copied there on first run
([`ModifierRegistry`](../src/main/java/com/ucucraft/skills/smithing/ModifierRegistry.java)). Add,
edit or delete files freely and run `/skills reload`. A shipped file nobody edited is replaced when a new version changes its numbers. Items forged earlier take the current numbers when their owner joins, when the container they are in is opened, when they are picked up and on `/skills reload`; stars, forges and names stay.

## File schema

The file name (minus `.yml`) is the modifier id. Each modifier has up to 4 "legendary levels", each
with a **proxy name** (the prefix shown on the item) and attribute deltas.

```yaml
# modifiers/positive/keen.yml
positive: true                 # optional; defaults to the directory (positive/ vs negative/)
categories: [weapon]           # weapon | spear | tool | armor | bow (one or more)
rarity: uncommon               # common | uncommon | rare; common when missing
tiers:
  1: { name: "<gray>Sharp</gray>",     attributes: { attack_damage: 0.6 } }
  2: { name: "<white>Keen</white>",    attributes: { attack_damage: 1.1 } }
  3: { name: "<aqua>Deadly</aqua>",    attributes: { attack_damage: 1.6, attack_speed: 0.1 } }
  4: { name: "<gold>Legendary</gold>", attributes: { attack_damage: 2.1, attack_speed: 0.15 } }
```

- **name** — MiniMessage. Rendered as the item's name prefix (`Keen Iron Sword`) and in its lore.
- **attributes** — keys are vanilla attribute ids (the part after `minecraft:`), e.g.
  `attack_damage`, `attack_speed`, `armor`, `armor_toughness`, `max_health`, `knockback_resistance`,
  `movement_speed`. Values are added (`ADD_NUMBER`) and applied in the slot implied by the category
  (main hand for weapon/spear/tool/bow, the piece's own slot for armor). The slot is part of the modifier's key, so
  the bonuses of four armor pieces add up: balance armor numbers for a full set. Unknown keys are logged and skipped.
- **spear** — for `categories: [spear]` only. The game reads a spear's reach and charge from the item, so attributes don't
  change them: `reach` adds blocks to jabs and charges, `charge` is the share of extra charge damage (0.1 is 10%), `ready` is
  how many ticks sooner a lowered spear can hit. The item's lore names these. The spear's own numbers are kept in its PDC
  (`spear_base`), so another forge starts from them ([`SpearWork`](../src/main/java/com/ucucraft/skills/smithing/SpearWork.java)).
- **work** — what no attribute covers ([`GearEffects`](../src/main/java/com/ucucraft/skills/smithing/GearEffects.java)): `wear` is the share of
  durability loss skipped, `bounty` the chance that an ore drops one more (not with Silk Touch). The lore names these.
- Negative modifiers use the same schema with negative amounts (place them in `negative/`).

Tiers need not start at 1 or be contiguous, but rolls only ever pick tiers a modifier actually
defines. `ModifierService` writes the modifier id/tier to the item's PDC and manages its attribute
modifiers under the `ucucraftskills` namespace, so re-rolling or fixing never stacks. The item is signed by the last blacksmith or hunter who forged it: `smithing.maker-lore` in the lore, `maker` (UUID and name) in the PDC.

## Rarity

At the anvil rarity sets the smith level that can pick a modifier (`smithing.choice.levels`). Luck picks among the modifiers for the gear by weight: `smithing.rarity-weights` in `config.yml`, by default common 10, uncommon 6, rare 3. Hunters' bows use the same weights. Stars don't depend on rarity.

| Gear | Common | Uncommon | Rare |
|---|---|---|---|
| Weapon | cleaving, crushing | keen, frenzied, enduring | brutal, lunging |
| Spear | phalanx, vanguard | pointed, darting, poised, enduring | long-shaft, jousting |
| Tool | swift-digging, tidal | precise, light-haft, enduring | far-reach, bountiful |
| Armor | feathered, heatproof, seaworthy, silent | reinforced, steadfast, enduring, toiling | warding, swift-stride, warlike |
| Bow | braced, stalking | hawkeye | rapid |

## How a tier gets chosen

[`ModifierRoller`](../src/main/java/com/ucucraft/skills/smithing/ModifierRoller.java) reads
`smithing.levels.<1..4>` (blacksmith) or `hunter.levels.<1..4>` (hunter) from `config.yml`. The class level selects the roll chance and tier weights. See
[blacksmith.md](blacksmith.md).
