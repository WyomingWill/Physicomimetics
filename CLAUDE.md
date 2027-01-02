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

**Status as of 2027-01-01:** Release `2 (1.1)` was uploaded to Closed testing (Alpha) and
sent for review on 2027-01-01 (in review; not yet confirmed as published). Do not assume it
is live: ask the owner, or have him check "Last published on" in Publishing overview.

**Version 1.0 history:** Release `1 (1.0)` on the **Closed testing (Alpha)** track was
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
2. Version 1.1 (the update during the test, shows active maintenance): all PRs merged,
   uploaded and sent for review 2027-01-01. "Awaiting the owner's test" in the items below
   is historical. The next upload needs `versionCode` 3. Contents (agreed 2026-12-31), prompted by tester feedback
   that people try the simulations without reading the Info tab, and that touch
   features (tapping the canvas to place goals/agents/obstacles) are undiscoverable:
   - **Welcome / intro: DONE in code (PR `v1.1-welcome-landscape`, 2027-01-01), awaiting
     the owner's test.** `WelcomeActivity` shows three cards (Back / Next buttons, swipe
     left/right, Skip, dots) the first time the app opens (SharedPreferences file
     `physicomimetics`, key `welcome_shown`) and again from the "About / How to use"
     text button on the main menu; a one-line reminder sits under the "Swarm
     Simulations" title. All wording is Claude's draft in `res/values/strings.xml`
     (`welcome_*`, `menu_*`): the owner may still want to reword it. Swiping is a fling
     gesture with a fade, deliberately not ViewPager2 (no new dependency). Card 3
     lists what touch does; update it if the touch-hint answers below change that.
   - **How To tab: DONE in code (PR `v1.1-how-to-tab`, 2027-01-01), awaiting the
     owner's test.** Testers said nobody reads to the bottom of the Info tab, so the
     "HOW TO USE IT" section of every simulation moved to its own middle tab titled
     "How To" (the owner suggested "Run it" and asked for a better idea; he may still
     rename it). See "App-wide conventions". While moving the text, three mismatches
     with the real button names were corrected (`perfect` said Setup Agents / Move
     Agents; `newtonian` and `particle` said Toggle Formation / Toggle Goal).
   - **Wording follow-ups from the owner (PR `v1.1-wording`, 2027-01-01):** the Kinetic
     tab title is two lines ("Kinetic Theory" / "(Couette Flow)", a `\n` in the TabItem
     text); `newtonian`/`particle` How To says "Goal turns the attractive force on and
     off"; Info texts follow menu order (Split Newtonian is first and stands alone,
     Lennard-Jones second refers back to it: keep it that way if the order changes);
     the menu reminder and welcome card 2 no longer promise "Setup, then Start", since
     button names and the number of steps differ per simulation (Claude chose to change
     the wording rather than rename buttons; the owner had left both options open).
   - **PR `v1.1-obstacle-size` (2027-01-01):** Obstacle Size moved up to second slider
     in `newtonian`, `particle`, `chain` and mentioned in their How To text;
     Bioluminescence How To now also says "Toggle Goal turns the attractive force on
     and off".
   - **PR `v1.1-speed-slider` (2027-01-01):** one speed control, "Speed: Nx", on the
     seven simulations that have one (see "App-wide conventions"). Known consequences
     the owner accepted: no slow motion in `coverage`/`kinetic` any more, and
     `coverage` starts about twice as fast (its old default pause was 33 ms).
   - **PR `v1.1-apo-noise` (2027-01-01):** in `apo` the Noise slider moved up from last (the
     owner: "it is really the point of the algorithm"; keep it near the top).
   - **PR `v1.1-speed-second` (2027-01-01):** Speed is the second slider on all seven
     simulations that have it; Obstacle Size (`chain`) is third.
   - **PR `v1.1-plume-auto-wind` (2027-01-01):** `apo` order corrected to Number of
     Robots, Noise, Speed (owner's choice). Chemical Plume Tracing gets **automatic
     wind** (owner chose "option B"): the problem was that the wind direction, read
     only when the run starts, defaulted to "From the North" and was buried in the
     fourth control group, so a newcomer's two taps often put the swarm upwind and
     nothing happened. Now `FluxotaxisSimulation.autoWind` (default true) sets the wind
     at run start to blow from the source toward the swarm (nearest of the four
     compass directions; same 0.77/0.05 magnitudes as the presets), and the status
     line names it. The wind spinner's first entry is "Automatic (from source toward
     swarm)"; the four fixed directions remain for crosswind/upwind experiments.
   - **PR `v1.1-center-of-mass` (2027-01-01):** red center-of-mass trail drawn again in
     `perfect`, red current-center-of-mass dot drawn again in `chain` (the owner noticed
     the text described a red dot that was no longer drawn; see "App-wide conventions").
   - **Main menu rotates: DONE in the same PR.** `MainMenuActivity` was
     `sensorPortrait`; the owner wants the menu to keep the orientation the device is
     held in when leaving a simulation, so it is now `fullSensor` like every other screen.
   - **Canvas touch hints: DONE in code (PRs `v1.1-touch-hints` and
     `v1.1-touch-hints-after-setup`, 2027-01-01), awaiting the owner's test.**
     `ui/TouchHint` draws a rounded see-through label near the top of the canvas; no
     layout space (the owner had rejected a permanent hint line above the buttons).
     The first version showed the hint when the screen opened; the owner pointed out
     that a tap then is wasted, because Setup wipes obstacles (and resets the APO
     optimum). So the hint now appears **when Setup is pressed**, for 8 seconds or
     until the first touch, and again on every Setup. Wording: `newtonian`/`particle`
     two lines, "Tap between the blue goal and the particles to place obstacles" and
     "Then press Start, then Goal" (the owner's idea and his correction: Start comes
     before Goal; the second line is just "Then press Start" when Goal is already on;
     a `\n` in the hint text forces the line break); `chain` "Tap near the
     particles to place obstacles"; `apo` "Tap anywhere to move the optimum" (owner's
     wording). `fluxotaxis` has **no** hint: the owner said the status line at the
     bottom already says it.
   - **Display fixes: DONE in code (PR `v1.1-display-fixes`, 2026-12-31), awaiting the
     owner's test on phone and tablet.** Tester/owner feedback was: five-button labels
     broke mid-word ("REMO/VE"), the stats text was huge on the tablet and covered the
     swarm, and the canvas sat in a narrow band with black margins. Screenshots of the
     "before" state: `play-store/feedback/2026-12-31-*.jpg`. What was built is described
     under "App-wide conventions" below (`ui/ButtonRows`, `ui/StatsOverlay`,
     `ui/SimulationPaneLayout`). Not built, offer if asked: tap to hide/show the stats
     band; mixed-case button labels; stretching the world to the screen aspect (changes the
     physics boundaries: only if the owner asks). The owner tested the display fixes
     on 2027-01-01 and liked all of them; he then asked for the side-by-side landscape
     layout on the other five simulations too and for the Kinetic Theory histogram to
     be dark (white bars and text on black); both are in PR `v1.1-welcome-landscape`.
   - **Blank screen on open:** e.g. Split Newtonian opens to an empty black canvas with
     "Particles: 0" until Setup is pressed. Consider running Setup automatically on open
     so newcomers see a swarm immediately (ask the owner per simulation).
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
- Uploading a bundle only makes a draft. The owner must click Next, then Save on the
  "Preview and confirm" page; only then does Publishing overview show "Send changes for
  review" (he got stuck here on 2027-01-01 with an empty Publishing overview).
- Release notes are limited to 500 characters per language.
- "2 of 4 enhancements active" on the upload page is optional Play extras; left as is.
- `applicationId` is permanent on Play. Do not change it. The Kotlin `namespace` can stay.
- **Every upload needs a higher `versionCode`** in `app/build.gradle` (1 and 2 are used). Bump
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
- `res/layout/activity_<name>.xml` — `TabLayout` (sim-name tab + How To tab + Info tab), sliders, buttons

New modules should copy this pattern from the most recently added sibling (`chain/` or
`honeycomb/`) rather than the older pre-existing ones, since the newer ones reflect all
the app-wide conventions below from the start.

## App-wide conventions (established iteratively — apply these to any new module)

- **No native ActionBar.** `AppTheme` in `themes.xml` extends `Theme.MaterialComponents.DayNight.NoActionBar`. Each screen's own name lives in its TabLayout's first tab (`android:text`), not a banner. Every simulation screen has three tabs: the simulation, **How To** (`howToContainer`/`howToText`, filled from the Activity's `howToText`: how to use it, one short paragraph per sentence) and **Info** (`infoContainer`/`infoText`, from `infoText`: WHAT IS IT? / HOW IT WORKS only). `ui/SimTabs.setup(tabLayout, pane0, pane1, pane2)` does the switching and gives the first tab half the width so long names are not cut off. Keep button names in the How To text identical to the real button labels. Rename a simulation → update the tab text, the menu button text, *and* `AndroidManifest.xml`'s `android:label` for that activity, all three, plus check the How To and Info tabs' own prose for self-references (grep for the old name — cross-references between modules' Info text are easy to miss).
- **No momentum displays.** No `Lmx`/`Lmy`/`Angular momentum` readouts anywhere on screen. Underlying computation can still exist (e.g. `ChainSimulation`/`HoneycombSimulation` compute it faithfully, just never draw it) if a faithful port calls for it — "compute but don't display" is the pattern, confirmed acceptable.
- **"Speed" slider** (label "Speed: 1x" to "Speed: 50x", range 1–50, default 1) on every module with one: `coverage`, `kinetic`, `dinos`, `apo`, `chain`, `honeycomb`, `fluxotaxis`. It was called "Ticks per Update" until 2027-01-01 (the owner: "no one knows what a tick is"; he chose "Speed: Nx" over "Steps per Frame" / "Steps per Second"), and `coverage`/`kinetic` used a "Delay" slider in milliseconds that ran the opposite way; both were converted. Internally still `ticksPerUpdate` and ids `sliderTicksPerUpdate`/`labelTicksPerUpdate` (`sliderSpeed`/`labelSpeed` in `fluxotaxis`). Pattern: `repeat(ticksPerUpdate) { simulation.update() }` then `invalidate()`, fixed `delay(16)` — not a variable delay. It must never change the physics; **Time Step** is the separate slider that does, and the owner wants it left alone. `newtonian`, `particle`, `perfect` have no Speed slider (owner declined adding one). **Position: Speed is always the second slider**, right after the number-of-agents slider (owner, 2027-01-01: "something a user will definitely want to use"); in `fluxotaxis`, whose controls are in titled groups, it sits directly under the buttons, above the Map group. Exception, by the owner's explicit choice: in `apo` **Noise is second and Speed third**. Obstacle Size in `chain` is third, after Speed (second in `newtonian`/`particle`, which have no Speed slider). The owner confirmed again that `newtonian`, `particle`, `perfect` need no Speed slider ("they are quick").
- **"Obstacle Size"**, never "Obstacle Force", in any user-facing label (internal field/variable names can stay whatever they were). Where the user can change the size of tapped obstacles (`newtonian`, `particle`, `chain`), the Obstacle Size slider comes right after Number of Particles (and after Speed where there is one, i.e. third in `chain`), and the How To tab mentions it (owner request 2027-01-01: it should not be buried at the bottom). The plume map's "Obstacle size (area basis)" is a map-generation setting and stays in its Map group.
- **Center-of-mass drawing (settled with the owner 2027-01-01; it was in the original NetLogo models).** A red center-of-mass mark is drawn only where the model is about it and the on-screen text explains it: `perfect/` draws a red **trail** (`comTrail`, emptied by Clear; its core visualization), `chain/` draws a small red **dot** at the current center of mass next to the large yellow circle marking the starting one, `dinos/` draws a red trail and `apo/` a purple trail. The other six draw none; do not add one without asking. Both `perfect` and `chain` had lost their red drawing at some point while the How To / Info text still described it: whenever a drawn element is added or removed, grep the How To and Info texts for it.
- **Shared display helpers live in `ui/` (added for version 1.1). Use them in any new module:**
  - `ui/StatsOverlay`: the only way to draw statistics text on a canvas. Text is 12sp
    (never raw pixels: 30px was tiny on the phone and huge on the low-density tablet),
    drawn as "Label: value" items separated by a middle dot on a translucent band along
    the **bottom** of the view, wrapping to extra lines as needed. Call
    `stats.draw(canvas, width, height, "Particles: 50", ...)` last in `onDraw`. Booleans
    are shown with `onOff()`. Any other canvas text (histogram titles, the plume
    "Loading..." line) uses `StatsOverlay.textSizePx(context)` and positions derived
    from the text size.
  - `ui/TouchHint`: the on-canvas "tap here" prompt for views that react to touch.
    The view calls `touchHint.draw(canvas, "Tap ...")` last in `onDraw`, exposes
    `showTouchHint()`, and calls `touchHint.dismiss()` from an overridden
    `dispatchTouchEvent` on ACTION_DOWN. The Activity calls
    `simulationView.showTouchHint()` in its Setup click handler: hints appear after
    Setup, never on open, because Setup wipes whatever was placed before it.
  - `ui/ButtonRows.fitAll(findViewById(android.R.id.content))`: called right after
    `setContentView` in every simulation Activity. After layout it measures each label
    with the device's real font and shrinks the text of a whole button row (not below
    9sp) only if a word would not fit, so labels never break mid-word whatever the
    screen width, system font or font-size setting (the owner's Samsung phone renders
    labels wider than stock Roboto). Rows of **five or more** buttons use
    `layout_width="wrap_content"` + `layout_weight="1"` + `android:minWidth="0dp"` on
    each button (width follows label length); rows of up to four keep `0dp` + weight.
    `Widget.Fluxo.Button` also sets `letterSpacing` 0.03.
  - `ui/SimulationPaneLayout`: the `interfaceContainer` of all ten simulations (first
    child = canvas, last child = controls ScrollView; in `coverage` and `kinetic` the
    first child is a vertical LinearLayout grouping the canvas and its histogram). It
    arranges the two from the real available space. Wide (landscape, at least 560dp
    wide) = canvas left at full height, controls right, canvas width from `worldAspect`
    (set by the Activity when not 1: 700/400 in `newtonian`/`particle`, 0.75 in
    `coverage`, 1.25 in `fluxotaxis`). Upright = canvas on top: if the XML gives the
    canvas a `layout_weight` (`coverage`, `kinetic`, `dinos`, `apo`, `fluxotaxis`) that
    split is kept as written; otherwise (`newtonian`, `particle`, `perfect`, `chain`,
    `honeycomb`) the canvas is full width, just tall enough for the world, at most half
    the height. One layout file
    covers every device; do **not** add `layout-land`/`layout-sw600dp` copies. The
    `layout_height="260dp"` still in those XML files is only a fallback that the
    container overrides. Only the on-screen size changes, never the simulated world.
- **Rendering scale bug — check this on every new `SimulationView`:** if the view is wider than the world's shape (it used to have a fixed `260dp` height), computing `scale` from width alone (`scaleX = w / worldWidth; scaleY = scaleX`) makes content far taller than the view can show on wide devices. Android clips silently, so the visible slice reads as "stretched horizontally" even though nothing was actually stretched. Fix: `scale = min(w / worldWidth, h / worldHeight)`. This bug was found and fixed in `newtonian`, `particle`, `perfect`, `chain`, `honeycomb` — check any new module against it too. `kinetic/` deliberately does something different (a wide Couette-flow corridor, walls hardcoded to span full canvas width) — don't "fix" that one without understanding it first.
- **User-facing wording that the owner may want to edit goes in `res/values/strings.xml`**
  (started with the welcome cards). In that file apostrophes must be written `\'`.
  Older screens still have their text inline in layouts and Activities.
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
