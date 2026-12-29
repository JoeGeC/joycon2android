# Architecture

How the app is structured. To add or change a feature, follow [adding-a-feature.md](adding-a-feature.md).

A single-activity Compose app, split into Gradle modules by **feature × layer**. Each feature
(`connection`, `assignment`, `gamepad`, `dsu`, `update`, `settings`, `output`, `diagnostics`) has up to three modules — `domain`, `data`,
`presentation` — over shared `:core` modules and a thin `:app` that wires them together. The split
*enforces* the dependency rules at compile time: presentation and data share only domain, so a
ViewModel cannot reach a repository implementation.

## Module graph

| Module | Plugin / type | Depends on |
|---|---|---|
| `:core:model` | `joycon.kotlin.jvm` | — |
| `:core:designsystem` | `joycon.android.library.compose` | — |
| `:core:session` | `joycon.kotlin.jvm` | `:core:model`, `:feature:connection:domain`, `:feature:assignment:domain` |
| `:core:emulatorconfig` | `joycon.kotlin.jvm` | `:core:buttonmapping:domain` |
| `:core:buttonmapping:domain` | `joycon.kotlin.jvm` | `:core:model` |
| `:core:buttonmapping:data` | `joycon.android.library` | `:core:buttonmapping:domain`, `:core:model` |
| `:core:buttonmapping:presentation` | `joycon.android.library.compose` | `:core:buttonmapping:domain`, `:core:designsystem`, `:core:model` |
| `:feature:<f>:domain` | `joycon.kotlin.jvm` | `:core:model` ²³ |
| `:feature:<f>:data` | `joycon.android.library`¹ | `:feature:<f>:domain`, `:core:model` ³ |
| `:feature:<f>:presentation` | `joycon.android.library.compose` | `:feature:<f>:domain`, `:core:designsystem`, `:core:model` ³ |
| `:app` | `com.android.application` | every feature module + all `:core` |
| `:konsist` | `joycon.kotlin.jvm` (test-only) | — (scans the whole project) |

…for each feature `<f>` ∈ { `connection`, `assignment`, `gamepad`, `dsu`, `update`, `settings`, `output`, `diagnostics` }.

¹ `assignment:data` is pure Kotlin (`joycon.kotlin.jvm`) — it has no Android dependencies.

² `gamepad:domain` and `dsu:domain` also depend on `:core:emulatorconfig` and
`:core:buttonmapping:domain` for one-tap emulator setup. Each owns its own config *generators* over
that shared leaf; no feature depends on another.

`output:domain` also depends on `:core:buttonmapping:domain`, for the `Console` each mode maps.

³ Not `update`, which only reads GitHub's releases API and hands an APK to the system installer,
nor `diagnostics`, which reads only Android's records of the app.

Per-module Gradle config (compileSdk, Java 11, Compose, test options) lives in three convention
plugins in `build-logic/convention/` ([which to use](adding-a-feature.md#the-convention-plugins)).

## The layers

**`domain`** — pure Kotlin/JVM. No Android, no Compose, no other layer. Holds:
- repository **interfaces** (`ControllerRepository`, `DsuRepository`, `GamepadRepository`, …)
- **use cases** — one-line wrappers, invoked as `useCase(args)` via an `operator fun invoke`
- domain-only transforms (e.g. `SideInference`, `ComboAssignmentDetector`)

**`data`** — the repository **implementations** and everything they need: BLE/GATT, the UHID
and uinput relays, the DSU UDP server, byte/wire parsers, framework access. Depends only on its own domain.

**`presentation`** — the feature's `ViewModel` and Compose UI. Depends only on its own domain
(for the use cases + models) and `:core:designsystem`. Cannot see `data`.

**`:core:model`** — shared domain entities (`PlayerState`, `JoyconInput`, `JoyconButton`,
`Side`, `PlayerNumber`, `ConnectedJoycon`, …) and pure transforms over them (`BatteryGauge`,
`SidewaysMapper`, `GamepadState`). Depends on nothing of ours.

**`:core:designsystem`** — theme (Color, Dimens, Type) and generic, reusable composables
(`StatusLine`, `ExpandableInfoSection`, `CopyableCode`, `ErrorBox`, …). Anything
app-specific lives in a feature's presentation, not here.

**`:core:session`** — the cross-feature coordinator (`SessionCoordinator`) plus its session use
cases. It's the one place that depends on more than one feature's domain, because assembling the
app's `AppUiState` *is* the cross-feature concern (connection + assignment → player state).

**`:core:emulatorconfig`** — mechanism shared by the gamepad and DSU setup, which both write to
Dolphin and Eden: `IniEditor`, `DolphinPaths` / `EdenPaths`, and `EdenControls` (the `[Controls]`
keys both features write; each setup first clears every player's old keys). The generators
themselves live in their feature's `domain`. The config files sit in the emulator's `Android/data`,
writable by a shell-uid process (Shizuku), not by the app.

**`:core:buttonmapping`** — the user's Joy-Con → emulator mapping: model and layouts (`domain`,
shipped layouts in `preset/`), persistence (`data`) and the editor (`presentation`). See
[Button mapping](#button-mapping).

## Button mapping

- **Keyed by `PlayerBody`** — a player plus the body they hold (a pair or Pro, a lone Joy-Con, or a
  GameCube controller) — so each player maps independently.
- **A target holds every source bound to it.** Dolphin ORs them into one expression; Eden binds one
  input per key, so it keeps the first the body can emit. A source can itself be several buttons held
  together ([chords](virtual-gamepad.md#chords)).
- **A layout is a name for a set of bindings, never a stored reference.** Applying one copies out
  everything it says over a cleared mapping, so a target it omits is unbound (stored empty, since
  the console default fills any target the stored mapping lacks).
  `MappingLayouts.matching` reads the name back by comparing a body's bindings with every shipped
  layout and every one the user saved for that body; no match is "Custom". So deleting a layout
  removes only its name, and the same bindings answer to it again if an identical one is saved.
- **A Custom mapping shows what's changed against its closest layout** (`changesFromClosest`), the one
  it differs from least. With no stored reference, what it's compared to can shift as it's edited.
- **Android keys, keyboard keys and mouse actions are mapping targets too** (`ANDROID_HOME`,
  `KEYBOARD_W`, `MOUSE_LEFT_CLICK`, …), so layouts save them and a grip switch keeps them
  (`DEVICE_KEY_TARGETS`). They act in the app rather than the emulator, parsed into `KeyBindings`:
  `AndroidKeyRouter` and a `HeldKeyRouter` per kind sit between the coordinator and both outputs
  ([how](virtual-gamepad.md#android-keys)).
- **So is Eden's Pro Controller switch** for a lone Joy-Con (`PRO_CONTROLLER`), so layouts carry the
  grip with its bindings ([how](virtual-gamepad.md#single-joy-con)), **the way a lone Joy-Con is held** (`GRIP`,
  [how](virtual-gamepad.md#grip)) **and rumble strength**
  (`RUMBLE_PERCENT`, [how](virtual-gamepad.md#rumble)).
- **The Wii controller is not a binding** (`WiiController`: remote, sideways or Classic). Like
  Thrust and Sensitivity it is a per-player setting the layout seeds
  ([how](dsu-motion.md#wii-controller)).
- **`GlobalLayout` freezes the whole session** — every player's bindings in full, and the bodies they
  held — so it restores exactly what it saved, but only onto those players.

## Output

One **Output** card picks what's being played (`Playing`), and the app picks the outputs from it.
`:feature:output` owns the choice; `:app` runs it.

| Playing | Console mapped | Game reads | Auto set up writes |
|---|---|---|---|
| Switch (Eden) | Switch Pro | pad, DSU (motion can be switched off) | Eden's config: buttons on the pad, motion on DSU while on |
| GameCube | GameCube | pad | Dolphin's GameCube pads |
| Wii | Wii Remote | DSU | Dolphin's DSU and Wii Remotes |
| Other emulator | `Console.EMULATOR` | pad, DSU (motion can be switched off) | — (set up in the emulator) |
| Android games & apps | `Console.ANDROID` | pad, remapped by the app ([why](virtual-gamepad.md#android-games)) | — |
| Mouse & keys | `Console.PC`, WASD + mouse by default | keyboard, mouse (pad can be switched on) | — |

- **`OutputPlan.devices` is the one rule**, pure and tested: what the game reads, plus the pad
  whenever Shizuku is (for getting round the device, and Wii's rumble) unless it's Mouse & keys with
  **Gamepad** off, since a PC game shouldn't see a controller as well, plus the keyboard or mouse
  once the mapping uses them (a keyboard or Android key for the keyboard, the Android keys' fast path;
  **Use the mouse** for the mouse).
- **Without Shizuku only DSU runs.** The pad, keyboard and mouse need it, so a game that reads
  buttons over DSU (`Playing.buttonsOverDsu`: Switch, Wii, Other emulator) gets DSU alone; the rest
  get nothing.
- **One game at a time**, on from the first player until `stopAll` (`PlayingRepository.on`); device
  keys read that game's mapping alone. `ObserveKeyBindingsUseCase` still takes a set of consoles, of one.
- **Each game keeps its own emulator** (`PlayingSelection.emulators`): Eden or Eden Nightly for
  Switch, each a row of the card's picker. Dolphin is two targets of one package (`dolphin-gamecube`, `dolphin-wii`).
- **Auto set up writes the game's mapping into the emulator's own config**, so the pad and DSU send raw
  buttons. An Android game can't, so `AndroidPadLayout` remaps the pad for it. What reads the console live: Eden's single Joy-Con marking, Android's pad layout, rumble strength and the
  mapping editor (`AppContainer.consoleInView`).
- **Android games and other emulators have their own mappings.** They shared `Console.ANDROID`
  before; `OtherEmulatorMappingMigration` copied it to `Console.EMULATOR` once.
- **`:app` runs it.** `AppContainer` derives the planned devices; `OutputDevicesPolicy` starts the pad
  (with players to give it, again when one returns or Shizuku comes or goes) and DSU; `PrivilegedDevicePolicy` the keyboard
  and mouse.
- **The card starts as players arrive** (`OutputAutoStartPolicy`), so Mouse & keys doesn't put up a
  keyboard and mouse before anyone plays. `stopOutputs` (Disconnect All, the service stopping)
  switches it off until players next arrive.
- **Migrated from per-device tabs** (`PlayingMigration`, on `PlayingDataStore`'s first read, kept on
  its first write): the Mouse & keys tab running stays Mouse & keys; Eden on either tab is Switch, with motion if it
  was on Motion; Dolphin is Wii from Motion and GameCube from the gamepad; Other is Other emulator from
  Motion and Android from the gamepad. With no tab running, the tab in view decides.

## Problem reports

`:feature:diagnostics` gathers what a player attaches to a bug report, as a text file. **Logs** in
Settings writes it to Downloads: through `MediaStore.Downloads` from Android 10, and below that straight
to the folder, asking for `WRITE_EXTERNAL_STORAGE` (declared up to API 28) on the tap. **GitHub** opens
the bug form with the app version, device, Android version and the last crash's first 2,000 characters
filled in (`NewIssueLink`, by field id). A link can't attach a file, so the player drags the log in.

| Section | Source |
|---|---|
| Last crash | `CrashRecorder`, the default uncaught-exception handler from `JoyconApplication.onCreate`, saves the stack trace to `files/diagnostics/last-crash.txt`, then hands on to Android's |
| Recent exits | `ActivityManager.getHistoricalProcessExitReasons` (Android 11+): crash, ANR, low-memory kill and so on, with memory use; an ANR's trace too |
| Input devices | The **Event Hub State** part of `dumpsys input`, through Shizuku: every input device, the built-in pad included. The rest of the dump is left out as it names the apps on screen |
| System settings | `settings list system`, through Shizuku, without the chosen sounds: handheld firmware keeps controller settings there. The secure and global tables hold private identifiers, so they're never read |
| Recent log | `logcat -d`, the last 3,000 lines: every line under the app's own tags (`AppLogReader.APP_TAGS`, which the `konsist` `LogTagTest` keeps complete) and warnings up from anything else in the process, crashes included. An app reads only its own lines, earlier runs' included until the buffer wraps |

The report names controllers by Bluetooth address and serial and holds the system settings, which the settings text tells the player.

## Dependency rules

These are the invariants. They're enforced by the module graph (compile-time) and, where the
graph can't reach, by `:konsist` tests.

- A feature's `presentation` and `data` **cannot see each other** — they share only that
  feature's `domain`. Every path between them crosses a use case:
  - data → presentation: `data` → repository interface (domain) → use case (domain) → ViewModel
  - presentation → data: ViewModel → use case (domain) → repository interface → `data`
- **Dependency inversion**: use cases take repository *interfaces* in their constructors; `data`
  supplies the implementations; `:app` is the only place that sees both and binds them.
- `domain` modules are pure Kotlin/JVM — no Android, no Compose, no sibling layer.
- **Features never depend on each other.** They meet only in `:app` (the connection →
  assignment → gamepad/dsu pipeline) and in `:core:session` (the coordinator).
- ViewModels live in a `presentation` (or `:app`) module and extend `(Android)ViewModel`. Use
  cases live in a `domain` (or `:core:session`) module. Repository abstractions are interfaces
  in a `domain` module. — these three are asserted by `:konsist`.

## Package layout

Packages are **feature-rooted**, mirroring the module split: `com.joegec.joycon2android.<feature>`
for a feature's domain + data, and `com.joegec.joycon2android.<feature>.presentation` for its
ViewModel + composables. A crowded package is split **by concern, not layer** into sub-packages
within the same module — e.g. `gamepad` (relay output) / `gamepad.privileged` (shell access) /
`gamepad.emulator` (emulator config), and `dsu` /
`dsu.motion` / `dsu.emulator`. Each module's `namespace` matches its package root so generated `R`
lands there. `:core:designsystem` solely owns `com.joegec.joycon2android.ui.components` / `ui.theme`
(the shared design system); no feature adds to those.

## Composition root — `AppContainer`

The only place abstractions and implementations meet. It:

- constructs each **repository implementation** (`Joycon2Manager`, `DsuServer`,
  `PlayerAssignmentManager`, `GamepadOutput`, `PrivilegedAccess`) as **app-scoped singletons**,
- binds each to its **use cases** (`StartScanUseCase(controllerRepository)`, …),
- owns the **`SessionCoordinator`**, wiring connection + assignment into the gamepad/DSU outputs,
- exposes the use cases that `MainActivity` hands to each feature's ViewModel.

It only builds and connects: any rule or per-frame step lives in a class it builds, so it can be
tested. A container takes the use cases it needs, never another container.

| Wiring, in `app/.../container/` | Holds |
|---|---|
| `SettingsContainer` | the settings screen's preferences, the view mode, notification onboarding |
| `MappingContainer` | button mapping and saved layouts, shared by the gamepad and DSU |
| `SupportContainer` | problem reports and app updates |
| `AlertsContainer` | the low battery and lost connection notifications |

Callers reach their use cases through these (`container.settings.setShowTips`).

| Each frame | Does |
|---|---|
| `SessionFrames` (`frames/`) | the coordinator's `onState`: updates `ActivePlayers`, finds held chords (`ChordFrames`), routes device keys, then the pad and DSU |
| `DeviceKeysRouting` (`androidkeys/`) | Android keys, keyboard keys and the Joy-Con mouse (`MouseRouting`) |
| `UprightJoycons` (`frames/`) | marks the lone Joy-Cons held [upright](virtual-gamepad.md#grip), before device keys |
| `TvPointerContainer` (`tvpointer/`) | [Pointer on TV](virtual-gamepad.md#pointer-on-tv): `PointingMouse` reports the mouse in use, `TvPointerPolicy` has `TvPointer` check and move it |
| `TvHomeContainer` (`tvhome/`) | [Home from a TV](virtual-gamepad.md#home-from-a-tv): `HomePresses` reports Home, `HomeFromTv` runs `LeaveTv` as the shell user |
| `GameFrames` (`frames/`) | what the game's mapping does to each pad and DSU frame, and its rumble |

`AppContainer` keeps the connection, outputs, what's being played, the session and the policies.

It's held by `JoyconApplication`, so connections and servers **outlive any Activity or the
foreground service**. The `Service` only manages the foreground-notification lifetime (while
anything is connected or a scan runs, `ForegroundReason`); it reads no state of its own.

`Joycon2Service.scanIntent` scans without the app open. The widget, the Quick Settings tile
(`ScanTileService`, `tile/`) and the notification's **Scan** all start it as a foreground service. A
tile tap is allowed to start one from the background (Android 16 emulator and AYN Thor, Android 13,
2026-12-29); if Android refuses, the tile opens the app.

## Home-screen widget

The widget is cross-feature (session, mapping, output), so it lives in `:app` (`widget/`), as
`Joycon2ViewModel` does.

- **State:** `HomeWidgetStateSource` folds the session, what's being played and its emulator, the
  group layout of whoever's playing for that game's console (`ObserveGlobalMappingUseCase`), Shizuku
  against the game, and `ScanReadiness` into one `HomeWidgetState`. It drops live input, so a packet redraws nothing.
- **Redraws:** outside an open Glance session the widget redraws only when asked.
  `HomeWidgetRefreshPolicy` asks with `updateAll` once the state has settled for 500 ms, and never
  cancels an ask midway: each one can replace a Glance session that's still starting, so the burst of
  states at process start would otherwise restart it several times. `ScanReadiness` re-checks on
  Bluetooth and Location broadcasts, and when `MainActivity` stops, since Android broadcasts no
  permission grant.
- **Hosts only show updates while they listen.** Cocoon on the AYN Thor's second screen listens only
  while its top-screen activity is resumed, so the widget freezes behind another app (or after the app
  is reinstalled or the widget re-added, on Glance's loading layout, until Cocoon restarts) and catches up when Cocoon is back on top.; the app's
  views reach `AppWidgetManager` either way (Android 13, 2026-11-27).
- **Sizes in Cocoon:** Cocoon 3.12 offers a widget `ceil(minResize px / 74)` up to 3 cells each way,
  default `ceil(min px / 74)`, capped the same. In pixels, so the dp that make 2 cells shrink with
  density: `minResizeWidth`/`Height` of 45 dp give 2 cells up to about 3.3x (the Thor is 2.3x, where
  110 dp made 4, capped to 3: one size only). Ordinary launchers then allow 1x1, hence the Scan-only
  layout.
- **Scan:** the button starts `Joycon2Service.scanIntent` as a foreground service; a widget
  tap is allowed to start one from the background (Android 16 emulator, 2026-11-27). Missing
  permission, Bluetooth or Location turns the button into "open the app" instead, since
  `startForeground` with `connectedDevice` throws without the Bluetooth permissions.
- **Pickers:** `PlayingPickerActivity` and `GroupLayoutPickerActivity`, translucent activities over
  the home screen, show `PlayingPickerDialog` (`:feature:output:presentation`, the Output card's
  options from `playingOptions`) and `GroupLayoutPickerDialog` (`:core:buttonmapping:presentation`,
  the editor's group options from `groupLayoutChoice`), both on `OptionListDialog`. They take their
  ViewModels from `ContainerViewModels.kt`, as `MainActivity` does, and close once the choice is
  saved, not before, since the ViewModel's scope ends with them.
- **Names outside Compose:** Glance has no `stringResource`, so `layoutLabels(resources)`,
  `PlayerBody.label(resources)` and `Playing.label(resources)` name them from `Resources`.

## ViewModels and the UI

One **ViewModel per feature**, in its presentation module, built in `MainActivity` by a
`viewModelFactory` that pulls use cases off `AppContainer` — so it depends only on its domain.

- `OutputViewModel` — the [output](#output): what's being played, its emulator, motion, and
  emulator auto setup.
- `DsuViewModel` — DSU status.
- `GamepadViewModel` — the virtual gamepad, keyboard and mouse status, and Shizuku availability.
- `UpdateViewModel` — the once-per-launch release check and the update prompt.
- `SettingsViewModel` — the settings that apply to whichever outputs run (faster updates, the Eden
  motion block, Pointer on TV), the low battery warning and the disconnect notification (run by `LowBatteryAlertPolicy` and `ConnectionLossAlertPolicy` in `:app`), **Show tips**, which `MainActivity` hands every screen through `LocalTips`, and
  which screen `EmulatorLauncher` starts an emulator on. The panel's layout choice stays with `Joycon2ViewModel`, which renders it.
- `NotificationOnboardingViewModel` (in `:feature:settings:presentation`) — whether the one-time
  notification explainer has been seen.
- `ControllerMappingViewModel` (in `:core:buttonmapping:presentation`) — the button-mapping editor.
- `Joycon2ViewModel` (in `:app`) — the app-level host: the coordinator's session `uiState`
  (genuinely cross-feature), BLE permissions, scan/assign/disconnect, and the service binding.

`AppUiState` (in `:core:model`) is the `SessionCoordinator`'s output — the single immutable
snapshot the screen renders.

### Live input

`AppUiState` changes with every BLE packet, so `Joycon2ViewModel` hands the UI two streams instead:

| Stream | Holds | Changes when |
|---|---|---|
| `session` | `withoutLiveInput()`: everything but sticks, buttons, motion and packet id | who holds what, connection state, battery |
| `liveInputs` | each controller's `JoyconInput`, by address | every packet |

Only `PlayerControllerLayout` (the detailed view's controller graphics) collects `liveInputs`, so a
packet recomposes nothing else and compact view none at all. A new screen that draws input collects
it at the leaf the same way, never `session` with input put back.

`compose-stability.conf` marks `kotlin.collections` stable, so a composable taking `pressed: Set<String>`
skips when the set is equal rather than identical — each packet builds a new one. Pass a leaf only
what it draws (a battery row takes `BatteryCharge?`, not `JoyconInput`), or it recomposes with the IMU.

## Data & control flow

```
BLE notify ─→ Joycon2Manager (connection/data, ControllerRepository)
                   │
                   ▼
            SessionCoordinator (core/session) ── combines connections + assignments
                   │  onState(state)
                   ├─→ SessionFrames ─→ ChordFrames (held chords; withholds their buttons) ─→ DeviceKeysRouting.route:
                   │   AndroidKeyRouter (withholds Android-key buttons; keys the pad lacks ─→ keyboard, else shell)
                   │      └─→ HeldKeyRouter (keyboard keys; withholds their sources)
                   │             └─→ MouseRouting (app/mouse; sends the frame's report, returns what the mouse left)
                   │                    │   MouseModes + MouseModeToggle (on or off, the combo)
                   │                    │   MouseRouter (pointer from Joy-Cons on a surface; default clicks if unmapped)
                   │                    │   HeldKeyRouter (mouse actions) ─→ PointerStickRouter (pointer from a stick)
                   │                    │   ─→ MouseComboHoldback ─→ PadRest
                   │                    │   MouseMix ─→ PushMouseFrameUseCase ─→ MouseOutput ─→ UHID relay
                   │                    ├─→ PushKeyboardFrameUseCase ─→ KeyboardOutput ─→ UHID relay
                   │                    ├─→ GameFrames.forGame ─→ PushGamepadStateUseCase ─→ GamepadOutput  ─→ uinput relay ─→ /dev/uinput
                   │                    └─→ GameFrames.forDsu  ─→ PushDsuPadDataUseCase  ─→ DsuServer     ─→ UDP :26760 ─→ emulators
                   └─→ ObserveSessionUseCase   ─→ Joycon2ViewModel ─→ AppUiState ─→ Compose
```

The gamepad and DSU outputs ride the coordinator's **synchronous** `onState` callback, not a
conflated `StateFlow`, which would drop motion samples. Hardware detail:
[virtual-gamepad.md](virtual-gamepad.md), [dsu-motion.md](dsu-motion.md).

## Build & test

```bash
./gradlew :app:assembleDebug          # build the app
./gradlew test                        # all unit tests, every module
./gradlew :konsist:test               # architecture-rule tests only
./gradlew :feature:dsu:data:test      # one module's tests
```
