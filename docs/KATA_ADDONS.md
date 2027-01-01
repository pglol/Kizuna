# Building on Kata Core

Kata Core is the body, movement and combat underneath Kizuna. It's open: weapon mods, power mods,
more fighting styles, or a whole anime fighting game can sit on top of it and use everything it does
with the body (the bending rig, the strikes and their contact, blocks, dodges, the body's weight and
the smoothing that keeps every animation joined up).

Two starters to copy: `templates/kata-power-example/` (Raijin: a complete power mod with skill trees,
actives, passives, progression and a taught ability) and `templates/kata-addon/` (a smaller one with a
fighting style too). Put `kata-core.jar` from `dist/` in its `libs/`
folder, rename the mod id and the package, and build with `gradle build`.

## What an addon can add

| What | Where | Notes |
|---|---|---|
| Powers and skills | `kata/skills/<tree>.json` | Skill trees on the **Arts** tab (right of Combat Deck), grouped by category. Each ability: active or passive, ranks, cost, requirements, level, cooldown. |
| What an active does | `KataApi.onUse("<id>", (player, rank) -> ...)` | Used with its ability slot's key (Z C B H by default); the server checks it's learned and off cooldown. |
| Progression | `KataApi.givePoints`, `setLevel`, `grant`, `rank` | Points are spent on the trees; `"learn": "granted"` abilities only come from your mod (a teacher NPC, a quest, an item). |
| Animations | `kata/animations/<name>.json` | Keyframes per bone, id `<modid>:<name>`. An ability's `"anim"` plays when it's used; `KataApi.play` plays one any time. |
| Fighting styles (combat mods) | `kata/styles/index.json` + `kata/styles/<name>.json` | Same format as Kata Core's own. They join the **Combat Deck**, not Arts. A move's `"anim"` gives it its own look. |
| Combat settings | `kata/module.json` → `"combat"` | `replace_core_styles`: take Kata Core's own schools out. `learn`: `start` (known from the start) or `granted` (only once you call `KataApi.teach`); `learn_each` per style. |
| Code, both sides | entrypoint `"kata"` → `KataAddon` | `onLanded`, `onUse`, `onLearned`, `play`, `teach`, `grant`... |
| Code, client | entrypoint `"kata_client"` → `KataClientAddon` | `KataClientApi.layer(...)`, `bare`, `mirror`, `knock(...)`, `shove(...)`, `toward(...)`, `still(...)` (the mouse turns nobody while it says so) |

The Arts tab is only for powers and skills. Kata Core's own fighting, and any combat mod's styles, live
in the Combat Deck.

Both sides need the same addons: styles, moves, abilities and animations are numbered in id order for the network.

## Weapons

A weapon is an item that names a **category**. The category already knows how it's held, where it's worn, how it's drawn and how the body
carries it, so an addon links its item to one, sizes it, and says only what's different. No code: one file in the addon's jar, `kata/weapons/NAME.json`:

```json
{"item": "mymod:oni_club", "category": "heavy",
 "scale": 1.3,
 "hold": {"pos": [0, -2, 0], "rot": [0, 0, 0]},
 "worn": {"on": "back", "pos": [-4, 0, 3.4], "rot": [0, 0, 150], "scale": 0.9}}
```

- `item`: the item, or `"#mymod:clubs"` for every item in a tag. Several at once: `{"weapons": [{...}, {...}]}`.
- `scale`: how big it is, everywhere.
- `hold`: where it sits in the fist (pixels) and how it's turned (degrees).
- `worn`: where it is till it's drawn. `on`: `back`, `hip`, `belt`, or `pocket` / `none` (not seen). `pos` is from the neck, in pixels: x to the left of the body, y down, z behind.
- Anything else a category has can be changed for one weapon too: `damage`, `reach`, `seconds` (the draw), `grab` (how far into it the hand has hold), `stance`, `draw`, `sound`.
- `"stance": "staff"` is walked with like a cane, its foot on the ground. How long it is comes from the model: nothing to set.
- `sheath`: the model of its scabbard. Worn `on` the `hip` it stays there while the blade's out, and the blade slides back into it; anywhere else it's only on while the weapon's put away.
- `tail`: a loose half on a chain: `{"model": "mymod:item/other_half", "at": [0, 4.2, 0], "chain": 2.6}`. It swings by itself.

| Category | Under | Carried | Comes out |
|---|---|---|---|
| `weapon` | | at the side | off the hip |
| `blade` | weapon | low, point ahead | across to the hip, the other hand on it |
| `bokken`, `greatsword` | blade | low, point ahead | off the hip; over the shoulder with both hands |
| `bat` | weapon | on the shoulder | over the shoulder |
| `odachi` | greatsword | on the shoulder | off the left hip, out of its scabbard |
| `nagamaki` | blade | on the shoulder | off the left hip, out of its scabbard |
| `heavy` | bat | on the shoulder | over the shoulder, both hands, the body sinking under it |
| `staff` | weapon | stood up beside you | over the shoulder |
| `spear` | staff | stood up beside you | over the shoulder |
| `glaive` | spear | stood up beside you | over the shoulder, its blade bare once it's out |
| `knuckles` | weapon | on both fists | out of the pockets |
| `chain` | weapon | hanging from the hand | from behind the belt |
| `nunchucks` | chain | hanging from the hand | from behind the belt |

A category of your own is `kata/weapon_categories/NAME.json`: `{"parent": "blade", "name": "Scythe", "draw": "shoulder", "stance": "staff", ...}`.
Stances: `side`, `blade`, `shoulder`, `staff`, `fists`, `chain`. Draws: `hip`, `shoulder`, `belt`, `pocket`. The core's own are in
`kata_core/weapon_categories.json`. From code: `Arms.category(...)`, `Arms.weapon(...)`, and `Arms.of(stack)` for what something is.

**The model**: stood up along y, its grip at the middle (8, 8, 8), an edge towards -z. `tools/weapons/make.py` makes the core's.

**Where it's found**: weapons aren't sold or crafted. `found` (a list of `rack`, `hall`, `club`, `workshop`, `hideout`, `bedroom`, `shrine`,
`store`, `forest`) is where it turns up in the Kizuna town: a dojo's sword racks, by the wall of its hall, the school clubs' stores, work benches and tool walls, the
desks and tables of those who run things, bedrooms, shrines, warehouses, huts in the forest. `often` how often against the others (1 is usual, 0 never). It comes with the category; say it for one weapon to change it.
NPCs who wait in alleys carry what's found in a `hideout` or a `store`. It's lost when whoever has it is killed, and can be got off them in a fight.

**How it fights**: a category's `moves` names a set of moves (`blade`, `bat`, `heavy`, `staff`, `fists`, `chain`), and with the weapon out those are the only ones thrown.
They reach further and hit harder by the category's numbers. A category without `moves` swings the style's own arm strikes.

A set of your own is `kata/weapon_moves/NAME.json`, named in your category as `"moves": "NAME"`. Copy the core's `kata_core/weapon_moves/blade.json` and change it:
- `id`, `name`, `color`, `blurb`; `tip`: how far the end of it is from the hand (pixels), for the trail.
- `poses`: named poses. `stand` (the stance) and `guard` are needed. A pose is words: a letter, then numbers with commas between.
  `f` forward, `z` to the side, `u` up (blocks); `y` turned (degrees); `c` chest, `h` head (pitch, yaw, roll); `a` right arm, `l` left arm, `r` right leg, `k` left leg (pitch, yaw, roll, bend);
  `g` where the right hand holds it (pixels in the chest's frame: x to the body's left, y down, z behind); `d` which way it points from there; `o` how far along it the left hand is (`o-99`: off it);
  `s` how far it's spun round from where `d` points (degrees, as many turns as you like), `x` the line it spins about (`x1,0,0` rolls forward, `x0,-1,0` sweeps flat from right to left, `x0,0,1` turns like a propeller in front), `p1` it's in the left hand for now. Land the blow on a whole turn (`s0`, `s360`, `s720`), and only change `x` on one.
- `moves`: `id`, `name`, `path` (what the blow is like to take: `hook`, `straight`, `upper`...), `kind` (`light`, `heavy`), `contact` and `length` (seconds), `damage`, `push`, and if wanted `lift`, `knockdown`, `low` (at the legs),
  `from` (`air`), `run` (the one off a run), `hand` (`lead`: the left). `keys`: `"0.10 pose | 0.27 pose word word | ..."`, seconds, a pose, and any words that are different this time.
- `starter`: which moves are thrown from where: `top_right`, `top_left` (three lights, then the heavy), `air`.
- `both_ends`: true for one held in the middle. `clash`: the moves it uses in a clash battle, for high, left, low and right, then the one that wins it.
- `finishers`: `by` and `on` are the keys of the one doing it and the one it's done to; `hits` when it lands (ticks); `quick` for a short one.

`python tools/weapons/look.py out.png NAME [move ...]` draws a set as stick figures, and says how far off the blow is.
`python tools/weapons/spin.py out.png NAME [move ...]` draws the moves as they play, spins and all, and says whether it cuts through the body, leaves the hands, goes in the floor or turns too fast.

## The four carried

Everybody carries four things ready to hand: something that heals, a weapon, a tool and one extra. An item is a weapon by the above; what
heals is any food or drink, a bandage, or an item in `#kata_core:gear/heal`; tools are pickaxes, axes, shovels, hoes and `#kata_core:gear/tool`. The extra
takes anything. `/kata carry <item>` puts one in its place. `/kata loose` knocks what's out of your hand, the way a fight does.

## How a body is drawn each frame (the layers)

Every layer is open to read; addons add theirs at step 4.

1. **Springs**: the walk, run, jump and landing, from how the body moves.
2. **Holding on**: ledges, chains, ropes, a grapple, meditation.
3. **The strike**: the move's path (or its clip).
4. **Animations, then addon layers**: clips playing on the body, then every `PoseLayer`.
5. **Defence and contact**: hit reactions, the guard tracking what's coming, blocks meeting the strike, slips.
6. **Weight** (`Physique`): every part springs about its pose. Blows knock the part they land on, landed strikes rebound, guards give, and the body's own speeding up, stopping and turning sway the chest, head and arms. Motion runs down the body: chest to head and arms, arm to forearm.
7. **Smoothing** (`Fluid.settle`): wherever the pose would jump between frames, it carries on from where it was drawn and settles onto the new pose.

Rules for a layer:
- Change only the bones you mean to; the rest of the body keeps doing what it was.
- Blend a bone toward a shape as one rotation (`KataClientApi.toward`), never angle by angle.
- Don't smooth or delay inside your layer; steps 6 and 7 do that for everything, the same way.
- Don't fight Minecraft's model: Kata owns the limbs, so Minecraft's walk swing never adds on top.

## Angles

Degrees, as `[pitch, yaw, roll]` on top of standing straight, the same numbers the pose editor shows
(press O in game). Arms: pitch -90 points forward, -180 straight up. Forearms and shins only bend
(pitch, positive). `offset` is the whole body's shift in model pixels: x left, y down, z back.
