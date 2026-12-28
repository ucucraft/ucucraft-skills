# Blacksmith

A level-one blacksmith can craft a reusable hammer with five iron ingots and two sticks. The top row is three ingots, the middle row is ingot–stick–ingot, and the bottom row has one stick in the center.

Hold a melee weapon, spear, tool or piece of armor in the main hand and the hammer in the offhand. Sneak and right-click an anvil to start hammering (below); it ends with a positive modifier, never the one the item already had. Each item allows five rolls by default, including its first. A strike on an old debuffed item removes the debuff. Anyone can equip the finished gear. Bows and crossbows use the Hunter's fletching table.

[UcucraftItems](../../ucucraft-items/src/main/resources/config.yml) supplies the hammer and checks the live BlacksmithAccess service for crafting. The vanilla crafter cannot automate the recipe. [SmithingManager](../src/main/java/com/ucucraft/skills/smithing/SmithingManager.java) supplies eligibility and performs the forge operation. Ordinary gear crafting never starts a minigame.

## The hammering

Forging is the `forge` [minigame](minigames.md#forge). Four strikes score 0 to 100, and the score sets the stars:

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
