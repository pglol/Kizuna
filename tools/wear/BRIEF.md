# Brief: characters, clothes, and the opening (CHG-197)

A Minecraft 1.21.1 Fabric server game: an anime-styled Japanese town where you fight hand to hand. Players make a character who
moves to town with their parents and their dog. Everything must stay inside the world of Minecraft (boxes and pixels), in an anime
style: layered solid hair, sharp uniforms, considered streetwear. Muted, real colours with one or two accents. No logos, no real
brands, no characters, names or outfits from any anime, game or person. No sexual content: teenagers and ordinary people, dressed
properly.

## The clothes format (pure Java, no Minecraft)
`kata-mod/src/main/java/net/pglol/katamod/wear/`. Read `Paint.java` first (areas, layers, where a solid piece goes), then `Box.java`,
`Rail.java`, `Persona.java`, and the samples in `Hairs.java` (windswept, wolf_cut) and `School.java` (gakuran, trousers, skirt, loafers): they
are the floor for quality, not the ceiling.
- See it without the game: `bash tools/wear/look.sh C:/path/OUT.png size=12 hair=wolf_cut,hc=0,skin=5,gakuran,school_trousers,loafers`
  then Read the picture. Views: front, front corner, side, behind, walking. `size=20` or more shows only the head; `blink=2` the eyes shut; `all=hair`, `all=TOP`, `all=street` draw many.
  Look at every single thing you make, from every side, and fix what's wrong: gaps, pieces floating, pieces poking through the face,
  flat shapeless colour, bits that look like noise. Look at it on light and dark skin, and on builds 0 to 3.
- The owner's own words on a first try: "too simple formed, I need 3d clothes, nothing 2d and nothing low detail, I want a lot with
  high quality". So: every garment is BUILT, never just painted on. Cloth is `Paint.shell` round each limb (upper and lower half
  of every arm and leg apart, chest and hips apart, so that it bends), and on top of it the real construction: collars, lapels, hoods,
  plackets, pockets with flaps, cuffs, belts, ties, drawstrings, laces, straps, buckles, seams, chunky soles. The same colours are
  painted on the flat skin under it, which is what's seen from far away and in the joints.
  Silhouette matters most: make loose things loose (shell 0.7 to 1.2 out, taper, a hem that stands away), fitted things close.
- `Box.cloth(rgb, how)` gives clean anime cloth; work over it with rect/px/band for stitching, checks, knit, prints, piping. Patterns
  are crisp and deliberate, never noise. Mark little things `.small()` (they're left out from far off).
- Pieces: a garment 12 to 60, hair 80 to 260.
- Hair is BLOCKY. The owner on smooth curved locks: "way too much smoothness for hair, I still want blockyness with 3d connection but
  just not wildly blocky like trove". So: square columns lined up with the head, joined side by side into one mass, in two or three
  layers that each stand a step further off, their ends cut to different lengths so the edge goes up and down in steps. That's
  `Paint.comb`, with `Paint.top` for the crown and a FEW `Paint.tuft`s to break the outline (see windswept and wolf in Hairs.java: the
  floor, not the ceiling). Don't use `lock` for it (only, sparingly, for a hanging tail). Columns 1 to 2 wide; not one big slab, not
  hundreds of slivers, not loose chips at odd angles. Each style must be told from the others by its outline alone.
- Keep hair off the eyes themselves unless that's the style: a fringe may cross an eye with a tip or two, not cover both.
- One world: it all has to look as if Minecraft had made it. The owner on the first eyes: "a bit too round and away from minecraft's
  universe, make sure to keep the consistency and hold variants for alternatives for all stuff". So the whole Minecraft pixel (two of
  ours each way) is the unit things are drawn in: big flat square areas, straight edges, few tones; half pixels only for an accent (a
  glint, a stitch, a thin edge). No rounding off, no soft shading, no fine texture. Faces, hair, clothes, shoes and bags must look like
  one set by one hand.
- Variants: of every kind of thing keep two or three real alternatives (another cut, another way of doing the same idea, plainer and
  bolder), each its own id, so the owner can choose and nothing that was liked is lost. Don't replace a thing when asked for another
  take on it: add one beside it.
- Eyes, whatever their kind, keep to one place and size (see Looks2D): nothing else may be drawn there.
- Nothing may stick out far behind the upper back or the right hip: weapons are carried there (swords at the left hip, long
  ones across the back). Long coats and skirts: SKIRT_* limbs below the hips, so that legs never come through when walking.
- Keep to your own file. Helpers you need go in your own file as well.
- ids: lower_case, unique across all files: start them in a way nobody else would (school_, work_, st_, ex_, and so on).

## Ways of working
- Work only inside your own worktree. Never touch C:/Users/dropU/Kizuna itself, C:/Users/dropU/kata-lab, any running game, server or
  Java process, or other people's worktrees. Don't start Minecraft. Don't push.
- Does it compile: `bash tools/wear/compile.sh` (takes turns with the others, a few minutes at most; the clothes files don't need it:
  look.sh compiles them in a second).
- Comments and names in the code: plain British English like the code around it, short, saying what a player sees. Match it.
- Commit to your own branch as you go, and at the end. Commit message: one plain line, then
  `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`.
- Be thorough about the work and economical about everything else: don't read what you don't need, don't write reports or documents.
- Your last message: what there is now (a list of ids), what you couldn't check, anything whoever puts it together must do. Short.
