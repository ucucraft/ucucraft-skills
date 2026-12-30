# Runesmith (РУНАР)

> Which abilities a player has now comes from their skill tree, not their level alone: see [levels.md](levels.md). Level numbers below are the tree column each ability sits in.

Ordinary enchanting gives several compatible enchantments on one item, each at level I, for everyone including Runesmiths and operators. Anything higher comes from the **trim table**: a Runesmith stacks smithing templates on gear, and each template adds trim points to its enchantment. Mending, Silk Touch and Infinity only come from the trim table. Anyone can use the finished gear.

Every vanilla enchantment except the curses has a template: one of the 18 vanilla trim patterns or a glinting paper pattern. Both kinds work the same way. [Every template and where it drops](enchantment-sources.md)

`enchanting.enabled` controls the ordinary gate, `enchanting.overrides` sets individual ordinary caps and `enchanting.banned` keeps an enchantment off the trim table too. Smithing tables only apply cosmetic armour trims, for everyone.

## The trim table

Sneak and use an enchanting table with an empty main hand. It opens the smithing table's screen, titled Ench Table, where only trims work: click the gear and a template in your inventory, check the preview on the right, then click it. Each click uses one template and some XP levels.

**Trim points.** Each template adds points to its enchantment on that item. The amount comes from the applying Runesmith's class level (`enchanting.trim-points`):

| Runesmith level | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| Points per template | 1.0 | 1.25 | 1.5 | 2.0 | 3.0 |

Every whole point is one level, up to the enchantment's cap. Points stay on the item, so Runesmiths of different levels can work on the same item. Sharpness III takes three templates at level 1 or 2, two at level 3 or 4, and one at level 5. Points left over below a whole level carry to the next template.

**Caps** (`enchanting.trim-caps`) keep the strongest families below vanilla:

| Cap | Enchantments |
|---|---|
| III | Sharpness, Power, Impaling, all four Protections, Density, Piercing, Feather Falling |
| IV | Smite, Bane of Arthropods, Efficiency |
| II | Breach, Fortune, Looting |
| Vanilla maximum | Everything else (Unbreaking III, Mending I and so on) |

Gear above these caps, such as an old carved Sharpness V, is lowered the next time the gate checks it.

**Cost.** `enchanting.trim-level-cost` (2) XP levels per enchantment level the template adds.

**Vanilla rules.** The enchantment must suit the item and must not conflict with the enchantments already on it: Sharpness with Smite, Protection with Fire Protection, Silk Touch with Fortune, Mending with Infinity, Riptide with Loyalty and so on. The preview names the conflict. A stack of gear is refused; split it first.

**Levels.** Mending, Silk Touch and Infinity templates need a level 4 Runesmith (`min-class-level` in `runes/<pattern>.yml`). Anything worn outside the armour slots (weapons, tools, bows, tridents, maces, rods, shields) needs the Gear Trims skill; armour, elytra included, is open from level 1.

## Skill tree

Node ids are kept from the carving era so learned trees stay valid.

| Node (id) | Level | What it does |
|---|---|---|
| Trims (`runes`) | 1 | The trim table on armour. Plain right-click an old carved item to read its rune |
| Gear Trims (`gear-runes`) | 2 | The trim table on weapons, tools and bows |
| Resonance (`resonance`) | 4 | Trimmed gear sometimes acts one level higher, see below |
| Copy Templates (`copy-templates`) | 2 | A template, 3 emeralds, a diamond and a trim material in a crafting table make a copy, see below |
| Thrifty Hands (`move-runes`) | 3 | `spare-template` 0.25: a quarter of trims leave the template unused |
| Strip Curses (`strip-curses`) | 3 | Sneak-right-click an item to remove Binding and Vanishing |
| Practised Hand (`upgrade-runes`) | 4 | `trim-xp-discount` 0.5: the trim table costs half the XP |
| Runeweaver (`runeweaver`) | 5 | `extra-copies` 1: every new copy budget is one bigger |

Class XP (`xp.runesmith`): 10 per level the trim table adds, 20 per template copy, 15 per curse removed.

### Template duplication has a budget

Copying is a craft: a single template (split the stack first), `runes.duplication.cost` and one trim material in any order. Each click makes one copy and the original stays in the grid. Crafters can't do it. The **first** copy of a template stamps a budget on it from `runes.duplication.max-copies` by that material's tier (copper 5 … netherite 1), plus Runeweaver's extra copy. Every later copy of the same template spends that budget, whatever material is used, and the template is refused at 0. A copy is flagged and can never be copied itself, so the budget is the only lever.

### Resonance's scope

Resonance is a genuine mechanic, not just a sound cue, but it's scoped to what Bukkit's public API
can actually pre-compute rather than a full NMS-accurate "every enchant acts one level higher":
Fortune's drops are recomputed one level higher, Sharpness/Smite/Bane-family melee damage gets
the vanilla per-level flat bonus (+0.5), Protection gets an extra ~4% reduction, and Mending (which
has no vanilla levels to bump) has its repair amount scaled by `runes.resonance.mend-bonus` instead.
It works on any enchantment the trim table put on the item, and on old carved runes. Every proc plays
its sound and a particle even for enchantments outside that set, so the passive is never silently
inert. It just doesn't double-dip for enchant families Bukkit gives no pre-effect hook for. A
Resonance proc can go one level past the trim cap: that is the point of the skill.

## Shimmer reclaims templates

UcucraftItems' shimmer takes thrown gear apart. Skills hears it (`ShimmerDissolveEvent`) and gives back
some of the templates the item consumed:

| Spent on the item | Rolls |
|---|---|
| Trim table | 1 per template the table used up for that enchantment (kept templates don't count) |
| Old carved rune | 1, plus 1 per upgrade |
| Cosmetic trim (no rune) | 1 |
| Rune-curse on the item | none: the curse eats them all |

Each roll succeeds at `runes.shimmer.template-chance` (40%), plus
`runesmith-bonus-per-level` (5%) per Runesmith level of the player who threw the item, capped at
`max-chance` (60%). Wear then scales half the chance (`durability-weight` 0.5), so a worn-out item
rolls at half odds. Materials, XP and lapis levels never come back.

Each template that comes back is flagged as a copy, the same flag duplication sets, so it can't be
duplicated. Shimmer can't reset a duplication budget. The table counts the templates it consumes on
the item (`table_spent`), so an ordinary level I from lapis never earns a roll. Gear trimmed before
the count existed rolls once per earned level, minus one.

Balance: at 40% a template lasts 1.67 uses on average, at a level-4 Runesmith's 60% 2.5 uses. A
template stays scarce and keeps its trade value. Recycling never pays for itself: the item comes apart
at its durability, the material and XP are gone, and the copy can't be duplicated.

Anything shimmer leaves whole (gear without a recipe) loses its rune and table records along with its
enchantments, and keeps a rune-curse.

## Notes

- The ordinary cap applies to table rolls, anvils, villager offers, loot, fishing, mob drops and grindstone results. Existing gear and books are capped on login and when they enter a player's inventory. Trim-table levels and points live in the item's PDC (`table_trim/`, `table_points/`, `table_spent/`), so an anvil keeps them. Items trimmed before 0.11 start with as many points as their level. [EnchantmentGate](../src/main/java/com/ucucraft/skills/runes/EnchantmentGate.java)
- Carving was removed in 0.11. Carved items keep their rune (PDC, trim and lore, see
  [`RuneService`](../src/main/java/com/ucucraft/skills/runes/RuneService.java)), lowered to the new caps.
- Every template maps to a **vanilla** enchantment — no custom registrations, so nothing else on the
  server needs to know templates exist.
- Old carved items recorded their enchantment (`rune_enchantment`); items carved before 0.10 resolve
  through `runes.legacy-enchantments`.
- Accessibility: the resonance proc has a sound, so `classes.runesmith.visual-cue-level` must stay > 0
  (see [CLAUDE.md](../CLAUDE.md)).

## Reload

`/skills reload` re-reads config, language and `runes/`; caps, points and costs update live.
