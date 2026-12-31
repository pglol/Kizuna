# Handoff: live animation tracking (continue locally)

You are continuing work from a cloud session on this repo (branch `claude/minecraft-aot-map-uucuom`).
Read this first, then act.

## Projects in this repo
- `kata-core/` – Kata Core (`net.pglol.kata`, mod id `kata_core`): bodies, IK animation, combat, parkour.
- `kata-mod/` – Kata server game (`net.pglol.katamod`): town, tournament, `/tutorial` training world.
- `rpg-mod/` – Paradis AoT server (`com.pglol.aotrpg`).
- Build: CI workflow `.github/workflows/rpg-mod.yml` builds all mods on push and puts jars in `dist/`.
  Locally: `./gradlew build` inside each mod folder (Java 21). Install the built jars into the game's `mods/`.

## What we're doing now: the two-tier tracking + fixing animation snaps
Tier 1 (in-engine guardrails) is not built yet. Tier 2 (telemetry) is built:

- `kata-core/src/main/java/net/pglol/kata/client/Telemetry.java` (CHG-001, CHG-002).
- In game: `/ktrace` (everyone within 24 blocks), `/ktrace me`, `/ktrace mark <text>`, `/ktrace` again to stop.
- Files in the **game folder** under `kata_trace/`:
  - `trace_<stamp>.jsonl` – one line per body per frame: bones (euler `e`, quaternion `q`, `dot` with last
    frame, `turn` deg, `w` deg/s), root `offset`, 15 `joints`, every IK solve (`limb`, `to`, `pole`, `asked`,
    `reach`, `bend`, `clamped`), move id + seconds in, parkour mode/kind/progress, pos, vel, ground.
  - `anomalies_<stamp>.log` – flushed instantly: `SPIN_SNAP` (>90° in a frame), `SPIKE` (>2200°/s),
    `EULER_WRAP` (euler jumped >180° while real turn <60° – suspected cause of spinning-kick snaps),
    `HINGE` (elbow/knee out of range), `IK_CLAMP`, `MARK`.
  - `live.json` – rewritten every 0.5 s: tracked bodies' state, anomaly counts, last 30 anomalies.
  - `command` – write `start` | `start me` | `stop` | `mark <text>`; result appears in `command.reply`.
  - A trace stops itself at 100 MB or 10 minutes and only the newest two are kept (CHG-168). Nothing starts one by itself.

## Your job in this local session
1. Find the Kata game folder (the one with `mods/`, `logs/`, `kata_hits.log`). Write `start` to `kata_trace/command` once they're in a world.
2. While the user plays, watch `kata_trace/live.json` and tail `anomalies_*.log`; tell them in real time what
   snapped, on which move, at what moment. Write `mark …` to `kata_trace/command` when they describe something.
3. Diagnose from the trace, then fix.

## Suspected cause (verify with the trace first)
`Fight.tipAboutWaist` (kata-core client/Fight.java) turns the root by a quaternion but stores it back as ZYX
Euler each frame (`getEulerAnglesZYX`), and poses blend Euler angles (`Pose.lerp`) with no shortest-path check.
Past ±90° pitch the Euler set flips → spinning kicks snap. Fix direction (agreed): quaternions + shortest-path
slerp for blending; elbow poles in the chest's local frame, knee poles in the pelvis's.

## Mandatory protocol (the user insists)
- Before every change: restore point – `git tag backup_YYYYMMDD_HHMM_<feature>`.
- One subsystem per change; one commit per change.
- Commit message header: `CHG-00N`, TARGET_FILES, HYPOTHESIS, VERIFICATION_METRIC, ROLLBACK (exact command).
  Next ID is CHG-003.
- Targeted diffs only; never rewrite unrelated working reactive code.
- Push only to `claude/minecraft-aot-map-uucuom`. No PRs unless asked. Never put model names in commits.
- Commit trailer: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`

## Style of the codebase
Comments describe what the body does in plain words. Keys in use: V X G F R K O Alt Caps J Q M Y N Z C B H.
