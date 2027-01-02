# Kizuna: the map, measured

What's where in the town, how wide it is and how you get up it. The town is the one `tools/city` designs, and `Town` lays it by itself (plan 0 0 0 is at -200 63 -250 in the town world). The first town, which the tables down to "Roof to roof" were measured in, has been replaced; a world that had it keeps its files in `kata_core/town_before_10`. `python tools/lab/survey.py <town world>` reads a built town and measures it again.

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
| Pipes, air conditioners, ledges | Old centre, houses, towers | The roof |
| Window sills | Any wall with one window over another (up to five blocks between sills) | The top one, or in at one that's been left open |
| Footbridges | Fourteen, over every main street | Over the traffic, no need to touch the road |

## The buildings

What each is drawn from, and the rules all of them keep.

- **Shop buildings and offices** (old centre): small tiles or plain concrete, glass in one long band a floor or floor to ceiling between piers, and the building's sign end on over the street with a board for everyone upstairs.
- **Flats**: one long balcony a floor with a solid front, a board between next door's and yours, bedding out to air. The big blocks at Hana have their number on both ends.
- **Office towers**: glass, piers and floor lines, a solid strip up the middle of two sides where the lifts are.
- **Houses**: behind a low block wall or a hedge. Old ones have dark boards below, plaster above and a tiled lean-to over a step; new ones have two colours of panel and a balcony. Low tiled roofs, hipped or gabled, half a block up for every block in.
- **Windows** are the same from both ends of a wall in. No single panes on their own. Sides are blank but for one window by the front corner where people live.
- **What stands in a lane stands along one wall**: in stacks of two to four, seven clear between one and the next, and nothing opposite. `tools/city/alleys.py`
  puts it so in every place, and `town.py` (`stack`) in the lanes between. The bars' lanes at Neon Gate are five across (`neon_gate.py`, `WIDER`).
- **Open windows**: about a hundred, with a curtain showing, each with a room behind and a floor to come down on. `tools/city/windows.py` picks them (the same ones every time; `win_*_open` in the kit). Hanging under one, going up is going in (`Parkour.open`).
- **Walls you can run down**: glass and wall in one plane, no sills, a half-block edge at the roof. On an old centre building that's both sides, clear of the back corner (air conditioners, a pipe), and the front unless it has balconies. On a tower it's every side but the way up on the south one and the fire escape. At the school, the second gap in each wing's roof fence, on the courtyard side.

## The building site

Downtown's south-east corner: Nakamura Construction's, ten levels, and the Kaze Runners' own ground.

1. **The stairs.** Bare concrete, to level 5. Anyone can.
2. **The scaffold.** West side, to level 7. In and out of the floors on the way.
3. **The hoist shaft.** The whole height: a ladder, or the chain down the middle.
4. **The steel.** From level 5: ladders between the beams, boards over the gaps, a chain slung near the top.

From level 5 a half-built steel bridge crosses to the old centre's roofs, a chain hanging where the middle's missing. The crane's jib reaches over the same street.

## Roof to roof, across the map

Building site, over the steel bridge, the old centre's west half, the beam and chains over the middle street, its east half, the loading hoist, Ishikawa's roof. And from the old centre, over the gantry, to the school.

Measured: 504 level roofs of thirty blocks or more; 469 have another within a jump, 332 have two or more ways on. The ones that don't are mostly the footbridges' decks (their stairs are the way on), a few low roofs in the works yards, and the glass over the old centre's west arcade, which is dropped onto and climbed out of.

## The town as one map

`tools/city/town.py` holds the list of every place, where it stands and which way it's turned, and makes the rest from that: streets
(25 across), crossings, lamps, hills, the sea, the lanes cars keep to (`city/town_ground.lanes`), and `city/town.map`, which the game builds
with `/kata town x y z`. To move a place, change its line and run it again; it says if two overlap.

`tools/city/roofs.py` then joins the roofs: jumps and climbs that are there already, and where nothing reaches, planks, pipes to swing from,
chains off a gantry, cables, drainpipes and service poles. Every one is within what `plan.MOVES` says a body can do.
Off the edges of the tall buildings it hangs **hooks** too: an arm out from a post (the post stands to one side, so the run-up's clear), a chain and a hook,
about nine blocks from the next, so one swing throws you on to the next along the front and round the corner. `town.py` prints each and the edge it's jumped from.
It says how many roofs all reach one another, and which can't be got up to.

## One piece of ground

`tools/city/town.py` lays the ground between the places as one height map: streets climb on ramp blocks, yards and hills meet
them at the same level, and nothing ends in a square edge. `tools/city/joins.py` looks for pieces that touch nothing (lamps,
wires, vines, rails) and joins them to what they hang from; what it mended is kept in `tools/city/mends/`.
After a design changes: `joins.py mend NAME`, `windows.py`, `alleys.py`, `town.py`, `kit.py`, build, and lay the town again (`/kata town`).

## On the roads

Traffic keeps left along `town_ground.lanes`, up to 11 cars about each player (`/kata traffic cars N`). Cars lie flat on the
road, on slopes too. They're square like the rest of the town (van, small car, saloon, taxi, truck), with a player's own model
at the wheel. Whoever's thrown at one dents it, and the harder it's hit the higher that side's wheels come up. Cars left
standing are real ones as well: `PARKED` in `town.py`.

## What there is, and how it's spread

![How much there is to do, street by street](town_heat.png)

`tools/city/heat.py` weighs every place by what's done there (dojo, fight, parkour, shop, school, home, sight). Every point of
the streets is within 70 blocks of something to do, 39 on average. There are five dojos: the lake's, Kurogane, Shirasagi,
Tengu and Chikurin, each in its own quarter. The thinnest parts are the south-east middle street and the sea side.

## Who's about

`python tools/city/people.py` (after `town.py`) walks the finished town and writes down where people can go: `town_ground.spots`
(pavements, seats, beds, counters, alleys, crews' corners), `town_ground.runs` (ways up from the street and over the roofs) and
`kata_people_more.txt` (314 people with homes and work).

- **Residents** keep their hours: home, school, work, shops, the park. `/kata who`.
- **Passers-by**: up to 34 about each player, 90 in all, fewer late at night; about one in ten is a pair from a crew.
- **People who play like players** (`Rovers`): two dozen by name, five about each player. They run the streets and the roofs, and
  now and then one picks a fight with a player. Fights between people in town are rare: one at a time, nine to eighteen minutes apart.
  `/kata rovers`, and `/kata rovers <name>` sets one on you.
- **Muggers** (`Muggers`): one to three in a few of the 54 alleys (a fifth of them by day, under half after dark). Out on the street
  they leave you be: it's only within 6 blocks of them, mostly they just look, and once you've been come at nobody tries again for 15 minutes
  (9 after dark). Some rush; some stroll out with their hands in their pockets, and it's a fight if you shove them or they shove you. Hurt badly enough, you lose two fifths of your money and
  they run. `/kata muggers`, and `/kata muggers stroll`, `rush` or `rob`. A small gold
  arrowhead over whoever robbed you (at the edge of the screen when they're out of view), yours alone to see; 48 blocks off they've
  got away with it for good.
  They chase as a group and give it up as a group (`Muggers.chase`): when you're down, when all of them are more than 40 blocks off for
  3 seconds, or when none has got near you for 30. Somewhere they can't reach, they wait under it. Then they walk home, take up their places
  and leave everyone be for 2½ minutes. Once any of them is beaten, a new lot has the alley after 6 quiet minutes with nobody by.
- **Who fights** (`People.boy`): boys, no two alike: first to third years (small to big), from families with nothing to families with plenty
  (it shows in the clothes), and good or not (skill 0 to 3, `Dummy.might` for how hard they hit and how much they take). The best have an
  aura they can't keep in. The Lilies and Ishikawa Rina are about, and talk, but don't fight.
- **One on one** (`Solo`; `/kata muggers solo` makes the next lot do it if they can): half the time there's one with an aura among them, he
  wants you for himself. The rest stand round and watch. Beat him and they run; about one time in three one of them stays and has a go.
  Hit the ones watching twice and they're all in it.
- **What they say** (`Spoken`, `client/Subtitles`): over their head when they're within 13 blocks and in view, name and then the line, above
  their bar; at the foot of the screen when they aren't. Nothing behind it but its shadow, each speaker in a soft colour of their own, up for as
  long as it takes to read. Chat (`client/ChatOnly`) is only what players say, what commands answer, and who's come or gone (a mark and "just got into town" / "headed home", in place of the yellow line); whatever else would have gone there is
  in the log as `[not chat]`.
  The lettering's `client/Letters` (Nunito, drawn to one sheet with its shadow by `tools/font/letters.py`): a little under the usual text's size, two lines at the most.
- **Nobody disappears in front of you** (`Walks.mayGo`, the one rule for taking anybody out of the town): never in a fight or within
  10 seconds of one, never within 32 blocks, never where a player has a clear line to them, whichever way they're looking.
- **An ally** (`/kata ally`; `Dummy.keepUp`): beside you and a little ahead, where you can see them, at whatever pace you go; if you
  stand with them out of sight they step round into view. Close behind where there's no room abreast; put back just behind you if lost.
- **Your own way, move for move** (`Trail`, `Dummy.copy`): every player's last minute is kept. Where you climbed, vaulted, flipped or ran a
  wall, an ally goes to the same spot and does just that, in your own animation (`StandIn`). Where there's no following, they wait below.
- **Friends and parties** (`Party`): adds go both ways, kept with the world (`kata_friends.json`). Up to five to a party; an invite stands two minutes
  (`/party add|remove|invite|accept|decline|leave|kick|promote`, or the social panel). Nobody in a party can hurt another, nor another's ally, outside of a bout.
  One list, one party, with the launcher: its `party.json` goes up to the server (`Party.Mine`) whenever it changes. Two are friends, or in one party,
  when both their launchers say so (each only speaks for itself), and what's done in the game goes back to it (`party-actions.jsonl`). Joining a friend
  from the launcher (`join`, `party/src/index.js`) is joining their party. Anything played together asks `Party.same` and `Party.mates`: on the mat
  the party's asked along and kept on one side. Each has a colour by the order they joined (`client/PartyView`): a small mark over them, and a name and bar top left that goes while they're in front of you with their own bar showing. A stray blow on an ally is let go; four within six seconds is meant.
- **Vaults and double jumps** (`Footpath.leapt`, `Dummy.clear`): allies, and fighters after you, vault what's up to 1.7 high with room
  beyond, double jump up two blocks or over what's higher, and leap gaps of up to four. Going round costs less if it's close. Townspeople walk.
- **Tall characters** (`TallMixin`, `Stoop`): everybody fits where an ordinary height does, and the tall ones duck under the frame.
- Runners (`Walks.on`) keep going past where the world stands still round the players: they carry a small chunk ticket with them.
- **Money** (`Money`): yen, 1,000 to start with, a balance and never a thing in your bag (any cash item picked up or given goes straight into it). Cash and credits are on a tab at the top right of the menu, whichever part's open (`client/Purse`). `/cash` says what you have; operators have `/cash get AMOUNT` and `/cash give PLAYER AMOUNT`. Whoever's beaten drops what they had; walk over it.

## Characters, hair and clothes

A player can have up to four characters, each with its own look, clothes and story (`Characters`; saved with the world in `kata_characters/`). Until the opening's agreed on, only commands open them: `/kata character new`, `edit`, `wardrobe`, `shop`, `play n`, `remove n`, and `clear` to go back to your own skin.

- **Bodies**: four builds, all a little slimmer than Minecraft's slim one, and a height from a little under a player's own to the tallest of the townspeople.
- **How it's made** (`katamod/wear`, no Minecraft in it): hair and clothes are solid boxes over a skin of twice the usual detail, baked to one small texture each. Square and stepped, never smooth. `tools/wear/BRIEF.md` is how to make more; `tools/wear/look.sh` draws any outfit without starting the game.
- **What there is**: `Hairs` and `Coils` (a hundred cuts, with two-tone dyes in `Dye`), `School`, `Street`, `Town` (work clothes), `Extras` (shoes, bags, hats, glasses). Every main kind comes in more than one cut. Bags sit low or to the side, clear of a weapon on the back.
- **Eyes** are all in the same place and of one size, so a blink or anything drawn over them fits everybody.
- **Where**: new clothes are bought at the racks or the till of Sora Threads in the mall, and changed at any wardrobe.
- **The townspeople** wear the same clothes (`Folk`): for the work they're at, for the evening at home, for the stalls, for the rain. Far off, the small pieces aren't drawn.

## Homes
- Nothing stands close behind the front glass: you come in to a room, not a partition. Kitchens are one unbroken line, every unit the full block wide.
- A home has a front door that's walked through standing (nothing stepped up on in front of it, two clear blocks over it), the best bed in a room of its own with a door, the other beds in another, and the fridge against a wall in the kitchen, out of the way.
- **One home, one family**, by name, on the plate by the door. `tools/city/people.py` has the families (FAMILIES) and writes `city/homes.txt`; `/kata home` lists them, `/kata home hayashi` says who lives there and where the door is. In code: `Residents.family(name)`.

- **The houses** (`tools/city/neighbours.py homes`, furniture in `tools/city/kits/rooms.py`): ceilings four high, one open room downstairs, a stair two wide, two bedrooms of five by seven or more with the middle left clear. Yours has the corner desk, the computer and the headphone stand.
- **Indoors, the camera** (`KataCam`) picks its own place: it looks at what room there is round you and goes where it stands off the walls, up in the corner of a small room, close behind in a passage, back and wide in a hall. It eases from one to the next and never presses against a wall. `-Dkata.cam=true` says in the log what it chose.
- **Who's home** (`Home`): your parents, and the dog. It follows you about the house and the front yard. When you go out it lies about on the front, waits by the gate, or goes in, and it comes to meet you. In a party, everyone has the leader's household.

## The walk (`story/Outing`, `client/story/WalkView`)
- After the box: headphones from the stand in your room, out past the neighbour and over the road, up the lane, and Riku calls you in to the children's park. Riku, Nao, Taiga and Sota have you in the game; Kaito and Mei would rather not. Nothing's taken out of your hands: people wave, nod and turn as you pass, and the view gives a little to have them in it. A party does it together: people wait for the host before anything begins, and the ball goes round to each of you.
- The headphones are the story's, not clothes: what the story has you carrying is `Persona.having`, drawn over what you wear, and never in the wardrobe, the equipment or the bus on the loading screen. They're put away once the walk's over.
- They're there on later days as well. With the headphones on there's music, and the street's quieter (`HeadphonesMixin`). `/kata story walk` starts from the hall (operators).

- It all goes on in the open sand (`Outing.SAND` to `SAND_END`, x 239.5..252.6, z 152.6..161.5 in town coordinates): the octopus is south of it, the frame and the swings west. Nobody's place, and nowhere the ball can be sent, is outside it.

## Welcome Party, the rest of the first evening (`story/Welcome`, `Home.late`)
- Steps 7 to 9 of the first quest. Genji walks in with Doba and Pin to talk to Nao, whom he likes, and asks you for one clean round so she'll notice. Take it (one against one: nobody else's blows count) or turn him down, and then he shows off on Doba and kicks too hard. His teacher, who taught him never to hold back, rings with a job. Nao asks him to stay; he goes. Kaito tells you he used to play there.
- What's remembered: `welcome.end` (1 won, 2 lost, 3 no round), `said.genji.meet`, `.round`, `.stop`, `.teacher`, `said.kaito.genji`. Walk off in the middle and it starts again when you're back. While it goes on the ball's let be (`Outing.rest`): nobody's offered it.
- Then everybody sits down on the sand: what they're to call you (`said.nao.name`, used from then on: `Meeting.call`), and a jacket. Then home for dinner, and the reward. `/kata story step N` goes straight to a step (operators).

## The quest log (J: `client/QuestLog`, `Story.Log`)
- Quests: what there is to do now, and what's done with a stamp on it; what happened so far in the player's own words (`Quest.Step.note`), what's next, what it pays, and whether it's kept on the screen. People: everyone they've met and how they stand with them. In a party it's the host's.

## How people talk
- Short. One slang word to a line at most, many with none. They react and don't explain. Anger gets quieter, threats are calm questions, affection hides in insults and food. Grown-ups use whole sentences and no trend words. Each has a habit or two of their own. The player's a delinquent, and sounds it.

## Talking (`Talk`, `story/Meeting`, `client/SoftTalk`, `client/TalkScreen`)
- Something said to you in passing can be answered in passing: up to four answers, softly in the bottom right, 1 to 4, while you go on walking. They go again if you say nothing. No box, nothing stops.
- The first time you meet somebody, their name and a few words of who they are are over the answers.
- Right-click anybody with a name to stop and talk: their line and your answers to click (or 1 to 4).
- What you answer is kept with the character (`Characters.Sheet.story`): `said.nao.ball` (which answer, -1: none), `with.nao` (how you stand with them), `way.warm`, `way.cool`, `way.bold` (how you've been about it). The story's turns and abilities are to read these.
- **In a party it's the host's story** (`Story.lead`, `Talk.share`): everybody in it sees the host's missions and how far they've got, the host's household, and the same people and ball on the walk. Each player's own story is kept as it was and is there again when they leave. The dream and the car ride are always everybody's own, and it's shared once both have moved in.
- Only the host is asked, and only the host can go up to people and talk (`KataClientApi.talks`): nobody else is even offered it. Party members within 16 blocks see the same answers, and 1 to 4 is what they'd say: their mark and name go beside it for the host (and each other) until it's picked. They can change their mind.

## Running one way and looking another (`Heading`), and vaulting
- At a full run the run has a heading of its own. Steering carves it. Whipping the view round behind you leaves it alone, with the same key down or swapped for the one that now means that way; a fresh key goes its own way at full speed.
- A vault needs the thing squarely in the way (not a shoulder's worth of it) and room past it to come down in (`Parkour.square`, `landing`).

## Weapons to find (`Finds`)
- Twenty-six about the town at a time, and sixteen small things (bandages, a little money); each moves on after 12 to 37 minutes with nobody near, and what's taken is made up for elsewhere. Weapons are each where somebody would leave it, indoors, never on a street: swords in the dojos' racks, staffs by the hall's wall, bats in the school's club stores,
  by a workbench or a bed, knuckles on the desks and tables of those who run the block, a kanabo by a shrine's altar. Long ones lean on the wall or hang in the rack; small ones lie on top of things.
  `tools/city/finds.py` picks the places (`city/town_ground.finds`, 119 of them) from the furniture that's there.
- One that's taken is made up for somewhere else 8 to 16 minutes after (small things 3 to 5). `/kata finds` lists them (operators).

## Hanging things
- An upright chain, rope or vine held only at its top hangs: it moves in the wind, swings when somebody brushes it and goes straight under whoever's on it. One held at both ends stays as it's laid. `Hung.settle` sorts them out as the town is built, and a punching bag's chain is part of the bag.
- What a punching bag hangs on can't be taken hold of (`Span.state` leaves it out, for anything that's an `OnLine`): it still swings with the bag.
- **Swinging** (`Swing`): the longer the chain the faster it goes, up to 0.86 blocks a tick; the legs drive it, so holding forward builds it in two or three goes. Caught near the top, the hands slip down to where there's enough to swing on.
- **Going for one** (`Reach`): in the air the jump's followed ahead (36 ticks), and if it comes within about two and a half blocks of something to hold, the body doesn't go limp, is drawn in to it a little, and the hands go out to where they'll take it. Crouch, or push the other way, and it doesn't.
- **One motion** (`SwingForm`): the reach, the catch, the swing, the let-go and the flight are one body with weight, never a row of poses: each bone is sprung after where it ought to be, the hips first and the shins last. One hand takes the chain, the other comes up after it, and they take turns to lead. The fall a catch stops runs the hands down the chain a little; what a throw adds to the speed comes over five ticks. Jump with no way held is an easy step off, for the roof right beside you.
- **The forest's swinging**: nine crossings made on purpose (`swing` in `forest_arena.py`) and some four hundred vines besides; from the north-west corner to the south side without touching down is about 27 swings.
- **Water round things** (`CityKit.Wet`): hulls, piles, tetrapods and the like have the water right up to them, not a square hole in it. Nothing hollow is on that list: it'd fill up.

## The edges
- The town ends in something on every side: sea, wooded ridge, cliff, the railway going into its tunnel. Outside that it's open sea (`TownLand`), never bare plain.
- Leaves, ferns, grass and vines are all solid (`kits/_foliage.py`). No flat cards anywhere.

## Weather (`Weather`, client `WeatherView`)
- It goes with the game's own: rain, thunder (storm), one wet day in six snow. Dry days have their own: fog or mist some mornings and evenings, a breeze, a golden evening; mist after rain.
- `/kata weather clear|mist|fog|breeze|haze|rain|storm|snow|auto` (op) to look at one.
- **Fog, mist and the haze in rain** fill the air (`shaders/core/fog`, `WeatherView.air`): it builds up with how far off a thing is, in slow banks, lies on the streets, and the higher up you are the more of it there is below you. Needs the depth of what's drawn, so it goes on after a shader pack is done.
- **Sunlight in the air**: the same pass follows the sun through the air, shut out by roofs and trees (a map of shade made from the heights around you), so it comes down between buildings in shafts; each weather has its own amount.
- **Auras light the air** too (`WeatherView.lamp`, from `Aura`): rays around the body, longer when let out, brightest the moment it bursts, then calmer so a fight can still be seen. The four nearest, anywhere, not only in the town.
- Everything near is made of small blocks with lit sides, drawn in the world itself so it's there with shaders on. Leaves come off the trees that are really there, blow along, land and are picked up again.

With shaders on, the weather is drawn after the shader pack has finished (`GameRendererMixin`, `WeatherView.after`), so a pack can't light it its own way. The mist on the ground is flat scraps that thin out to nothing at their edges, not blocks.

## Where the pavement tilts
- `town.py` (`meet`, `slopes`) brings the pavement up or down to a lane's mouth. It's laid in quarter steps; `SlopeView` draws it as one slope from `city/town_slopes.txt`. Never towards water (`LOW`).

## Loading (`BusRide`, `KataBoot`)
- One scene from the first loading frame till you're in the town: a school bus, you on the seat, the ring and bar in the middle, KATA faint at the top.
- It's seen from across the aisle: you, the window behind you, the two sat in front of you and the rows behind. Kids jog through now and then, in at one side of the picture
  and right out at the other. Everybody on it is a made character in uniform; asleep, their eyes are shut and small Zs drift up. Nothing of the game's own is drawn till it's gone
  (`ComingMixin`). `-Dkata.bus.time=true` says in the log what a picture of it costs.
- You're doing one of four things, never the same twice running: eating chips, asleep, little jabs, reading (`-Dkata.bus=0..3` picks one).
- The one on the seat is your own latest character, hair, face and clothes (kept in `config/kizuna/bus_character.json`).
- Esc calls it off (said at the bottom after 3 s). Leaving, calling it off or failing to get in all show the same bus, behind the menu.
