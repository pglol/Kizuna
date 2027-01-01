# Kizuna: the city as a story world

A proposal, not yet agreed. It says what each part of the town is for, how a story runs through it, and how the same story is played alone or with friends. Families, crews and rooms are in `KIZUNA_LORE.md`. Everything here belongs to the server mod (`kata-mod`); Kata Core stays free of it.

## The town, block by block

Sixteen city blocks, four by four, north at the top.

| | West | | | East |
|---|---|---|---|---|
| **North** | Downtown: offices, the parking garage, the building site | Old centre, west half: Kizuna Tower | Old centre, east half: home, over the ramen shop | Ishikawa Logistics: warehouse and yard |
| | Kaze neighbourhood | **Kizuna Academy** | Its sports field | Onoda Steelworks |
| | Tora neighbourhood | **The Budokan** | Shopping streets round the park | Rail yard |
| **South** | Ishi neighbourhood | Kumo neighbourhood | Ryu neighbourhood | Hana neighbourhood |

The school and the Budokan sit in the middle, so every story sets out from there and comes back.

## Whose streets they are

The Runners have their building site back: Nakamura Construction's, downtown's south-east corner (measures and ways up: `KIZUNA_MAP.md`).

| Ground | Crew | What they're like to meet | How you get about there |
|---|---|---|---|
| The building site, and the roofs of the old centre | Kaze Runners | They race you before they fight you | Height, gaps, chains |
| Steelworks, the street beside it | Tetsu | They stand in front of you and hit hard | Catwalks, machines, tight floors |
| Warehouse, rail yard | Sabi | More of them than you saw | Cover, stacked crates, wagons, ways round the back |
| Park, shopping street | The Lilies | They talk first; others do the hitting | In the open, with people watching |

You should know whose ground you're on by who's standing there, and by how it moves, without a sign.

## One story, three ways through each part

Each part gives you a goal and leaves the way to you:

1. **Over it.** The roofs: quick, and seen by few.
2. **Through it.** The street: straight at them, a fight.
3. **Under their noses.** Focus finds what they've left lying about: a way in, something to know, something to use.

All three end in the same place, so nobody misses the story by the way they took. What changes is who respects you and what gets said afterwards.

## How it opens (built)

**The dream.** The first thing a new character knows is a fight: a school yard, sound coming back, two friends either side of them and three across from them. The smallest of the three, **Nishi Yuto**, started it. He was in the group the player used to be in, and looked up to them; the player decided they'd do better without that lot, and left. He thinks that's lame, and it broke the picture he had of them. He's talked two upperclassmen into it, and they're looking forward to it: one cracks his knuckles, the other stretches, and then they come. The fight is where the moves are taught, in slow motion, one at a time. The two friends may put somebody down, and then they're beaten, and sit it out holding their heads. The last one standing is taken down and hit until it all goes black.

**Yuto is the one who's against the player all through the story.** Hurt first and nasty second: he starts things, lets bigger ones finish them, and beaten he's angry, never frightened. He's always the same boy to look at (`story/Rival`).

**Waking up.** In the drive of the new house, on their feet by the van. Mum calls them by their name, the dog runs out and round them, everyone goes in, and there's one box left to carry to the living room. What comes next is still to be decided.

The fight, as it plays: the two friends are no fighters, and both are beaten about six seconds in (the one on the right is gone straight through, not round); the rest is the player's. A tip only slows time once the player is free to do what it says (`Dream.ready`), and nobody is left stuck: the last one down always brings the ending. The ending is one move: a hand on the face, up, the slam, then a right, a left and both fists, and the third wakes them. `/kata story dream lost` shows it the other way about, out of the player's own eyes.

In the code: `Story` and `Quest` (what there is to do, big and small, kept with each character), `Dream`, `Waking`, and their views in `client/story`. To try them: `/kata story dream`, `dream fight`, `dream ending`, `waking`, `stop`, `reset`. Nobody in the town picks a fight with someone while the waking scene is on.

## The first chapter

| | What happens | Where | Is it there yet? |
|---|---|---|---|
| 1 | Late for school, over the roofs | Home to the Academy | **Built** |
| 2 | Kenta shows you round: who's who, whose street is whose | School yard, shopping street | The people are there; the walk isn't |
| 3 | First lesson: bow, fight, lose or win | The Budokan | Mat and bouts are built; no coach |
| 4 | The two of you are jumped. It can't be won, only got out of | Not decided | Fighters and allies are built |
| 5 | Find out who sent them. Three leads, any order | Steelworks, park, roofs | Rooms are built; no leads |
| 6 | Go back for them, your way | That crew's ground | Not built |
| 7 | The first tournament, and who turns up to watch | The Budokan | Bouts are built; no crowd |

## Alone or with friends

- A mission belongs to whoever starts it. Friends nearby join by going along; nothing to set up.
- Alone, the side character fights next to you. With friends, they take that place, and more come at you.
- Anyone in a mission sees the same waypoint in Focus. Someone who isn't, sees nothing of it.
- Your own story only moves when you play the part yourself. Helping a friend pays, but skips nothing of yours.
- Go down and a friend can pick you up. Everyone down: back to the last safe place, not the start.

## What Focus is for in the town

| | What it shows | Now |
|---|---|---|
| 物語 Story | Where you're wanted, from any distance | Works on the roof run |
| 形見 Keepsake | One thing of each family's, eight in all, out in the open and seen only in Focus | Works |
| 道場 Dojo | The Budokan, when nothing else wants you | Works |
| 生徒 先生 店 不良 People | Who they are, when you look at them | Works |
| 手がかり Clue | What a mission needs found, in the room it's in | Proposed |
| 催し Event | A bout or a race about to start | Proposed |

Through walls you feel people, up to a distance and strong ones from further, and the way you're wanted. Things only show in the room you're in.

## The order to build it in

1. **A small mission runner:** steps, talk, win, lose, try again, friends along.
2. **Being jumped** (4). It proves the runner, the side character and the fights at once.
3. **Kenta's walk** (2) and **the coach** (3), which lead into it.
4. **The three leads** (5): one roof, one fight, one search, so each way of playing gets a turn.
5. **The city itself,** a block at a time in the order the missions need them, starting with the ground of whichever crew jumps you.

## To be decided

- Who the side character is. Kenta is the obvious one: already a friend, and already the voice on the roof run.
- Which crew jumps you first, and where. Sabi by the rail yard fits: the school yard already talks about someone being jumped there.
