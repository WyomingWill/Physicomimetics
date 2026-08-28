# Physicomimetics (Android)

Kotlin, View-based Android app (package `com.example.combinedsimulations`) hosting a suite
of swarm-robotics / artificial-physics simulations, most of them ported from William
Spears' NetLogo teaching models (see *Physicomimetics: Physics-Based Swarm Intelligence*).
No Compose in this app — everything is `android.view.View` subclasses drawing on a
`Canvas`, wired up from `AppCompatActivity`s with plain XML layouts.

## The 10 simulations, in menu order

| Menu name | Package | Origin |
|---|---|---|
| Split Newtonian Formations | `newtonian/` | pre-existing, circularly symmetric split-Newtonian force law + goal + obstacles |
| Lennard-Jones Formations | `particle/` | pre-existing, genuine Lennard-Jones force law (`lennardJonesConstant` field) + obstacles |
| Uniform Coverage | `coverage/` | pre-existing |
| Kinetic Theory (Couette Flow) | `kinetic/` | pre-existing |
| Bioluminescence | `dinos/` | pre-existing, dinoflagellate/drone chemical-trail model |
| Artificial Physics Optimization | `apo/` | pre-existing |
| Perfect Lattice Formations | `perfect/` | pre-existing, extension of Split Newtonian; center-of-mass **trail** (red dots) is its core visualization — do not treat this like the "current center of mass" dot removed elsewhere |
| Chemical Plume Tracing | `fluxotaxis/` | ported from a separate C/GTK research tool (MapGen/PlumeGen/TraceGen), **not** NetLogo. By far the most complex module: Gaussian-puff plume physics, colored-noise wind field, 4 selectable agent algorithms (Fluxotaxis/Chemotaxis/Anemotaxis/Casting — these are algorithm names, not the simulation name, don't rename them) |
| Chain Formations | `chain/` | ported from `formation_chain.nlogo` (uploaded, not stored in repo) |
| Honeycomb Formations | `honeycomb/` | ported from `honeycomb.nlogo` (uploaded, not stored in repo) — see "Honeycomb war story" below, this module went through many rounds of bug fixes and is the best worked example of the NetLogo-porting lessons |

If more NetLogo ports are requested, the `.nlogo` source file needs to be supplied each
time — none of the original NetLogo sources are checked into this repo, only their Kotlin
ports.

## Per-module file pattern

Every module (both pre-existing and newly-ported) follows this structure:

- `<name>/<Name>Simulation.kt` — pure physics/state, no Android dependencies where avoidable
- `<name>/<Name>SimulationView.kt` — `View` subclass, `onSizeChanged` + `onDraw`
- `<name>/<Name>Activity.kt` — `AppCompatActivity`, wires sliders/buttons, tab switching, drives the simulation loop
- `res/layout/activity_<name>.xml` — `TabLayout` (sim-name tab + Info tab), sliders, buttons

New modules should copy this pattern from the most recently added sibling (`chain/` or
`honeycomb/`) rather than the older pre-existing ones, since the newer ones reflect all
the app-wide conventions below from the start.

## App-wide conventions (established iteratively — apply these to any new module)

- **No native ActionBar.** `AppTheme` in `themes.xml` extends `Theme.MaterialComponents.DayNight.NoActionBar`. Each screen's own name lives in its TabLayout's first tab (`android:text`), not a banner. Rename a simulation → update the tab text, the menu button text, *and* `AndroidManifest.xml`'s `android:label` for that activity, all three, plus check the Info tab's own prose for self-references (grep for the old name — cross-references between modules' Info text are easy to miss).
- **No momentum displays.** No `Lmx`/`Lmy`/`Angular momentum` readouts anywhere on screen. Underlying computation can still exist (e.g. `ChainSimulation`/`HoneycombSimulation` compute it faithfully, just never draw it) if a faithful port calls for it — "compute but don't display" is the pattern, confirmed acceptable.
- **"Ticks per Update" slider**, range 1–50, default 1, on every module with a continuous run loop (`apo`, `dinos`, `chain`, `honeycomb`, `fluxotaxis`). Pattern: `repeat(ticksPerUpdate) { simulation.update() }` then `invalidate()`, fixed `delay(16)` — not a variable delay based on desired steps/sec.
- **"Obstacle Size"**, never "Obstacle Force", in any user-facing label (internal field/variable names can stay whatever they were).
- **No red "current center of mass" dot.** `perfect/` is the one exception — its red dots are a historical *trail*, a different feature, deliberately kept and even made denser (10x, then the density-tuning constant) earlier in this project's history.
- **Rendering scale bug — check this on every new `SimulationView`:** if the view has `layout_width="match_parent"` but a *fixed* `layout_height` (typically `260dp`), computing `scale` from width alone (`scaleX = w / worldWidth; scaleY = scaleX`) makes content far taller than the view can show on wide devices. Android clips silently, so the visible slice reads as "stretched horizontally" even though nothing was actually stretched. Fix: `scale = min(w / worldWidth, h / worldHeight)`. This bug was found and fixed in `newtonian`, `particle`, `perfect`, `chain`, `honeycomb` — check any new module against it too. `kinetic/` deliberately does something different (a wide Couette-flow corridor, walls hardcoded to span full canvas width) — don't "fix" that one without understanding it first.
- **XML comments must never contain `--`.** This has caused parse failures multiple times in this project. Always run a full XML parse (`xml.etree.ElementTree`) over every touched `.xml` file, not just a `grep`-based heuristic, as the last step before delivering.
- Theme styling (teal buttons, cyan sliders) is applied **once**, app-wide, via `AppTheme`. Don't add per-widget `android:backgroundTint`/`app:thumbColor`/etc. overrides on new sliders/buttons — the theme already supplies them; duplicating is dead weight.

## NetLogo porting methodology (read this before porting any new `.nlogo` file)

Honeycomb Formations is the fullest worked example of everything below — its
`HoneycombSimulation.kt` comments show the pattern in practice, and the conversation
history for that module is the reference for *why* each rule exists, not just what it is.

1. **`turtles-own` variables are real per-agent fields, not procedure-local temporaries.**
   Even variables that look like they're always freshly computed before use (`deltax`,
   `r`, `F`, `view`...) should be ported as actual mutable fields on the particle class,
   matching the `turtles-own [...]` declaration name-for-name. This turned out to matter
   in Honeycomb even where the values were behaviorally provably equivalent as local
   variables — the fix that actually mattered (agent iteration order, see #3) was only
   found *after* doing this literal restructuring, and getting full structural fidelity
   in place first is what made it possible to isolate the real bug.

2. **Don't "clean up" or "match a sibling module's convention" when porting.** If NetLogo
   reassigns one variable (`set r (r / sqrt 2)`) and reuses that same reassigned value for
   everything downstream (threshold check, force magnitude, force direction alike), port
   it as one variable. Introducing a separate "true distance vs. rescaled distance" split
   because a *different* module's Kotlin port does it that way is a real deviation, not a
   harmless equivalent rewrite — this exact mistake cost several debugging rounds on
   Honeycomb before being corrected.

3. **NetLogo's `ask` iterates agents in random order every call, and `[who] of other X`
   doesn't guarantee a fixed order either.** A Kotlin port that iterates a `List` in fixed
   insertion order every tick will produce a systematic structural bias — e.g. in
   Honeycomb, the same specific neighbor pairs always landing on the same side of a
   mode-switching counter, instead of that split fairly averaging across different
   neighbors over time. Measured effect: fixed order let particles drift by an average of
   ~20 world units even long after "settling" (genuine wandering); shuffling both the
   outer agent-processing order *and* each agent's neighbor list, every tick, cut that to
   ~8 units (real stability). **Shuffle both loops, every tick, by default** when porting
   any NetLogo model with an `ask`-driven update loop.

4. **NetLogo's `atan a b` primitive is not `atan2(a, b)`.** It reports a compass bearing
   (0 = north/+y, clockwise-positive), not a standard mathematical angle. Conversion:
   `netlogoAtan(a, b) = (90 - toDegrees(atan2(b, a)) + 360) % 360`. Verify against known
   reference points (`atan 0 1 = 0`, `atan 1 0 = 90`, etc.) before trusting it in a larger
   force-law port.

5. **Read the model's own NetLogo Info tab first** (`WHAT IS IT?` / `HOW IT WORKS` /
   `HOW TO USE IT` / etc.) and adapt it for the app's Info tab rather than writing
   documentation from scratch — the original author's own explanation of *why* a model
   behaves the way it does (e.g. Honeycomb's note on deliberately breaking Newton's third
   law, or Chain's note on why linear momentum isn't conserved) is better than anything
   written without that context.

6. **Verify numerically before writing Kotlin**, every time, for: trig-primitive
   conversions, force laws, oscillating/mode-switching mechanics, convergence/settling
   behavior. A standalone Python replica of the exact NetLogo logic, run for a realistic
   number of ticks at the model's actual default particle count (not a small count chosen
   for fast iteration — Honeycomb's default of 201 particles turned out to matter
   specifically because of how a counter cycle length related to neighbor count), is
   cheap and catches real bugs before they reach the device. When a fix is requested based
   on how the on-device app actually looks/behaves, trust that report over any aggregate
   statistic (angular histograms, distance curves) that seems to say otherwise — several
   rounds of this project involved aggregate metrics not reliably predicting what was
   actually wrong.

## Verification checklist (every round of changes, before packaging)

1. Full-project XML parse: iterate every `.xml` under `app/src/main` through
   `xml.etree.ElementTree`, not a `grep`-based heuristic — this is what actually catches
   the `--`-in-comments mistake.
2. Comment-aware Kotlin brace/paren balance check on every touched `.kt` file (strip
   `/* */` block comments and `//` line comments first with regex, *then* count — raw
   counting gives false positives from parens/braces inside prose comments).
3. Cross-check every `R.id.*` reference in each touched `Activity.kt` against its layout
   XML, both directions (referenced-in-Kotlin-but-missing-from-XML, and vice versa).
4. For any new/changed `Slider`, check `valueFrom`/`valueTo`/`value`/`stepSize` are
   mutually consistent (`(valueTo - valueFrom) / stepSize` is a whole number, and
   `(value - valueFrom) / stepSize` is too) — Material Slider throws at runtime otherwise.
5. Package as a single `Physicomimetics.zip` from the repo root, excluding `.git/`,
   `app/build/`, `*.iml`, `.idea/`, via `present_files` — unless the person has asked for
   individual changed files instead of a zip (they have, at points, preferred this for
   token efficiency when they already have the project locally).
