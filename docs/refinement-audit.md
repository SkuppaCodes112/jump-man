# SKUPPS JUMP ! pre-push review

This review covers the v0.2.5 playtest and the local refinement branch. The report's roadmap places the larger redesign across several versions. Signal Tower serves as the first playable example for the new art, onboarding, and layered audio.

## What changed in the local build

- Short jump taps rise **9.12 pixels**. Holding for four simulation ticks rises **23.16 pixels**. A full held jump reaches **31.20 pixels**, matching v0.2.5. Coyote time, jump buffering, and remapped jump input passed their checks.
- Skupps can jump or move sideways off a ladder, then grab it again in midair. Held climb input cannot immediately undo a ladder jump. A key used inside a menu must be pressed again to trigger gameplay. The regression check binds firing to **Space** and verifies that using it to resume does not fire the laser.
- Existing checkpoints and bindings load in the new build. Saving retains the previous valid checkpoint. A damaged primary file falls back to that copy, and a slot with two unreadable files is labeled damaged. Replacing a damaged slot requires the same confirmation as replacing a playable one.
- Signal Tower gives players a chip before their first patrol. Its background uses radio components and chip-driven signal indicators behind the platforms. The larger gameplay sprite shares the cutscene Skupps's beanie, half-lidded eyes, and shoes. The HUD shows the stage, chips, and lives at the top, then the score and relevant control hints below.
- Landing dust, chip rings, sentry debris, muzzle feedback, an antenna pulse, and level-clear feedback are triggered by gameplay events. Music and sound effects have separate volume settings. Reduced Motion removes optional bobbing, particles, blinking, and ambient meter movement. Hazard timing and gameplay cues remain readable.
- Signal Tower has an original synthesized test mix. The first chip adds percussion, the second adds bass, and the third adds melody. Each layer runs on the same clock, so collecting a chip brings it in without restarting the music. The controls and route are identical at zero volume.

## Movement experiments

The current ground settings reach full running speed in three 60 Hz simulation ticks and stop in two, with **0.80 pixels** of coast. I tested each change below separately against the same full-route replay.

| Candidate | Measured result | Route check |
| --- | --- | --- |
| Ground braking of 0.90 | Stops in three ticks and coasts 1.20 pixels | The route planner could no longer reproduce its safe upper-deck crossing in Carrier Bay |
| Ground acceleration of 0.62 | Reaches full speed in four ticks | The same upper-deck crossing needs a new verified timing |

Both experiments stayed outside the playtest build. The planner results flag a route that needs another timing pass. They do not prove that the level is impossible with either candidate.

## Remaining work from the report

| Area | Evidence from this pass | Work to verify |
| --- | --- | --- |
| Character and presentation | Larger gameplay sprite, idle and landing poses, recoil, and a new Signal Tower art pass | Review the silhouette in every level, then refine turns, climbing frames, and victory animation |
| Menu and HUD | 13.7 FM title detail, simpler HUD, contextual prompts, and separate sound settings | Full radio-themed menu, a larger text option, controller navigation, frequency map, and extras |
| Progress and practice | Existing checkpoints resume, including the Antenna Roost checkpoint | Persistent unlocks and records, level select, and a dedicated boss practice mode |
| Level design | Signal Tower teaches movement before the first patrol. The full route still clears all ten stages. | Independent Signal Tower playtests and layout or pacing passes for the remaining levels |
| Kilohertz | The replay verifies attack warnings, laser deflection, running beneath the leap, the switch, and the ending. | Phase tuning, clearer cause-of-death feedback, and practice-mode balance |
| Music and sound | Synthesized effects and one chip-driven prototype track are playable | Replace or develop the prototype with SKUPPA's tracks, then mix themes across the campaign and listen on real hardware |
| Accessibility | Remapping, independent volume, and Reduced Motion control implemented effects | Gamepad support and disconnect tests, larger text, assist settings, and testing with players who use them |
| Technical structure | Gameplay events feed a separate effects renderer and audio mixer. Save recovery has a repeatable check. | Frame timing on different PCs, actual Windows fullscreen testing, and further renderer or level-data separation as those features grow |

## Verification

The deterministic replay clears all ten stages, then pulls the bridge switch and reaches Game Clear. It also checks moving-platform carry, ember damage, cutscene transitions, boss deflection, boss checkpoint loading, and ending controls. Offscreen render checks cover the title, settings, and Signal Tower. Listening tests, controller hardware, fullscreen transitions, and independent playtests are separate checks still to run.

Run the standalone save, audio, and input checks from PowerShell with a JDK and a local game build. Set `$gameJar` to the `app/jump-man.jar` file inside that build.

```powershell
$checks = Join-Path ([IO.Path]::GetTempPath()) ('skupps-checks-' + [guid]::NewGuid())
javac --release 21 -cp $gameJar -d $checks src/test/java/jumpman/RefinementChecks.java
java '-Djava.awt.headless=true' -cp "$checks;$gameJar" jumpman.RefinementChecks
```
