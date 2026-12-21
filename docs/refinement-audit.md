# SKUPPS JUMP ! pre-push review

This review covers the changes between the v0.2.5 and v0.2.6 playtests. The report's roadmap places the larger redesign across several versions. Signal Tower serves as the first playable example for the new art, onboarding, and layered audio.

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

## Controller, frequency map, and campaign pass

- The Windows launcher includes an optional Java 22 XInput adapter. Keyboard input remains available. The pad has stick dead zones, no fresh presses on reconnect until the pad goes neutral, and a pause if an active controller disappears mid-run. [Microsoft XInput documentation](https://learn.microsoft.com/en-us/windows/win32/api/xinput/nf-xinput-xinputgetstate)
- The Frequency Map shows all eleven stations with locked and open states. Legacy campaign saves establish the initial unlock point, and reaching new stations extends the unlock history. Practice has separate time and score records. It never writes a campaign checkpoint.
- Hazard messages identify what hit Skupps, including separate Kilohertz contact, fire, and landing-wave messages. The boss keeps its bridge-switch objective and existing timing.

| Station | Changes |
| --- | --- |
| Signal Tower | Safe first chip, movement prompts, radio circuits, and chip-driven percussion, bass, and melody |
| Relay Works | A lower-deck shortcut to the middle deck and separate upper and lower route markers |
| Steam Shaft | Vent gauges show idle, warning, and active states |
| Static Yard | A longer first crack timer and a meter that drains before a cracked deck drops |
| Echo Core | Chip-driven waveform arcs and a second layered music prototype |
| Dead Air | The laser rack shows pickup state and the HUD reminds players which fire control they are using |
| Signal Press | Crusher warning and fully raised indicators show a safe crossing window |
| Ember Relay | A first chip outside the opening ember zone and optional drifting ash |
| Carrier Bay | Dock lamps show when shuttles are aligned with each dock |
| Antenna Keep | A chip bank shows progress through the final collection challenge |
| Antenna Roost | Phase hints, hit explanations, and boss practice from the map after unlocking it |

## Remaining work from the report

| Area | Evidence from this pass | Work to verify |
| --- | --- | --- |
| Character and presentation | Larger gameplay sprite, idle and landing poses, recoil, and a new Signal Tower art pass | Review the silhouette in every level, then refine turns, climbing frames, and victory animation |
| Menu and HUD | Frequency Map, controller navigation, contextual prompts, and separate audio settings | Larger text mode and extras |
| Progress and practice | Persistent unlocks, stage practice, score and time records, and boss practice | Secrets and rankings after the campaign is balanced |
| Level design | Every level received a route, pacing, or readability pass | Independent playtests to judge difficulty and decide which layouts need a wider redesign |
| Kilohertz | Phase and hit messages, boss practice, and replay coverage for the bridge fight | Playtest decisions on changing attack phases or timing |
| Music and sound | Effects and chip-driven prototype tracks for Signal Tower and Echo Core | Finish the soundtrack with SKUPPA's tracks and listen on real hardware |
| Accessibility | Remapping, XInput controls verified with a physical controller, independent volume, and Reduced Motion | Larger text, assist settings, and feedback from players who use them |
| Technical structure | Gameplay events feed a separate effects renderer and audio mixer. Save recovery has a repeatable check. | Frame timing on different PCs, actual Windows fullscreen testing, and further renderer or level-data separation as those features grow |

## Verification

The deterministic replay clears all ten stages, then pulls the bridge switch and reaches Game Clear. It also checks moving-platform carry, ember damage, cutscene transitions, boss deflection, boss checkpoint loading, and ending controls. Automated checks also cover the Relay Works shortcut, the first cracked deck, the safer Ember Relay pickup, XInput binding logic, controller reconnection, map unlocks, practice records, and save isolation.

A physical controller playtest in the Windows build verified Frequency Map navigation and Antenna Roost practice. The laser fired and Kilohertz deflected it. Pressing Y at the switch dropped the bridge and recorded the clear on the map. Unplugging paused play, and a fresh A press resumed after reconnecting. The playtest used a separate profile with all stations unlocked, and practice left its campaign checkpoint intact.

Run the standalone save, audio, and input checks from PowerShell with a JDK and a local game build. Set `$gameJar` to the `app/jump-man.jar` file inside that build.

```powershell
$checks = Join-Path ([IO.Path]::GetTempPath()) ('skupps-checks-' + [guid]::NewGuid())
javac --release 21 -cp $gameJar -d $checks src/test/java/jumpman/RefinementChecks.java src/test/java/jumpman/FrequencyChecks.java
java '-Djava.awt.headless=true' -cp "$checks;$gameJar" jumpman.RefinementChecks
java '--enable-native-access=ALL-UNNAMED' '-Djava.awt.headless=true' -cp "$checks;$gameJar" jumpman.FrequencyChecks --xinput
```
