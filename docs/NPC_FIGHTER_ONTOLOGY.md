# Kata NPC fighter ontology

How a Kata NPC (`Dummy` and every fighter built on it) sees a fight, moves and decides. The code in
`kata-core/.../Dummy.java` (the section "the mind") follows this document term for term: if one
changes, the other changes with it.

The rule over everything: **an NPC is held to a player's body and a person's mind.** It moves with a
player's speeds and a player's parkour, it can only do what a player's inputs could do, and it decides
on a human beat with a human reaction time, never "as soon as the numbers allow".

## 1. Perception (what it knows, and when)

It does not read the world every tick. It takes a **read** once a **beat** (section 4), and acts on
that read until the next one. Between reads it is blind to changes, exactly like reaction time.

| Fact | Meaning |
|---|---|
| `dist` | Centre to centre, flat. |
| `band` | The range band `dist` falls in (section 2). |
| `closing` | How fast the gap is shrinking (blocks a tick, + = coming together). |
| `foeGuard` | The foe has the guard up. |
| `foeStriking` | The foe threw something it saw wind up (`anticipate`). |
| `foeWhiffed` | The foe's strike ended without landing on it: they're recovering. |
| `foeBreath` / `ownBreath` | Guard stamina (poise), 0 to 1. |
| `foeDown` | The foe is lying down or getting up. |
| `foeAbove` | The foe is more than a body's height above it (on something, or in the air). |
| `hurt` | It was hit since the last read. |

## 2. Range bands

| Band | Distance | What happens here |
|---|---|---|
| `CLINCH` | under 1.2 | Too close to strike well: grab, or step out. |
| `POCKET` | 1.2 to 2.4 | Striking range (the lunge covers the rest). |
| `FRINGE` | 2.4 to 4.5 | Measuring range: footwork, feints, entries. |
| `OUTSIDE` | 4.5 to 14 | Out of it: walk or run back in. |
| `GONE` | over 14 | Find a way to them (pathfinding), running. |

## 3. Phases (tempo)

A fight is a cycle, not a stream of attacks:

`NEUTRAL → ENTER → EXCHANGE → EXIT → NEUTRAL`, with `PRESS`, `RECOVER` and `CHASE` around it.

| Phase | Body | Leaves when |
|---|---|---|
| `CHASE` | Runs at them; vaults, climbs and jumps whatever is in the way. | In `FRINGE`. |
| `NEUTRAL` | Circles at about 3 blocks, bouncing in and out of the edge of their reach, changing direction now and then. | It chooses to enter (initiative or an opening). |
| `ENTER` | A committed step or dash in. | In `POCKET` (then `EXCHANGE`), or the entry is stuffed (hit). |
| `EXCHANGE` | Feet planted, a string of 1 to 3 strikes. | The string is done, it's hit, or the foe's guard holds twice. |
| `EXIT` | Steps back out at an angle to `FRINGE`. | Back in `FRINGE`. |
| `PRESS` | Follows a foe who's hurt, winded or down, staying in `POCKET`; strikes on openings. | The opening closes. |
| `RECOVER` | Low on breath: keeps out in `FRINGE`/`OUTSIDE`, guard ready, circling. | Breath back over half. |

Each phase is held for at least its **commitment** (a few beats): nobody changes their mind every tick.

## 4. Beat and reaction

- A **beat** is 5 to 9 ticks (shorter the more skilled). Decisions are only made on a beat.
- **Reaction** to a strike coming in (guard, dodge, or misread) is 100 to 400 ms, decided when the wind-up
  is seen, never at the moment of contact.
- **Hesitation**: entering `POCKET` does not mean striking at once. It strikes on the next beat, sooner
  when there's an opening.

## 5. Openings (when to hit)

It only starts an exchange on **initiative** or an **opening**:

- `foeWhiffed`: punish window, from their strike ending until 6 ticks after.
- The foe's breath under 0.25 (their guard is about to break).
- The foe just took a hit (`PRESS`).
- The foe is backing straight away (no angle) at `POCKET` edge.
- **Initiative**: nothing at all is happening, and it decides to make something happen (more often the
  more aggressive / skilled it is, and less often against a raised guard).

## 6. Movement (a player's body)

| Primitive | Speed (blocks a tick) | Notes |
|---|---|---|
| `walk` | 0.13 | Footwork in `FRINGE` / `POCKET`. |
| `run` | 0.27 | `CHASE`, `OUTSIDE`. Sprinting: drawn running. |
| `dash` | 0.38 burst | `ENTER` only, one burst then walk. |
| `backstep` | 0.18 | `EXIT`, dodges. |
| `circle` | 0.11 sideways | `NEUTRAL`, `RECOVER`. |
| `step-up` | jump 0.42 | A one-block rise ahead. |
| `climb` | jump 0.62 | A two-block wall with room on top, when the way on is over it. |
| `leap` | jump 0.42, run ×1.35 | A drop or gap ahead with ground beyond, while running. |
| `dash` | 0.98 falling to 0.12 over 5 ticks | Going in from outside the pocket; now and then out of an exchange, back or to a side. Needs breath, then a second or two before the next. |
| `wall-climb` | jump 0.42, catch, launch up to 1.1 | They're more than 2.4 above and a wall of 3 or more stands in the way: caught, held a beat, launched off upward, caught again, over the top. Never run straight up. |
| `wall-down` | 0.3 building to 0.9 | They're more than 2.4 below and there's a drop of 4 or more ahead: run down its face, kicked off into a roll. |

Its feet are its own: in combat it never uses vanilla pathfinding (that's only for `GONE`). Velocity
is set as a player's input would set it (accelerating, not teleporting), and in the air it keeps its
momentum with only a little air control.

## 7. Actions (a player's inputs only)

`strike(move)`, `guard`, `dodge(back|left|right)`, `grab`, `jump`, `airStrike` — the same moves,
costs (breath) and rules a player has. It never does what a player couldn't.

## 8. Weight, mistakes and adapting

- **Heavies**: 14% of strikes, more into a guard that's holding (12% per held strike), against a winded
  foe (+20%) and at the end of a string; never when low on breath itself. Thrown with 0.45 to 0.75 power,
  sometimes a full 0.85.
- **Reading** a strike coming: 36% + 13% per skill level; ×0.45 for 0.7 s after being hit (rattled, so
  strings get through), ×0.7 when low on breath, ×0.8 against strikes coming one on another.
- **Used to you**: the same strike from the same side again is read better each time (5% + 3% a skill level, 30% at most);
  a change, a little worse. **Fraying**: every blow held off without a two-second rest makes the next harder to read
  (17% − 2.5% a skill level, half at most). No read is ever better than 85%.
- **Wrong side**: 30% − 8% per skill level of reads guard the wrong side.
- **Riposte**: off a parry it strikes straight back (a counter).
- **Adapting**: its read is scaled by how the fight is going, ×0.92 (well ahead) to ×1.08 (well behind),
  reset when it calms down.

## 9. Crowds

- Several NPCs on one foe take **turns**: one claims the attack (its ENTER) and the rest hold their places until
  the turn passes.
- **Places** (`Ranks`): all on their own side of it, never a ring. Two side by side; three or four in a line bent
  round a little; from five, a front rank of three, one wide on each hand, and the rest behind the gaps. Only the
  front rank goes in; when one of them goes down, the nearest behind steps up. The line faces from wherever most of
  them are, and swings round after a foe who breaks through it.
- **Leaping in**: from 2.8 to 5 blocks, 12% + 5% per skill level of its entries come through the air, the
  strike thrown on the way down. Never in a brawl (several on one).
- **In a brawl** everyone keeps their feet on the floor: no dashes inside 5 blocks, no leaps in, planted strikes, one
  blow at a time. Whoever is outnumbered has the same flow, breaker and turnabout as a player (`Flow`).
- **Backstep** is slow (0.115), as a player's backing off is while squared up.

## 10. Whose fight it is

`Tempo.command(a, b)`, -1 to 1: who's better (skill), how the last few seconds went (blows landed, met, slipped,
parried; it fades in about five seconds) and who has more breath. Read on the beat, one on one only.

| | It has the fight (over 0.12) | They have it (under -0.12) |
|---|---|---|
| `NEUTRAL` | Walks straight at them (2.5 blocks), cuts off the way they step, picks its moment | Gives ground (3.3 blocks), looks for the way round, waits |
| Going in | Feints first, one time in three (skill 2 and up): half a step in and out | Seldom |
| Strings | 2 or 3, and it often stays in for another (`PRESS`) | 1 or 2, then out |
| Reading strikes | Up to 30% better | Up to 30% worse |
| Its blows | Up to 30% harder | Up to 30% softer |

- **A firm guard**: a block raised into the blow (8 ticks or less before it) or made by whoever has the fight throws the
  striker back 1.25 blocks (1.9 off a heavy) onto their heels. Till they find their feet (13 to 17 ticks) a blow on
  them counts as a counter, and a heavy takes them off their feet. At most every 30 ticks. NPCs: 6% + 9% a skill level,
  under half that again within 90 ticks of the last.
- **Meeting a strike**: close in, an NPC sometimes throws into what's coming, timed to meet it. Two strikes that meet
  clash; both go straight again; by the fourth in a row at the latest one goes through, and it's most likely theirs whose fight it is.
- An NPC's heavies and throws send someone about ten blocks at most, and a run-up gives a light nothing extra: they stay in the fight.
  Over 14 blocks off (or out of sight) it runs after them at a player's run, up to 40.
- Nobody is backed off a mat (`Dummy.ring`).
