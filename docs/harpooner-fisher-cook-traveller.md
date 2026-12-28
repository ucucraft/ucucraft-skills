# Harpooner, Fisher, Cook and Traveller

Player-facing numbers are on the wiki's Skills page; this is where the code reads them.

| Class | Code | Settings | Needs |
|---|---|---|---|
| Harpooner | `harpooner/HarpoonerCombat` | `harpooner` | nothing; works on every item whose material is `TRIDENT` |
| Fisher | `fisher/FisherPerks` | `fisher` | `RodTuneEvent` and `FishLandedEvent` from UcucraftItems, fired by Fishing |
| Cook | `cook/CookPerks`, `cook/FarmHarvest` | `cook` | vanilla events; `CropHarvestEvent` from UcucraftItems, fired by Farming |
| Traveller | `traveller/TravellerPerks`, `VisitedLand` | `traveller` | nothing |

- **Attack speed** is a transient modifier `skills:trident_speed` on the player while a trident is in the main hand, checked on a slot change and every other tick. Swapping to an axe within a tick doesn't keep it.
- **Sweeps** go through `LivingEntity.damage(amount, player)`, so claims, allies and battles judge them as ordinary hits. A sweep triggers no further perks.
- **Storm Call** uses the lightning effect only: no fire, no charged creepers.
- **Reaper** breaks the crop with `Player.breakBlock`, so claims see a normal break, and takes the seed out of the drops.
- **Land visited** is a long array on the player (`ucucraftskills:travelled`), one number for each 256-block square. Steps longer than 80 blocks a second are teleports and count for nothing. The last 16 squares pay nothing, so circling doesn't level.
