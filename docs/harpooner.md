# Harpooner

Player-facing numbers are on the wiki's Skills page. The code is `harpooner/HarpoonerCombat`, the settings are `harpooner`, and it works on every item whose material is `TRIDENT`.

- **Attack speed** is a transient modifier `skills:trident_speed` on the player while a trident is in the main hand, checked on a slot change and every other tick. Swapping to an axe within a tick doesn't keep it.
- **Sweeps** go through `LivingEntity.damage(amount, player)`, so claims, allies and battles judge them as ordinary hits. A sweep triggers no further perks.
- **Storm Call** uses the lightning effect only: no fire, no charged creepers.

## Retired classes

Fisher, Cook and Traveller were removed in 2026-12 because their skills overlapped with country paths (`retired-classes` in config.yml). A player who had one is told on join and picks another with `/skills class choose <class>`, keeping their level and XP. A scroll of a retired class turns into a random other class's scroll.
