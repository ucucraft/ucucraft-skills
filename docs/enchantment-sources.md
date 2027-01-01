# Where enchantments come from

An Enchanter gets every ordinary enchantment from the [enchanting table](enchanter.md) at vanilla levels, and everyone else at level I. Silk Touch and Infinity need an Enchanter.

Five enchantments never come from a table. They drop as enchanted books at a random level and need an Enchanter's anvil to go on gear.

## The five finds

Chances are per player kill and double at local difficulty 100.

| Enchantment | Sources |
|---|---|
| Mending | **every pirate ship's coffer, always**: 1 book, 2 on a xebec or brig, 3 on a galleon · any beaten invasion 6%, and 10% more from Black Sails and Blood · blood moon and war bands 0.6% · the deep, Heartland and Wreckers finds 0.4% · solar eclipse and aurora 0.3% · fishing (sea, reef) · treasure chests |
| Frost Walker | wraith 40% and sloop 10% coffers · frost invasion 15% · war bands 1.2% · cold snap, ice caves, and Glacier, Snowpine and Shiverfjord finds 1% · winter 0.5% · fishing |
| Soul Speed | lugger coffer 15% · ember invasion 15% · war bands 1.2% · the deep, and Blackmere, Dunesea and Aurum finds 1% · dungeon chests |
| Swift Sneak | ketch coffer 20% · insect invasion 15% · the deep, war bands, and Westwood, Silverbirch, Verdhollow and Palehollow finds 1% · solar eclipse 0.5% · dungeon chests |
| Wind Burst | galleon and brig 25%, xebec 20% coffers · stone invasion 12% · Stormcrown and Geodehaven finds 1% · war bands 0.6% · aurora and meteor shower 0.5% · storm sea 0.4% · treasure chests |

## Where to change them

| What | Where |
|---|---|
| Who gets which level, the five finds | Skills `enchanting` |
| Pirate coffers, war bands, invasions, event pools | Mobs `config.yml`: `rewards` and `item-drops.drops` (`"book:<enchantment>"`) |
| Finds by land | Mobs `drops.yml` `places` (`book:`) |
| Fishing | Fishing `treasure.yml` `templates` (`book:`) |
| Loot chests | Loot Chests `tables.yml` (`book:`) |
