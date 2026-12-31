# Enchanter (ЗАЧАРОВУВАЧ)

The class id is still `runesmith`, and the skill ids are the old ones, so scrolls, XP and learned trees stay valid.

Enchanting is vanilla. Anyone can use an enchanting table, but only an Enchanter gets the levels it offers: Sharpness V, Protection IV and so on. Everyone else gets level I. Finished gear is never lowered, whoever holds it.

## Who gets what

| Way | Everyone | Enchanter |
|---|---|---|
| Enchanting table | level I (`enchanting.default-max-level`); no Silk Touch or Infinity (`enchanting.overrides`) | every vanilla level |
| Anvil with two items | refused | allowed |
| Anvil rename | allowed | allowed |
| Loot, trades, fishing, mob gear | level I | level I |

Five enchantments never come from any table, as in vanilla: **Mending, Frost Walker, Soul Speed, Swift Sneak and Wind Burst** (`enchanting.found-only`). They drop as enchanted books at any level, and an Enchanter puts them on gear in an anvil. [Where they drop](enchantment-sources.md)

`enchanting.enabled: false` turns all of this off. `enchanting.banned` removes an enchantment for everyone.

## Skill tree

| Skill (id) | Level | What it does |
|---|---|---|
| Open Book (`runes`) | 1 | Every level at the table, and two-item anvil work |
| Second Look (`gear-runes`) | 2 | Sneak and right-click the table with an empty hand: new offers for 1 level and 1 lapis (`enchanting.second-look`) |
| Overflow (`copy-templates`) | 2 | The table adds one more fitting enchantment 25% of the time |
| Unbind (`move-runes`) | 3 | Sneak and right-click the table with enchanted gear in the main hand and a book in the other: one enchantment moves to the book |
| Strip Curses (`strip-curses`) | 3 | Sneak and right-click with an item to remove Binding and Vanishing |
| Resonance (`resonance`) | 4 | Enchanted gear sometimes acts one level higher |
| Patient Anvil (`upgrade-runes`) | 4 | Anvils cost half and never say Too Expensive |
| Runeweaver (`runeweaver`) | 5 | Overflow happens 35% more often |

Names are in `tree.runesmith` of the language files, numbers in `trees.runesmith`, and XP in `xp.runesmith` (`enchant`, `bind`, `unbind`, `strip`).

## Resonance's scope

Bukkit has no hook to raise every enchantment, so a proc raises what it can: Fortune's drops one level, Sharpness, Smite and Bane of Arthropods by their flat bonus, Protection by about 4%, and Mending's repair by `runes.resonance.mend-bonus`. Every proc has a sound and a particle.

## What replaced the trim table

The trim table, trim points, template copying and shimmer's template returns were removed in 2026-12. Armor trims are only for looks again. An old paper template turns into an enchanted book when it is picked up, dropped or seen in a chest: one of the five finds at a random level, any other at I. Gear made at the trim table keeps its levels.

Code: [EnchantmentGate](../src/main/java/com/ucucraft/skills/runes/EnchantmentGate.java) (who gets which level), [EnchanterPerks](../src/main/java/com/ucucraft/skills/runes/EnchanterPerks.java) (the skills).
