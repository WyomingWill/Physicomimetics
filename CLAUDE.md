# Physicomimetics (Android)

Kotlin, View-based Android app (Kotlin package/namespace `com.example.combinedsimulations`;
Play Store applicationId `com.wyomingwill.physicomimetics`) hosting a suite
of swarm-robotics / artificial-physics simulations, most of them ported from William
Spears' NetLogo teaching models (see *Physicomimetics: Physics-Based Swarm Intelligence*).
No Compose in this app — everything is `android.view.View` subclasses drawing on a
`Canvas`, wired up from `AppCompatActivity`s with plain XML layouts.

## Google Play release status (read first in a new chat)

The owner (William Spears) has limited Android Studio / GitHub / Play Console experience:
give click-by-click instructions, one phase at a time, and ask him to report back.
His machine: Ubuntu, Android Studio, project cloned at
`~/AndroidStudioProjects/Physicomimetics-play`; Samsung phone and tablet for testing;
moves files to devices with KDE Connect.

**Status as of 2026-12-31:** Release `1 (1.0)` on the **Closed testing (Alpha)** track was
approved and published on 2026-12-04 ("Available to selected testers"; managed publishing
is off, so approved changes go live automatically, often without an obvious email; check
the bell notifications or "Last published on" in Publishing overview). This answered
Google's "inactive developer account" warning (deadline was 2027-01-02).
Personal accounts created after 2023-11-13 need **12+ testers each opted in for 14
continuous days** before applying for production.

- Testers: the track uses the Google Group `physicomimetics-testers@googlegroups.com`
  (owner williammspears@gmail.com; anyone can join; members can post, new members'
  first posts are moderated; replies go to the group). 8 members as of 2026-12-30.
  Play Console allows email lists OR Google Groups, not both.
- Countries: all countries plus "Rest of world" (a Philippines tester got "Not found"
  until this was changed). Tester/country changes must be sent for review in
  Publishing overview.
- Recruiting: LinkedIn post, Reddit r/AndroidAppTesters and r/GooglePlayClosedTest
  (tester swaps; the owner installs swap apps in a separate Android user on his
  Samsung tablet). He declined paid tester offers.
- Owner-facing step-by-step guide: `PUBLISHING-GUIDE.md`. Keep it current when the
  process changes.

**Next steps:**
1. Reach 12+ testers (aim for 14-15); note the date the 12th joins (+14 days).
2. Ship one small update during the 14 days (shows active maintenance). Bump
   `versionCode` to 2. Planned contents (agreed 2026-12-31), prompted by tester feedback
   that people try the simulations without reading the Info tab, and that touch
   features (tapping the canvas to place goals/agents/obstacles) are undiscoverable:
   - **Welcome / intro (owner chose "option C", both parts):**
     (a) first-launch-only welcome cards (2-3 swipeable cards: what physicomimetics is,
     touch the arena to place goals/agents/obstacles, sliders work live, Info tab
     explains each model), with Skip, shown once (remember in SharedPreferences), and
     re-openable from an "About / How to use" button on the main menu;
     (b) a one-line reminder under the "Swarm Simulations" title on the main menu.
     Ask the owner for his own wording.
   - **Info tabs:** move the how-to-use / touch instructions to the **top** of each
     Info tab, before the explanation of the model.
   - **Canvas hint:** for simulations that use touch, draw a semi-transparent hint
     inside the SimulationView (e.g. "Tap to place the goal") that disappears on first
     touch or after a few seconds. No new layout space: the screens are already crowded,
     so the owner rejected a permanent hint line above the buttons.
   - **Button labels break mid-word** (the "font sizes too large" item): in the
     five-button rows of `newtonian` and `particle` (Add/Remove/Disable/Formation/Goal,
     12sp) labels wrap as "REMO/VE", "DISAB/LE", "FORM/ATION" on a 1080px-wide Samsung
     phone. Screenshot: `play-store/feedback/2026-12-31-split-newtonian-button-wrapping.jpg`.
     Suggested fix: reduce Material button letterSpacing app-wide in `Widget.Fluxo.Button`
     (default ~0.089), plus auto-size text (min ~9sp, one line) on five-button rows.
     Alternatives the owner can choose: split into two rows, or mixed-case labels
     (changes the look; ask first). Check other screens for the same problem.
   - **Stats overlay text too large and inconsistent** (owner, Samsung tablet): every
     SimulationView sets `textPaint.textSize` in raw pixels (22f-30f, differing per
     module), so on the tablet the stats block covers the swarm (the goal dot sat under
     "G Phase Transition"). Plan: one shared overlay helper used by all 10 views; size
     in sp converted with display density (~11-12sp), identical everywhere; laid out as
     one or two horizontal lines along the **bottom** of the canvas on a translucent dark
     band (e.g. "Particles 50 · Disabled 0 · Obstacles 0 · Goal off · Square off ·
     G-transition 259.8"); optionally tap to hide/show. Keep fluxotaxis's existing
     bottom status line consistent with it.
   - **Canvas does not use the width:** `newtonian`, `particle`, `perfect`, `chain`,
     `honeycomb` use `layout_height="260dp"`; with the square world and
     `scale = min(w/worldW, h/worldH)` the swarm sits in a narrow centre band with black
     margins on wide screens (tablet landscape). The other five already use 0dp with
     weight/constraints. Plan: taller canvas on phones (e.g. ConstraintLayout
     dimensionRatio near the world's aspect instead of a fixed 260dp); side-by-side
     layout (canvas left, controls right) for tablets/landscape via `layout-sw600dp` /
     `layout-land` resources, keeping phone portrait as is. Stretching the world to the
     screen aspect changes the physics boundaries: only if the owner asks.
     Screenshots: `play-store/feedback/2026-12-31-tablet-*.jpg`.
   - **Blank screen on open:** e.g. Split Newtonian opens to an empty black canvas with
     "Particles: 0" until Setup is pressed. Consider running Setup automatically on open
     so newcomers see a swarm immediately (ask the owner per simulation).
   Ask the owner which simulations use touch and what each touch does.
   **Later:** an interactive **guided tour** (dimmed screen, highlighted target,
   animated finger, caption; advances when the user performs the step; "?" to replay),
   piloted on one touch-heavy simulation first, then rolled out. The owner decided
   against demo videos.
3. Collect tester feedback (Google Group thread, Play Console Testing feedback, email)
   and what was changed because of it, for the production application.
4. After the Dashboard shows the requirement met, apply for production; help draft
   concrete answers about the test.
5. Later, optional: Android Gradle Plugin upgrade (owner declined the 9.x prompt for now),
   R8 shrinking (`minifyEnabled`), deleting the unrelated old draft app "AP_LJ".
   Yearly: check Play's target API requirement (raised each August).

**Release rules:**
- `applicationId` is permanent on Play. Do not change it. The Kotlin `namespace` can stay.
- **Every upload needs a higher `versionCode`** in `app/build.gradle` (1 is used). Bump
  `versionCode` and `versionName` (e.g. 2 / "1.1") for each Play update.
- `targetSdk`/`compileSdk` 36 (Play requirement for new apps and updates since 2026-08-31).
- Signing: upload key `~/keys/physicomimetics-upload.jks` on the owner's machine, alias
  `upload`, made with Build > Generate Signed App Bundle. Play App Signing is on.
  Never commit keystores or `keystore.properties` (gitignored; build.gradle reads it if present).
  Output to upload: `app/release/app-release.aab`.
- Every screen's root view has `android:fitsSystemWindows="true"` (targeting 35+ forces
  edge-to-edge; without it tab titles sat under the status bar). Keep it on new screens.
- Horizontal button rows use `android:baselineAligned="false"` with buttons at
  `layout_height="match_parent"` so mixed one/two-line buttons are equal height.
- Store material lives in `play-store/` (listing text, App content answers, icon,
  feature graphic) and `PRIVACY.md` (the privacy policy URL points at it on `main`).
- The app has no permissions, no network, no ads or analytics. Adding any of these
  requires updating the Play Data safety form and `PRIVACY.md` first.

**Delivery workflow now:** changes go on a branch and a GitHub pull request; the owner
merges on github.com, then in Android Studio does Git > Pull, runs, and rebuilds the
signed bundle. (The zip packaging in the checklist below was the older workflow.)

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
5. Deliver via a GitHub branch and pull request (current workflow). Older alternative: package as a single `Physicomimetics.zip` from the repo root, excluding `.git/`,
   `app/build/`, `*.iml`, `.idea/`, via `present_files` — unless the person has asked for
   individual changed files instead of a zip (they have, at points, preferred this for
   token efficiency when they already have the project locally).
