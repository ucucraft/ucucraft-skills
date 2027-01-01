# Blacksmith

A level-one blacksmith can craft a reusable hammer with five iron ingots and two sticks. The top row is three ingots, the middle row is ingot–stick–ingot, and the bottom row has one stick in the center.

Hold a melee weapon, spear, tool or piece of armor in the main hand and the hammer in the offhand. Sneak and right-click an anvil to open the forge window, pick a modifier and hammer (below). Each item allows five forges by default, including its first. A strike on an old debuffed item removes the debuff. Anyone can equip the finished gear. Bows and crossbows use the Hunter's fletching table.

[UcucraftItems](../../ucucraft-items/src/main/resources/config.yml) supplies the hammer and checks the live BlacksmithAccess service for crafting. The vanilla crafter cannot automate the recipe. [SmithingManager](../src/main/java/com/ucucraft/skills/smithing/SmithingManager.java) supplies eligibility and performs the forge operation. Ordinary gear crafting never starts a minigame.

## The forge window

[ForgeScreen](../src/main/java/com/ucucraft/skills/menu/ForgeScreen.java) lists every modifier the gear can get, with the numbers of each star and the score or smith level it takes. The smith always gets the modifier they pick; the hammering only decides its stars. Picking the one the item already has is allowed and never lowers its stars.

- `smithing.choice.levels` is the smith level from which each rarity can be picked: common 1, uncommon 2, rare 3.
- "Trust to luck" rolls by `smithing.rarity-weights` instead, at any level, and never brings the modifier the item has.
- Countries draws the window. Without it, or with `smithing.choice.enabled: false`, every forge is luck.

What a modifier is for and its numbers are worded in `forge.for` and `forge.stat` of the language files. A modifier a server added itself shows its best star's name.

## Repair

The first line of the forge window mends worn gear. It takes the material an anvil would (the item's `repairable` component), from the smith's inventory, and the same four strikes. It spends no forge and no experience levels, and leaves modifier, crafting bonus and enchantments alone, so it also works on gear whose forges are used up. Custom items that merely look like an ingot don't count as material. Gear no material mends, such as tridents, has no such line.

- `smithing.repair.full-cost` (2) is the material for gear about to break; less wear takes less, at least one.
- `smithing.repair.least` (0.4) is the share of the wear mended at score 0. It grows evenly to all of it at 100.
- `smithing.repair.xp-from` (25) is the percent of wear from which mending gives `xp.blacksmith.repair` (8) class XP.

The material is spent when the hammering starts. Walking off scores the strikes made so far; changing the item in hand mends nothing. Repair needs the window, so it is missing without Countries or with `smithing.choice.enabled: false`. The code is [GearRepair](../src/main/java/com/ucucraft/skills/smithing/GearRepair.java).

## Gear a blacksmith crafts

Weapons, spears, tools and armor a blacksmith crafts are better by `smithing.craft-bonus` percent for their level (2.5, 5, 7.5, 10, 15): attack damage, digging speed, armor and toughness, and durability. The lore names the smith. The bonus stays through forging and works for anyone. A tool upgraded on the smithing table takes the new material's numbers with the bonus and the modifier on top.

## The hammering

Forging is the `forge` [minigame](minigames.md#forge). The bar is drawn in the middle of the screen, where chat doesn't cover it. Four strikes score 0 to 100, and the score sets the stars:

| Score | Stars |
|---|---|
| below 40 | 1 |
| 40 | 2 |
| 70 | 3 |
| 90 | 4 |

`smithing.levels.<level>.max-tier` caps them at 2 for levels 1 and 2, 3 for level 3 and 4 from level 4. From 90 on the item is a masterpiece and gets one star beyond that cap. Steady Hand and Grandmaster each give a 10% chance of one more star within the cap. The forge is spent when the hammering starts: walking more than 3 blocks away scores the strikes made so far, and changing the item in hand ends it with nothing. `smithing.game.enabled: false` brings back the plain roll on `base-chance` and `tier-weights`.

## Netherite Temper

Netherite armour can't be made or worn on the server: Countries refuses it in every era (`settings.gate.never` in its `eras.yml`). A blacksmith gets the same protection from diamond armour instead. The skill sits at level 5 of the tree, after Tempered Skin. Each piece of diamond armour the blacksmith wears then has +1 armour toughness and +0.1 knockback resistance and wears out as slowly as netherite. The bonus belongs to the wearer, so the same armour is plain diamond on anyone else, and it does not make items fireproof.

The numbers per piece are `trees.blacksmith.netherite-temper.bonus` in `config.yml`. [DiamondTemper](../src/main/java/com/ucucraft/skills/smithing/DiamondTemper.java) applies them.
