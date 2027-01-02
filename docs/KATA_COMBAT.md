# Kata combat rules

The rules every fighter (player or NPC) is held to. Code: `kata-core/.../Fighting.java` (server),
`client/Fight.java` (the striker's side), `client/Hitbox.java` (touch), `Dummy.java` (NPCs, see
`NPC_FIGHTER_ONTOLOGY.md`).

## Touch
- Bodies are the model's own boxes, posed every frame: head 8³ px, torso 8×12×4, arms 4×4 (slim 3×4)
  split at the elbow, legs 4×4 split at the knee. Limp bodies use their ragdoll's points; NPCs use the
  position they're drawn at.
- A strike lands when the striking limb (fist/foot path, forearm/shin, upper arm/thigh), with its own
  thickness, meets a box inside its contact window.
- Air strikes at the one you're stringing, and the launcher, land whenever that body is truly within the
  strike's reach (1.7 punches, 2.0 kicks) in front of you; only a dodge (or a guard, for the launcher)
  stops them.
- `/kdebug` draws every box and logs each strike to `kata_hits.log`.

## Force
- Every blow drives the body the way it travelled: straights back, hooks/roundhouses/elbows across (a
  right one to the striker's left), backfists the other way, overhands down and across, uppercuts up.
  Air hits drive straight on (the string stays in front).
- The struck body shifts and leans off the impact, the far leg bracing; the striker steps in after a
  ground hit (takes the ground given).

## Timing
- **Hit-stop** (`Fight.stopOf`, `holdStruck`, `land`, `blow`): both bodies hold together. Whoever's hit is bent into the blow first (25 ms), then the two lock
  with the fist, foot or weapon right on them, a small tremor dying away through the one struck, and both go on from there. Light 55 ms; heavies 85, 115 or 150 by charge;
  on a guard, one 55 ms stop and no more; a perfect block holds both 80 ms. Each blow of a finisher holds 50 ms (the last 90) and the time's made up after it.
  Someone else's strike is shown 40 ms after word of it, so word of the blow finds it still on the way in, never past. Replays go by the same.
- A landed light flows into the next pressed one through its recovery (hit-confirm).
- **A perfect dodge** (timed so the blow meets nothing, or steps you clear of it) leaves them open for 0.6 s: no strike, guard
  or dodge, and your answer can't be clashed with. An NPC that slips yours leaves you open for about half that.
- An NPC only dodges a strike that's really coming: it goes in the last two or three ticks before it lands, aside from a straight
  one, under one coming round, back from a kick. Seen too late, or called off (a feint), it doesn't dodge at all.
- Afterimages mean one thing: a strike went through there. Never drawn over a body, and the bright line is only round the limb that's striking.
- One dodge every 0.5 s, unless it slipped something: then the next is there at once.
- A dodge can cut a strike's recovery short (a little breath); so can raising the guard after its last hit.
- **Counter hit**: struck while winding up (or by a riposte, the strike right after a parry): ×1.3,
  longer stagger, their strike cancelled, `COUNTER`.
- **Proration**: each further hit in a string does 8% less (down to 50%) and holds them 6% less (down to
  55%); a string ends after 1.5 s without a hit. The striker sees the count from 3 hits.

## Weight
- Stepping in as it lands: up to +25%; backing off: down to −15%. Out of breath: down to 75%.
- Sounds are the game's own (made from real recordings by `tools/sound/sets.py`): hand or foot, quick, firm or heavy, guards, perfect blocks, falls,
  slams, walls, grabs, and the limb's rush through the air just before it arrives. Each has 4 to 8 takes and never the same one twice running.
  One blow is one sound: your own is heard the moment it touches, and the server's word of it isn't played over it. Fighters struck by someone don't
  give Minecraft's yelp. `/kfx sounds deep|picks|bone|soft` changes the set (deep is the standard).

## Launcher
- Space + click on the ground: an uppercut (Tenkyaku: skyward kick, Senpu: rising crescent), planted.
  On hit: popped up hard, then held light in the air, helpless, for you to jump up and string. In a fight,
  space waits 0.2 s for a click before it jumps.

## Takedowns
- Each style has two, moves like any other: known with the style, and yours to put in the deck (marked "takedown"
  there; never in a starter deck, and NPCs, who fight with those, don't use them). The light one goes in the
  finisher's slot, the heavy one in the heavy's.
  Taijutsu: ankle sweep, leg reap. Senpu: reaping sweep, whirling sweep. Tenkyaku: heel hook, scissor takedown.
- Landed, it takes the legs from under them: over backwards, on to their back at your feet (a moment longer for a
  heavy). Little damage; it needs no charge. Going through a string doesn't save them from it.
- Beaten by a guard, a dodge, or being off the ground. Nobody goes down again within 3.5 s of the last time.
- In a style's JSON: `"takedown"` says how it's done; `"late"` numbers a move added since after all the others
  (replays hold only the number).

## The hold
- Fist: drawn back, into the ribs, held there a beat. Knee (looking down at them): into the back of the thigh. The
  held one's elbow back: into yours, and your grip gives. Each is felt as it gets there, folds whoever takes it,
  and moves nobody off their spot. The hands are on the arm, the neck, the ribs where they really are.
- Into it, out of it, and from the choke to the drag (round your side, not through you) the body goes over, never jumps.

## Recovery
- Knocked down: space with a direction rolls out that way; space alone gets up where you lie.

## The sense and the counter
- Anyone winding a strike up at you (player or NPC) is marked: a glint over their head (gold; red for a
  heavy) that tightens as it comes; out of view, a chevron at the screen's edge points round to them.
- Tap guard while a mark's within 0.55 s of landing (and they're within 5.5 blocks): you turn to them,
  their strike is met (a parry, whichever way it comes), and your strike goes straight back as a counter
  (6% breath).
- `/kata spar <count> [skill]` puts a ring of sparring partners on you (they take turns, as a crowd does);
  `/kata spar stop` ends it.

## Ground and guard
- A heavy met on the guard drives the blocker back along its line (and their body shows the shove).
- Squared up (locked on or in a fight), backing straight off is 38% slower (players and NPCs).
- Knocked-down bodies only start getting up once they're lying on something.

## Flow: fighting several at once (`Flow`)
Players and NPCs alike, with two or more on them.
- **Flow** counts up: a hit, a dodge or a counter that comes off. A beat without one, or being hit, takes it back.
  Every point: 7% more damage, light hits push further, and a longer stride across to the next of them
  (3.7 blocks, up to 5): a run on your feet, not a dash.
- **Planted**: with several on you, moves that flip, hop, spin or leave the floor are thrown as planted ones
  (straight, hooks, elbow, front kick, uppercut; overhand, palm, push kick).
- **Counter**: guard tapped as a marked strike comes in meets it from any side, even in the middle of a light of yours.
- **From 4**: a heavy held a third or more takes them off their feet, and whoever's behind them goes down under them.
- **Breaker** (at 8): the next heavy floors everyone within 4.4 blocks and staggers those out to 6.
- **Turnabout**: under 45% health, with two or more on you, a counter or dodge that comes off throws everyone within
  4.2 blocks off you and puts your flow at 6 or more. Once a minute.

## Finishing blows and deaths
- The blow that kills (or knocks out, in a bout) slows the world for both fighters, lands with a heavy
  jolt and calls K.O.; a dead body is sent the way the blow drove it.
- Deaths: no red flash, no tipping over. The one who died is hidden and a body is left in their place
  (dressed as they were), limp from their last pose and flung by the killing blow: a ragdoll that never
  gets up. It lies 14 s (a player's
  till they're up again, and 5 s more), then sinks into the ground over 3 s in a drift of ash. At most 16 bodies at once.
- Down on the ground a body only ever loses speed, goes over off its side, and an arm or leg it's propped on gives way.
  `tools/lab/bodies.py` throws 40 and measures how they end up.
- Whoever's in the way is walked round, standing, coming or lying there (`Room.java`; `tools/lab/passby.py`); with no way past they wait.
- A body thrown at a wall slides down it and comes away from it to lie flat (`tools/lab/bywall.py`).
- **Glass** (`Glass.java`, `client/Shards.java`): a limp body going into it at 3.5 m/s across (9 down on to a roof of it) goes through and
  on, a little slower and 1.5 health down; strikes put it out too. What's glass is the block tag `kata_core:shatters` (any mod's windows
  can be added); `kata_core:chips` is windows only painted on, which spray and hold. It takes the pane joined on within a block, leaves
  teeth round the frame, and is back after 30 s once nobody's within 20 blocks (2 minutes at most). What's broken is written down by name, so it's put back after a crash or an update too. `tools/lab/glass.py` throws bodies at it,
  and `glass.py fights` counts dodges against the strikes they were for.
- Your own death: the view goes round your body, no red; what did it, and two words to choose from (Get back up, Leave).
- The warning is on the attacker's nameplate: a bold `!` (`!!` for a heavy), the plate edged gold or red,
  flashing once it's in the counter's window. Out of view: large outlined chevrons at the screen's edge,
  sized to the screen.

## Two blows met (`Fighting.clash`, client `Clashes`)
- Both go on to one point between the two bodies and are pressed there for 7 to 13 ticks: fist, foot or weapon, whatever each was throwing (`KataNet.CLASH_WITH` says what).
  Only then are they thrown apart, or one of them sent back. Two weapons cross at that point and grind.
- To look at: `/kata clash meet A B taijutsu:straight taijutsu:roundhouse` (each one's move).

## Clash battles (`Duel`, client `Duels`)

Where a player's in it, two lights that meet come to a battle 15 times in 100 (20 from the second in a row), two heavies always (CHG-196).
Two heavies that meet lock the two of them up (always with a player in it, now and then between NPCs); so may two or more ordinary
clashes in a row with a player in them. Then it's between the two: nobody else can touch either.
- A **round** is three blows. One throws, the other gets out of the way. Each blow has a way it goes, one of the movement keys, the same
  key for both: forward is high (ducked under), left and right go to the thrower's left and right (slipped away from), back is low
  (hopped back off). All three are shown from the start of the round; the next one has an edge closing in on it. One press a blow. A blow goes
  as soon as both have pressed, so the quicker you are the quicker the battle; one pressed while the last is still landing is kept for the next.
- They're at it the whole time: shoving and driving each other about in the lock, then hand against hand (a reach knocked aside, a grab turned,
  a shoulder in) till one of them goes for it, turning round each other as they do.
- Pressed right and dodged wrong, it lands. Both right, it goes past. Thrown wrong, it's caught on the
  guard. Every blow goes dead on at where they stand; they're only out of it at the last moment.
- **Won** by whoever has all three when the other missed at least two: a last punch or kick that sends them flying, or with a
  weapon in the hands, the weapon. Anything else is a stalemate: the sides change over and the next round's quicker (`Duel.PACE`, ticks a blow).
- From the sixth round being the better of the two at all is enough; after nine, or two rounds with nothing right from either, they
  shove off each other. The same two can't lock up again for 14 seconds.
- An NPC gets a blow right 60% of the time and 7.5% more for each step of skill, less as it quickens.
- With a weapon the blows are the weapon's own (`"clash"` in its moves file: high, left, low, right, and the one that wins it).
- To look at: `/kata clash <who> <whom>`, `/kata clash goes first|second|nobody|any`.

## What's carried (`Kit.CARRY`, `Arms`, `Worn`, `Wheel`)
- **Drawing** (`Worn.Way`): the hand goes to where it's worn, takes the grip, and has it from there on: slid clear along its own length,
  then swung round, a long one outside the arm. Put back the same way. One for another: the first's seen back where it goes, then the next comes out. What's asked for is said outright (`Kit.DRAW`: this one out, or nothing), so quick swaps can't end up the wrong way round. Sat meditating, it lies across the knees.
- **Never through the one holding it** (`ArmsForm.clear`): a weapon whose line would go through the body or head is brought round the near side.
- **Long ones are walked with** (`Cane`; stance "staff": the staff, the spears): the foot of it comes down with the left foot, stays on that spot while they go by it, and is swung on to the next. The walk's the same one. The hand keeps one place on it, and the arm gives with it. Up steps and slopes it's put down on whatever's there; stood still it's drawn in beside them.
- **Nothing long goes through the floor** (`Cane.clear`): any other weapon carried low is tipped up as far as it has to be. How far each reaches is measured from its model.
- **Found** (`Finds`, kata): each in every sort of place it belongs to (`"found"`), where somebody would leave it: a rack, a bench, by a bed. `/kata finds` says where.
- Four things, ready to hand: healing (up), a weapon (right), an extra (down), a tool (left). They're filled in the menu, and there are no quick slots. The cross of them is always at the bottom left.
- **Tab held**: the wheel. The mouse is pushed towards one, Tab's let go, and it's out. Pushed towards what's already out, it's put away. The middle is neutral: let go there and nothing changes. **Tab tapped**: the list of who's on, and tapped again, away.
- **X**, the moment it's pressed: the last one chosen comes out (the weapon, if that place is empty), or what's out goes back. **X held**: whatever heals comes out.
- **Healing**: out, then either mouse button held, in a fight as well (blows don't stop it, being knocked down does). One press, one bandage; on somebody who isn't hurt it's wound all the same and not used up. A bandage goes round what's worst hurt, stood still (down on a knee for a leg) or on the move at three quarters of the pace. One press carries it right through by itself (CHG-198: a click used to start it and stop it again); put away, or knocked about, and it's not done. It stays on them a minute and a half. The wrap and its bar start the moment you press, on your own screen, and go by the clock: a slow server or a long way to it doesn't hold them up (CHG-196).
- Everything comes out from where it's worn, by its category: over the shoulder, across from the hip, from behind the belt, out of a pocket. What's worn shows, and what's out is shown to everybody.
- With a weapon out it's the weapon you fight with, not your deck: see below.
- Nothing comes out while hanging, sat down or knocked flat.

## Weapon moves (`WeaponMoves`, `ArmsForm`)
- **Every weapon has a whole set of its own**, and nothing else is thrown while it's out: a front right string and a front left one (three lights and a held heavy each), three in the air, one off a run, a launcher, a guard, a stance and two finishers (a long one and a quick one). Your deck is untouched, and back when the weapon's put away.
- Only the two front stances: nobody turns their back with a weapon up.
- The sets: **Kenjutsu** (blades), **Batter up** (bats), **Oni's club** (big two-handers), **Long staff**, **Iron hands** (knuckles), **Loose links** (chains). Each kind of weapon says which it fights with (`moves`).
- **The long staff spins**: wheels down both sides of the body, whirls overhead and round the waist, goes from hand to hand, and every blow comes out of a turn and lands dead ahead. One blow's turn runs on into the next.
- **How a swing's timed** (`FinishForm.value`, with the contact): loaded, and never frozen there; then from the ground up, feet, hips and chest a few hundredths of a second ahead of the hands; the weapon is at its fastest as it lands, follows through, is caught, and comes back to the stance. Write the keys so nothing slows into the contact.
- NPCs with a weapon fight with the same sets, stance and finishers.
- **The stance** is stood in still; walking, the legs are the walk's and the top of the body keeps the weapon up. Hands are solved onto the grip and the weapon lies where the pose points it, so they can't come apart.
- One pose always runs into the next from where the body has got to: no jump between a strike and the one after it.
- The menu's deck has a **WEAPONS** page showing every set. It's to look at: weapon moves can't be swapped or mixed.
- The files are `kata_core/weapon_moves/*.json`; `tools/weapons/look.py` draws them as stick figures without the game.

## Weapons change hands (`Disarm`)
- **Found**, never sold and never made. One picked up (F) goes straight to the weapon's place if that's empty.
- **Kept till they're killed.** Then every weapon they had falls where they did, for whoever's there first, them included if they're back in time (five minutes). `/gamerule kataLoseWeapons`.
- **A perfect block** on a blow with a weapon gets it out of their hand: always if the blow was heavy, every other time if it was light. Bare-handed, you have it now; with one out yourself, it's knocked away. NPCs manage it a third as often.
- **A charged heavy on the arm** knocks it out of their hand, and two times in five so does putting them down.
- **In a hold, X**: wrenched off them once their grip's under half (or they're limp). Before that every pull wears them down a bit.
- NPCs carry them too (a third of those who wait in alleys, some of the crews), worn till the fight starts, and lose them the same ways.

## Punching bags (`Bag`)
- One is struck, locked on to and swung like anybody, and never goes down. With several about, or people by, a blow is for whichever is looked at.
