# Kizuna: the map, measured

What's where in the town, how wide it is and how you get up it. The builder (`Town`, `TownWorks`, `TownCity`, `TownWays`) follows this; change one, change the other. `python tools/lab/survey.py <town world>` reads a built town and measures it again.

## The measures

| | Blocks | Why |
|---|---|---|
| A block and its street | 124 | 99 of ground, 25 of street |
| A street | 25 across | A pavement of 6, 13 of road, a pavement of 6 |
| A pavement | 6 | Four clear next to the buildings, nothing on them, ever; one strip for trees, lamps, poles and benches; the kerb |
| A crossing | 4 wide | It carries straight on from the clear part of the pavement |
| A lane between buildings | 7 to 8 in the old centre, 10 to 11 downtown | Room for a fight; in the alleys something across it every fifteen or so: over, up or under, never round |
| The shopping arcade | 14 wide | Down the middle of the old centre |
| Between shops, between houses | 7, 9 | You can walk down any of them |
| A lot that keeps its own size | Set back 6 | School, Budokan, works and rail yard: 87 inside a verge or a forecourt |
| A storey | 4 | A wall you can climb in one go |
| A jump left between roofs | 3 to 5, usually 4 | The lanes are too wide to jump, so something's built out over them: planks, a grating, a jetty from each side |
| A ground to fight on | 15 across, at the least | The Budokan's mat is 18 |
| A footbridge | Deck 5 up, 3 wide | A truck goes under; two pass on it |

The old centre is drawn on a plan with lanes of 4 and 5 (offsets 0 to 86) and spread out as it's built: `TownCity.x()` and `z()` say where a place on the plan really is.

## Room, block by block

The biggest clear circle on the ground in each, measured with four blocks of headroom.

| Block | Ground to fight on | Across |
|---|---|---|
| Downtown | The round court, south-west corner | 20 |
| Old centre | The shopping arcade (its whole length), and each crossing | 13 to 15, 25 at a crossing |
| Ishikawa Logistics | The yard, south | 29 |
| Kizuna Academy | The courtyard; the front garden | 35, 27 |
| Sports field | The pitch | 47 |
| Onoda Steelworks | The east yard | 18 |
| The Budokan | The mat inside; the forecourt round it | 18, 16 |
| Shops | The park's south-east lawn | 27 |
| Rail yard | The north-east yard | 34 |
| The five neighbourhoods | The lane behind the houses, all along it | 19 |
| Hana | The lane behind the flats | 17 |

Up top: the Budokan's roof is 65 clear, the garage's 20, the school's wings 13, and every other roof in the old centre is left empty (11 to 12). Nothing's put on those.

## Up from the street

| Way | Where | Up to |
|---|---|---|
| Stairs in the back of a building | Most of the old centre: in at the back door | Its roof |
| Staff door, plant room, ladder shaft | West side, north end, of Kizuna Tower and each tower downtown | A hut on the roof; off the ladder at any floor |
| Caged ladder | Budokan (2), Ishikawa, Onoda, the rail sheds (2), the gym, the school's west wing, the garage | The roof |
| Pipes, air conditioners, sills | Old centre, houses, towers | The roof |
| Footbridges | Fourteen, over every main street | Over the traffic, no need to touch the road |

## The building site

Downtown's south-east corner: Nakamura Construction's, ten levels, and the Kaze Runners' own ground.

1. **The stairs.** Bare concrete, to level 5. Anyone can.
2. **The scaffold.** West side, to level 7. In and out of the floors on the way.
3. **The hoist shaft.** The whole height: a ladder, or the chain down the middle.
4. **The steel.** From level 5: ladders between the beams, boards over the gaps, a chain slung near the top.

From level 5 a half-built steel bridge crosses to the old centre's roofs, a chain hanging where the middle's missing. The crane's jib reaches over the same street.

## Roof to roof, across the map

Building site, over the steel bridge, the old centre's west half, the beam and chains over the middle street, its east half, the loading hoist, Ishikawa's roof. And from the old centre, over the gantry, to the school.

Measured: 420 level roofs of thirty blocks or more; 386 have another within a jump, 324 have two or more ways on. The ones that don't are mostly the footbridges' decks (their stairs are the way on), a few low roofs in the works yards, and the glass over the old centre's west arcade, which is dropped onto and climbed out of.
