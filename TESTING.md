# Testing and known bugs

This file feeds the repo's GitHub issues. Each `###` entry under **Known bugs** becomes a Bug issue, and each one under **To test** a Testing issue. After adding entries, run `python3 scripts/sync_issues.py <path to this checkout>` from [ucucraft/.github](https://github.com/ucucraft/.github). It opens the missing issues and writes their numbers after the headings. When an issue is closed, remove its entry.

## Known bugs

No known bugs.

## To test

### Forged spears

**Kind:** Needs testing · **Environment:** a real client, a blacksmith, a horse

- [ ] Forging a spear at an anvil gives one of its seven modifiers, with the effect in the lore
- [ ] Long-shaft hits from further away and Jousting hits harder on foot, on a horse and gliding

### Classes: scrolls, levels and XP · #2

**Kind:** Needs testing · **Environment:** scratch Paper 26.4 server, real client

- [ ] Right-clicking a bed, chest, door or crafting table with a scroll in either hand uses the block and keeps the scroll, sneaking too
- [ ] Scrolls and paper templates from mobs, war bands, pirate chests, fishing and loot chests show their sprite, also ones already in an inventory or chest (needs the UcucraftItems pack)
- [ ] A class scroll assigns the class; `/skills class` shows class, level and XP; `/skills class remove` forgets it
- [ ] `/skills set`, `/skills addxp` and `/skills reload` as admin
- [ ] The action bar shares space with the Weather season line

### Warrior, Hunter and Thief · #3

**Kind:** Needs testing · **Environment:** real client; Countries for the Thief

- [ ] Warrior stances at level 3 (`/skills stance assault|guard`) and their damage, checked with `/skills damage on`
- [ ] Hunter aim in the action bar
- [ ] Thief stealth and the delay of the Countries intruder alert

### Lockpicks for everyone, with a loot menu · #10

**Kind:** Needs testing · **Environment:** Countries with an open country, UcucraftItems, real clients

Checked with bots on a scratch server on 2026-12-25: someone without a class and Thieves of level 1 and 5, failing, the cooldown, the loot menu, once per raid, a double chest, an empty chest, walking away, logging out, shielded land, Ghost, no answer in time and a battle.

- [ ] The sequence is readable at 0.6 s for people and really is a last resort at 6–7 numbers
- [ ] Is the haul of a level 5 Thief (4 of 7 stacks per chest) too much for the defenders
- [ ] The menu and messages read well in English and Ukrainian
- [ ] Typing the answer while in a ticket's chat or a country chat goes to the lock, not to the chat

### Blacksmith and modifiers · #4

**Kind:** Needs testing · **Environment:** with UcucraftItems

- [ ] The forge at the anvil with the hammer, following [docs/blacksmith.md](docs/blacksmith.md)
- [ ] Netherite Temper (level 5, after Tempered Skin): each piece of diamond armour adds 1 toughness and 0.1 knockback resistance to the blacksmith, and taking a piece off, resetting the tree or changing class takes it away
- [ ] The same diamond armour gives nobody else the bonus
- [ ] Modifier tiers roll as described in [docs/modifiers.md](docs/modifiers.md), names and lore show the modifier

### Runesmith and the enchanting gate · #5

**Kind:** Needs testing

- [ ] Ordinary enchanting gives at most level I through every path (table, anvil, villagers, loot, fishing)
- [ ] Trim table levels go past the gate up to the trim caps, as in [docs/runesmith.md](docs/runesmith.md)
- [ ] `enchanting.enabled` and `runes.enabled` work independently
- [ ] Shimmer (with UcucraftItems) gives back templates as in [docs/runesmith.md](docs/runesmith.md#shimmer-reclaims-templates): one roll per template the table used up and per old carve and upgrade; none from a rune-cursed item; the thrower sees how many came back
- [ ] A reclaimed template is refused by duplication; lapis Unbreaking I plus one table level gives one roll, not two

### Stacked trims at the trim table · #11

**Kind:** Needs testing

- [ ] Templates stack: Sharpness III takes 3 templates from a level 1 Runesmith, 2 from level 3, 1 from level 5, and the menu preview shows the trim points before and after
- [ ] Caps hold: Sharpness, Power and the Protections stop at III, Efficiency at IV, Fortune and Looting at II; the preview says when the item is at its maximum
- [ ] The trim table is the smithing screen titled Ench Table: clicking gear and a template in the inventory fills the slots, the armour stand shows the armour, vanilla smithing does nothing there, and a real smithing table works as before
- [ ] Copying is a craft: with copper a template gives 5 copies and with a diamond 1; the original stays in the grid, a copy, a stack or a player without the skill gets no result and the action bar says why; shift-click works and nothing is lost with a full inventory
- [ ] Conflicts follow vanilla: Fire Protection on a Protection chestplate, or Smite on a Sharpness sword, is refused with the conflicting enchantment named
- [ ] Weapons and tools need Gear Trims; Mending, Silk Touch and Infinity need a level 4 Runesmith
- [ ] Each level added costs 2 XP levels, half with Practised Hand; Thrifty Hands keeps the template about a quarter of the time
- [ ] Smithing tables only apply cosmetic trims, also for Runesmiths
- [ ] Old gear: a carved Sharpness V or Protection IV is lowered to III on login; an item trimmed before 0.11 keeps its level and can take more templates

### Minigames · #6

**Kind:** Needs testing

- [ ] typing, clicking, rhythm and sequence through `/skills minigame <id>`
- [ ] The sequence game's title and the other prompts in the action bar

### Class menu and scroll sprites · #9

**Kind:** Needs testing

- [ ] `/skills class` opens the class menu with Countries installed; riding, swimming or without Countries it answers in chat
- [ ] Each class row and page shows its own scroll sprite (needs the UcucraftItems pack)
- [ ] A Warrior from level 3 switches stance in the menu; the other button waits out the 10-second cooldown
- [ ] Forget class asks first, then clears the class
- [ ] Scrolls from `/skills scroll`, mob drops and fishing treasure show the scroll sprite with the shimmer

### Class levels from class work and the era cap · #7

**Kind:** Needs testing

- [ ] Each class gains XP from its own work (see docs/levels.md) and the gain shows on the action bar
- [ ] Spawner and spawn-egg mobs give no XP
- [ ] A citizen of a Stone Age country stops at level 1 with a full bar and is told the era for level 2
- [ ] When the country reaches Copper Age, the level comes on the next XP gain or rejoin
- [ ] The class menu shows "Level N of 5", the points to spend and the era the next level needs
- [ ] The Charter Hall has a Classes tile that opens the class menu; it disappears when Skills is disabled

### Skill trees · #8

**Kind:** Needs testing

- [ ] A new class starts with its root skill and no points; each level up gives one point and says so
- [ ] The tree page lights the path taken; clicking a skill shows why it is locked or a Learn button
- [ ] Learning Bulwark rules out Warlord (and Ghost / Deep Pockets for the Thief)
- [ ] Each ability works only once learned: stances, Mark Prey, Smoke Screen, Ghost, Gear Runes and the rest
- [ ] Attribute skills (Thick Skin, Fleet Foot, Miner's Grip...) apply at once, survive a rejoin and go away on reset
- [ ] Reset gives every point back and then waits a day; Forget class clears the tree
- [ ] `/skills tree`, `/skills learn <skill>` and `/skills tree reset` work in chat
