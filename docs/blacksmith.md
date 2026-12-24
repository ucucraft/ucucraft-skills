# Blacksmith

A level-one blacksmith can craft a reusable hammer with five iron ingots and two sticks. The top row is three ingots, the middle row is ingot–stick–ingot, and the bottom row has one stick in the center.

Hold a melee weapon, tool or piece of armor in the main hand and the hammer in the offhand. Sneak and right-click an anvil to apply a positive modifier immediately. Forge rolls use `smithing.levels` and fall back to tier one. Each item allows five rolls by default, including its first. A strike on an old debuffed item removes the debuff. Anyone can equip the finished gear. Bows and crossbows use the Hunter's fletching table.

[UcucraftItems](../../ucucraft-items/src/main/resources/config.yml) supplies the hammer and checks the live BlacksmithAccess service for crafting. The vanilla crafter cannot automate the recipe. [SmithingManager](../src/main/java/com/ucucraft/skills/smithing/SmithingManager.java) supplies eligibility and performs the forge operation. Ordinary gear crafting never starts a minigame.

## Netherite Temper

Netherite armour can't be made or worn on the server: Countries refuses it in every era (`settings.gate.never` in its `eras.yml`). A blacksmith gets the same protection from diamond armour instead. The skill sits at level 5 of the tree, after Tempered Skin. Each piece of diamond armour the blacksmith wears then has +1 armour toughness and +0.1 knockback resistance and wears out as slowly as netherite. The bonus belongs to the wearer, so the same armour is plain diamond on anyone else, and it does not make items fireproof.

The numbers per piece are `trees.blacksmith.netherite-temper.bonus` in `config.yml`. [DiamondTemper](../src/main/java/com/ucucraft/skills/smithing/DiamondTemper.java) applies them.
