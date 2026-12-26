# Enchantments as templates

Every vanilla enchantment except the two curses has one Runesmith template. A template is either a vanilla armor trim template or a glinting paper pattern tagged `ucucraftskills:trim_pattern`. Both work the same way at the trim table. The map has no vanilla structures, so the sources below are the only way to get templates. Shimmer gives some spent templates back as copies that can't be duplicated ([reclaim rules](runesmith.md#shimmer-reclaims-templates)), but it never creates one.

## Levels and compatibility

All enchanting follows vanilla's compatibility rules. The trim table stops at each enchantment's trim cap, which for the strongest families is below vanilla.

| Path | Who | Level reached | Rules |
|---|---|---|---|
| Lapis table, anvil, villagers, loot | everyone | I | vanilla offers, capped at I |
| Trim table (sneak + right-click an enchanting table) | Runesmith | 1 to 3 trim points per template by Runesmith level, one level per whole point, up to the trim cap | must suit the item and must not conflict with its enchantments |

Trim caps: III for Sharpness, Power, Impaling, the four Protections, Density, Piercing and Feather Falling; IV for Smite, Bane of Arthropods and Efficiency; II for Breach, Fortune and Looting; the vanilla maximum for the rest. Sharpness III takes 3 templates from a level 1 Runesmith, 2 from level 3 and 1 from level 5. Mending, Silk Touch and Infinity never come from ordinary enchanting (`enchanting.overrides: 0`) and their templates need a level 4 Runesmith. [Points, costs and the skill tree](runesmith.md#the-trim-table)

The 18 vanilla patterns went to the enchantments that used to go past III, when carving still existed (removed in 0.11). The split stays so that existing templates keep their meaning.

## Where each template comes from

Pool chances are per player kill of a themed mob from that pool and double at difficulty 100. Regional finds roll 3.5% for the template on a regional variant kill. Fishing entries are weights inside the treasure category. ★ marks vanilla treasure enchantments, which keep rarer and more situational sources.

### Armor

| Enchantment | Max | Template | Sources |
|---|---|---|---|
| Protection | IV | Sentry | Silverbirch finds · swarm 2% · cold snap 0.5% · loot chest treasure |
| Fire Protection | IV | Shaper | volcanic eruption 1.5% · sulfur caves 1.2% · heat wave 0.8% |
| Blast Protection | IV | Ward | Palehollow finds · caves 0.8% · earthquake 0.8% |
| Projectile Protection | IV | Coast | Shiverfjord finds · pirate coffers (cutter, wraith, galleon, sloop, brig) |
| Feather Falling | IV | Dune | Stormcrown finds · Glacier mobs 0.4% |
| Thorns | III | bramble | Verdhollow finds · lush caves 0.6% · spring 0.5% |
| Unbreaking | III | anchor | caves 1% · swarm 2.5% · fishing (lake, river, swamp) · loot chest supplies and treasure |
| Respiration | III | gill | fishing (coast, reef, cave) · warm sea 1.2% · open sea 0.6% |
| Aqua Affinity | I | diver | fishing (reef, cave) · warm sea 0.8% · tsunami 0.8% |
| Depth Strider | III | current | fishing (river, sea, coast) · cold sea 1.2% · tsunami 1% |
| Frost Walker ★ | II | rime | Glacier finds · ice caves 1% · cold snap 1% · winter 0.5% |
| Soul Speed ★ | III | wisp | the deep 1% · dungeon chests |
| Swift Sneak ★ | III | shade | the deep 1% · solar eclipse 0.5% · dungeon chests |
| Mending ★ | I | Raiser (level 4) | pirate galleon 8% · brig 5% · swarm 0.4% · solar eclipse 0.3% · aurora 0.3% · the deep 0.2% · loot chest treasure |

### Melee

| Enchantment | Max | Template | Sources |
|---|---|---|---|
| Sharpness | V | Spire | Heartland finds · swarm 2% · loot chest treasure |
| Smite | V | Eye | blood moon 1.5% · solar eclipse 0.8% · caves 0.4% · dungeon chests |
| Bane of Arthropods | V | Vex | Blackmere finds · lush caves 1.2% · autumn 0.4% · dungeon chests |
| Knockback | II | ram | earthquake 1% · swarm 0.8% |
| Fire Aspect | II | Wild | Westwood finds · volcanic eruption 0.8% |
| Looting | III | salvager | Wreckers finds · Black Sails crews 0.6% · pirate xebec 20% · brig 25% |
| Sweeping Edge | III | scythe | autumn 1% · Heartland mobs 0.4% · dungeon chests |
| Lunge (spear) | III | lancer | Aurum finds · swarm 0.8% |
| Density (mace) | V | Flow | meteor shower 1.5% · swarm 1% |
| Breach (mace) | IV | Wayfinder | earthquake 1.2% · swarm 1% |
| Wind Burst ★ (mace) | III | gust | aurora 0.5% · meteor shower 0.5% · storm sea 0.4% |

### Tools

| Enchantment | Max | Template | Sources |
|---|---|---|---|
| Efficiency | V | Snout | Dunesea finds · caves 1% · dripstone caves 0.6% · loot chest treasure |
| Fortune | III | prospector | Geodehaven finds · dripstone caves 1.2% |
| Silk Touch | I | Silence (level 4) | the deep 0.4% · ice caves 0.2% |

### Bows and crossbows

| Enchantment | Max | Template | Sources |
|---|---|---|---|
| Power | V | Bolt | Snowpine finds · swarm 2% |
| Punch | II | recoil | sandstorm 0.8% · Snowpine mobs 0.4% |
| Flame | I | ember | volcanic eruption 1% · heat wave 0.6% · sulfur caves 0.6% · summer 0.4% |
| Infinity | I | Host (level 4) | blood moon 0.3% · swarm 0.4% |
| Multishot | I | volley | sandstorm 0.5% · Black Sails crews 0.8% · pirate lugger 15% · galleon 25% |
| Piercing | IV | Rib | sandstorm 1.2% · Dunesea mobs 0.4% |
| Quick Charge | III | latch | Black Sails crews 1% · pirate ketch 20% · sloop 10% |

### Tridents and fishing rods

| Enchantment | Max | Template | Sources |
|---|---|---|---|
| Impaling | V | Tide | fishing (sea, reef) · deep sea 1.5% · tsunami 1.2% · pirate wraith 20% |
| Riptide | III | undertow | fishing (sea) · storm sea 1% · tsunami 0.6% |
| Loyalty | III | tether | fishing (coast, lake) · open sea 1% |
| Channeling | I | tempest | fishing (sea) · storm sea 1.2% |
| Lure | III | angler | fishing only |
| Luck of the Sea | III | mariner | fishing only (sea, coast, reef) |

## How the sources divide the work

- **Regional finds** give one core template per habitat, so countries trade for the rest. Heartland Sharpness, Silverbirch Protection, Dunesea Efficiency, Snowpine Power, Geodehaven Fortune and so on.
- **Caves** carry mining and spider enchantments, and the rare ones get deeper: Silk Touch, Soul Speed, Swift Sneak and Mending live in the deep.
- **Events** carry what fits them: undead events give Smite, heat gives fire, earthquakes give Breach and Blast Protection, the sky gives Density and Wind Burst.
- **The sea** carries the water and trident enchantments. Fishing alone gives Lure and Luck of the Sea. Pirates give Projectile Protection, Looting and the crossbow enchantments.
- **Swarms** give general combat templates and are a steady second source of the rune-only Mending and Infinity.
- **Loot chests** are placed by admins. They give a few core templates and, in dungeons, undead, spider and dark-themed ones.

## Configuration

| What | Where |
|---|---|
| Vanilla pattern → enchantment | `ucucraft-skills/src/main/resources/runes/<pattern>.yml` |
| Paper pattern → enchantment | Skills `enchanting.table-patterns` |
| Points per template by Runesmith level | Skills `enchanting.trim-points` |
| Trim caps | Skills `enchanting.trim-caps` |
| XP per level added | Skills `enchanting.trim-level-cost` (2) |
| Regional finds | Mobs `variants.yml` (`trim:` or `custom-pattern:`) |
| Pool, swarm and pirate drops | Mobs `config.yml`: `item-drops.drops` (`"template:<pattern>"`) and `rewards` |
| Fishing | Fishing `treasure.yml` `templates` |
| Loot chests | Loot Chests `tables.yml` (`pattern:` entries) |

## Upgrading from 0.9

Six vanilla patterns changed meaning: Tide (Depth Strider → Impaling), Ward (Thorns → Blast Protection), Coast (Respiration → Projectile Protection), Shaper (Fortune → Fire Protection), Flow (Riptide → Density) and Wayfinder (Loyalty → Breach). The Fortune paper pattern is now Mariner, and `fortune` stays mapped to Luck of the Sea, so drops made before the change still work.

Gear carved before 0.10 keeps its enchantment through `runes.legacy-enchantments`. Since 0.11 every carved level is lowered to the trim cap the next time the item is checked.

Stock rune files and an untouched `config.yml` are replaced automatically. A customized `config.yml` keeps its own `enchanting.table-patterns`, so add the new paper patterns there by hand. The legacy map falls back to the bundled defaults.
