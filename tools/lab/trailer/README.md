# Trailers

Films Kata from replays, cuts it and puts words, impact frames and sound on it. One text file is one video. Everything runs in the lab client: your
own game and recordings aren't touched. Nothing to install (Windows does the last step).

1. **See what's on a replay:** `python tape.py replay.mcpr` lists its best stretches; `python tape.py replay.mcpr 1500-1560` lists each blow in one.
2. **Or stage it:** `python stage.py example_scenes.txt` puts people where you say, has them do what you say, and records it.
3. **Write the shots:** copy `example_shots.txt`. A line is a shot: when, how long, which camera move, and whatever you want different.
4. **Look:** `python trailer.py shots.txt draft`: small and quick (about 2 minutes for 30 seconds of video), with every shot in `shots_work/sheet.jpg`.
5. **Finish:** `python trailer.py shots.txt`: full size, `shots.mp4`. Only shots whose line changed are filmed again.

The moves, keys and lines are at the top of `trailer.py` and `stage.py`. The ones that do the most:

| For | Put |
|---|---|
| a close-up | `lens=30 far=3 aim=1.5` |
| something huge | `low far=4 lens=65` |
| slow motion as it lands | `slow=.3@.6-1.0` (between those seconds of the shot) |
| impact frames elsewhere, or none | `impact=.8` / `impact=0` |
| sunset, noon, midnight | `replay x.mcpr time=12400` / `6000` / `18000` (11300: warm, and no shadows jumping as they do later) |
| who's in a staged scene | `actor Ren 0 0 0 bomber red spiky` (the words are in `stage.py`) |
| the tune made for it | `beat 8.8`: strolls to that second, then goes. A beat is .4 s: cut and land blows on those |
| no sound at all (a song goes on when it's posted) | `music none` |
| somebody flying through the picture | `throw` in `stage.py`: starts in the air out of sight, gone before he lands. He's seen about .2 s after the time written: set `slow=` by that |
| somebody's own made character | `actor Ren 0 0 0 as=me.json` (the json a replay keeps of them), `world kata_core:tutorial` for another world |
| the knockout out of the eyes of whoever's under | `eyes.py` (its top says how); the client has to be fresh for each pass |
| your own song | `music song.mp3 12` (from its 12th second) |

A fight arranged blow by blow, with no text, is in `example_street.txt` (the scene) and `example_street_shots.txt` (the cut). For shaders: `LAB_SHADERS=<pack>.zip`, the pack being in `kata-lab/LabA/shaderpacks`.
`stage.py` says which blows came to nothing: right for the ones that were guarded, dodged or met, wrong for any other.

Recordings from before Dec 31 2026 (CHG-169) never kept the recorder's own strikes: `mend=1` puts likely ones back, worked out from what they hit.
Only use music you have the rights to.
