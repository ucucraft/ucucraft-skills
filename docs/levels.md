# Class levels

A class goes from level 1 to 5 (`progression.max-level`). Players earn XP by doing their class's
work. How far they can level depends on how far their country has come.

## The era cap

With Countries installed, the country's era sets the highest level its citizens can reach
(`progression.era-caps`):

| Era reached | Highest level |
|---|---|
| Stone Age | 1 |
| Copper Age | 2 |
| Iron Age | 3 |
| Age of Gunpowder | 4 |
| Diamond Age | 5 |

An era that isn't listed keeps the cap of the last listed era before it, so Foundry Age still
allows level 2. Players without a country stop at `progression.countryless-cap` (1). Without
Countries there is no cap below the maximum level.

At the cap the XP bar fills and then stops. XP beyond a full bar is lost. The first time the bar
fills, the player is told which era the next level needs. When the country reaches that era, the
level comes the next time the player earns XP or joins. Levels are never taken away, even if the
country later loses an era.

## Where XP comes from

All amounts are in `xp.<class>.<source>`. A class only gets XP from the sources listed under it.

| Class | Source | XP | When |
|---|---|---|---|
| Warrior | `melee-kill` | 4 | A hostile mob killed by hand |
| Hunter | `ranged-kill` | 4 | A hostile mob or wild animal killed by the player's own arrow or bolt |
| Hunter | `reforge` | 25 | A bow reforged at a fletching table |
| Thief | `lockpick` | 15 | A lock picked |
| Thief | `pickpocket` | 20 | A pocket picked |
| Thief | `sneak-kill` | 3 | A hostile mob killed by hand while sneaking |
| Blacksmith | `forge` | 25 | A modifier forged with the hammer |
| Blacksmith | `fix` | 10 | A bad modifier cleared with the hammer |
| Enchanter (`runesmith`) | `enchant`, `bind`, `unbind`, `strip` | 6, 8, 5, 15 | Enchanting at the table (times the button, 1 to 3), putting a book on gear in an anvil, moving an enchantment to a book, stripping a curse |

Mobs from spawners, trial spawners, spawn eggs, commands or breeding never give XP, so mob farms
can't level a class. Mobs from UcucraftMobs count: regional mobs, pirates, invasions, swarms and sea monsters
are told apart from other plugins' spawns by the `ucucraftmobs:origin` tag, and sea monsters, which use
harmless animals' bodies, by `ucucraftmobs:hostile`. Killing players gives nothing. Each gain shows on the action bar.

XP per level is `base-xp * multiplier^(level - 1)`: 200, 320, 512 and 819, or 1851 in all from
level 1 to 5.

`/skills addxp` follows the same cap.

## Skill trees

Levels make a player better at their class: forge odds and the top modifier tier, the Enchanter's skills,
the Warrior's strike bonus and the Thief's alert delay all grow with level. The tree decides
**what kind** of Warrior or Thief they become.

- Each class starts with its root skill. Every level after the first gives one point, so a
  level 5 player has 4 points.
- Every tree has 6 to 8 skills besides the root. A player can never take them all.
- A skill needs its class level (its column, and so the country's era), one skill that leads
  to it, and no skill that rules it out.
- The trees differ in shape. Each has one long line, short side branches, and in some a pair
  of capstones that rule each other out.
- **Reset** gives every point back, once a day (`trees.reset-cooldown-hours`). Forgetting the
  class clears the tree too.

| Class | Lines (column = level needed) |
|---|---|
| Warrior | Battle Stance (2) → Bulwark (3) **or** Warlord (5) · Thick Skin (2) → Unshakable (4) · Second Wind (3) |
| Hunter | Mark Prey (2) → Fleet Foot (3) → Predator's Rush (4) → Hawk Eye (5) · Ready Crossbow (3) · Slowing Arrows (2) → Steady Aim (3) → Stacking Hits (4) |
| Thief | Backstab (2) → Light Feet (4) · Smoke Screen (3) → Ghost (5) · Quiet Picks (2) → Pickpocket (3) → Deep Pockets (4); Ghost **or** Deep Pockets |
| Blacksmith | Steady Hand (2) → Masterwork (4) → Grandmaster (5) · Tempered Skin (3) → Netherite Temper (5) · Anvil Born (2) → Miner's Grip (3) |
| Enchanter | Second Look (2) → Resonance (4) · Overflow (2) → Unbind (3) · Strip Curses (3) → Patient Anvil (4) → Runeweaver (5) |

Hawk Eye needs all 4 points spent down one line. Runeweaver needs 3.

Each skill's numbers are in config.yml under `trees.<class>.<skill>`:

- `attributes`: a vanilla attribute changed while the skill is learned. "*0.1" adds 10%.
- `bonus`: added to a number the class reads, such as `guard-reduction`, `forge-chance` or
  `pickpocket-choices`.

Names and descriptions are under `tree.<class>.<skill>` in the language files. Moving a skill
to another level or row redraws the menu tree. Two skills must not share a cell, and a skill
must sit to the right of the skill it needs.

- `needs`: a true/false setting the skill depends on. While it is off the skill isn't in the tree, and
  points already spent on it are free again.

Quiet Picks needs `thief.lockpick.enabled`, Pickpocket and Deep Pockets need
`thief.pickpocket.enabled`. Lockpicks are on by default and pickpocketing is off, so the Thief's tree starts with Quiet Picks and without the other two. Lockpicks themselves need no skill: see [thief.md](thief.md#lockpicks).

`/skills tree` lists the tree in chat, `/skills learn <skill>` spends a point and
`/skills tree reset` resets it: for players who can't open the menu.

## In the menus

`/skills class`, or the Classes tile in the Countries main menu, shows:

- the class level out of 5, the points left to spend, and which era the next level needs (or
  that the player must join a country);
- where the class gets its XP;
- a **Skill tree** button. The tree page draws the class's tree with each column headed by
  its level and era, learned skills in the class colour, skills that can be learned now
  outlined, and lines lit along the path taken. Clicking a skill shows what it does and why
  it's locked, with a Learn button when it can be learned. Reset and Forget class are on the
  same page.

Any class's tree can be opened from the list, read-only, to plan ahead.
