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
- [ ] Scrolls from mobs, war bands, pirate chests, fishing and loot chests show their sprite, also ones already in an inventory or chest (needs the UcucraftItems pack)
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

Checked on a local server on 2027-01-01 with a simulated player: craft bonus by level, the window, a locked rare modifier, a picked one at full score, no stars lost on a bad try, a swapped item, wear, ore drops and a netherite upgrade. Repair the same way: full and zero score, used-up forges, too little material, a swapped item, rose gold.

- [ ] The forge at the anvil with the hammer, following [docs/blacksmith.md](docs/blacksmith.md)
- [ ] The strike bar in the middle of the screen: readable, its cells equally wide, and fair to hit with normal ping
- [ ] The first strike after the window closes isn't taken by the click that closed it
- [ ] Repair in the forge window: the price is clear, and it is worth bringing gear to a smith instead of using an anvil or Mending
- [ ] Is picking any modifier, plus 15% from a level 5 smith's crafting, too strong in fights between countries
- [ ] Netherite Temper (level 5, after Tempered Skin): each piece of diamond armour adds 1 toughness and 0.1 knockback resistance to the blacksmith, and taking a piece off, resetting the tree or changing class takes it away
- [ ] The same diamond armour gives nobody else the bonus
- [ ] Modifier tiers roll as described in [docs/modifiers.md](docs/modifiers.md), names and lore show the modifier

### Enchanter and the enchanting gate · #5

**Kind:** Needs testing · **Environment:** real client; two players, one an Enchanter

Checked on a local server on 2026-12-31 with a simulated player: 20 enchants without the class never passed level I, and 40 as an Enchanter reached V.

- [ ] The offers shown in the table match what each player gets
- [ ] Second Look, Unbind, Overflow, Strip Curses and Patient Anvil, with their costs and messages
- [ ] A Mending book goes on gear in an Enchanter's anvil, and others are refused a two-item result
- [ ] Loot, trades and fishing stop at level I; gear made before the change keeps its levels
- [ ] An old paper template becomes an enchanted book in an inventory, a chest and on the ground

### Retired Fisher, Cook and Traveller · #11

**Kind:** Needs testing

- [ ] A player with one of them is told on join, chooses another with `/skills class choose <class>` and keeps the level and XP
- [ ] Their scrolls turn into another class's scroll
- [ ] The class menu shows six classes in both languages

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
- [ ] Regional mobs, pirates, invaders and sea monsters give XP (checked on a local server with a simulated player), and an invasion does not level a class too fast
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
