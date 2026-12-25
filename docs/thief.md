# Thief (ЗЛОДІЙ)

> Which abilities a player has now comes from their skill tree, not their level alone: see [levels.md](levels.md). Level numbers below are the tree column each ability sits in.

A stealth/utility class. Its power is entirely ability-driven — no attribute passive — and unlocks
one ability per level. Grant it like any class: `/skills set thief [player]` or a `thief` scroll.

Code: [`classes/impl/ThiefClass.java`](../src/main/java/com/ucucraft/skills/classes/impl/ThiefClass.java)
and the [`thief`](../src/main/java/com/ucucraft/skills/thief/) package. All numbers live under
`thief:` in `config.yml`; all strings under `thief:` in `lang/*.yml`.

## Soft dependencies

Both are optional; the plugin runs without them (declared as `softdepend` in `plugin.yml`).

- **ucucraft-items** — provides the lockpick. Detected by its item-id PDC
  ([`Lockpick`](../src/main/java/com/ucucraft/skills/thief/Lockpick.java)), no compile-time link.
- **Countries** — its [public API](../../ucucraft-countries/src/main/java/com/ucucraft/countries/api)
  is compiled against (the sibling Countries build, `compileOnly`) and resolved at runtime through
  [`CountriesHook`](../src/main/java/com/ucucraft/skills/thief/CountriesHook.java). Its `LockService`
  decides which containers are locked and when a lock may be picked. Without it nothing is locked.

## Level abilities

| Level | Ability |
|---|---|
| 1 | Sneak to land safely from up to six blocks. |
| 2 | A sneaking attack from behind deals 10% extra damage. |
| 3 | Sneak and swap hands for a smoke screen with a 60-second cooldown. It provides two seconds of invisibility and a short burst of Speed I. |

**Intrusion stealth (with Countries).** Stepping onto another country's land normally sends its
citizens an anonymous "someone is intruding" alert. A Thief delays it by
`thief.stealth.delay-seconds-per-level` (3) seconds per level, up to `max-delay-seconds` (60).
From `silent-level` (5) entry sets off no alert at all; breaking, placing or opening something
still does, and a breach charge always does. [`ThiefStealth`](../src/main/java/com/ucucraft/skills/thief/ThiefStealth.java)
registers this with Countries' `IntrusionStealth` service, and stacks with the Shadows path's delay.

Lockpicking (`thief.lockpick.enabled`) is on by default. Pickpocketing (`thief.pickpocket.enabled`) is off; turning it on adds player inventory theft at level 3.

## Lockpicks

Right-click a container on another country's land with a lockpick. Anyone can try, not only a Thief, while Countries counts that land as open to them. The lock is a sequence of numbers: remember it and type it in chat. Behind it is a menu with a few random stacks from the container; what the picker takes leaves it for good.

| | Not a Thief | Thief 1 | 2 | 3 | 4 | 5+ |
|---|---|---|---|---|---|---|
| Numbers, time shown | 6–7, 0.6 s | 4, 1.2 s | 2–3, 1.5 s | 2–3, 1.5 s | 2, 1.8 s | 2, 1.8 s |
| Stacks offered | 3 | 3 | 4 | 5 | 6 | 7 |
| Taken | 1, at most 4 items | 1 | 1 | 2 | 3 | 4 |
| A failed try breaks the pick | always | always | always | always | half the time | never |
| Cooldown | 60 s | none | none | none | none | none |

The columns are `thief.lockpick.untrained` and `thief.lockpick.levels` in `config.yml`.

- A container can be picked once per raid, by anyone. Both halves of a double chest count as one. An empty container isn't used up and gives no XP.
- The owners are told someone is picking a lock and where, at most once a minute per lock. The Ghost skill hides where. A loud sound plays at the start and end; Quiet Picks silences it.
- A picked lock costs social rating like a broken block, and starts the shield after the raid.
- The pick is in the lock during the try, so logging out loses it. The answer must come within `answer-seconds` (15).
- Shulker boxes and bundles are never offered (`never`).
- No locks are picked during a battle, on alliance land, or on land that is closed, in grace or shielded. Your own and your allies' containers open as usual, also without Countries.

## Notes

- `/skills reload` re-reads config and language live.
