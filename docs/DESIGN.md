# Design

The theme as built in `core/designsystem/.../ui/theme/` and the screen layout in
`app/.../ui/JoyconScreen.kt`. Update this doc when those change; who the app is for is in
[PRODUCT.md](PRODUCT.md).

## Theme

Dark-only, deliberately: the app is used mid-setup, often in a dim room. `Joycon2AndroidTheme` maps
only `primary`, `surface` and `background` into a `darkColorScheme`; the rest of the palette is
top-level `Color` vals used directly. One teal accent, plus each controller's own shell colour.

## Color

**Surfaces & ink**
- `Background` / `surface` — `#0E1116` (deep near-black blue-gray canvas)
- `CardBg` — `#161B22` (raised card surface)
- `ButtonOff` — `#1A1F26` (inactive control fill)
- Ink (default on-surface) — Material default near-white
- `TextTitle` — `#FFFFFF` (screen, section, card, dialog and setting titles)
- `TextBright` — `#C2CDD8` (light blue-gray; live telemetry values — the data that pops, ~10.7:1 on CardBg)
- `TextDim` — `#8B98A5` (muted gray secondary text / telemetry labels; ~5.9:1 on CardBg — AA-safe as a solid, never at reduced alpha for text)
- `TextOnAccent` — `#0E1116` (ink on the teal accent)

**Accent**
- `Accent` — `#38E0C8` (teal/cyan; `primary`, active toggles, high battery, default Joy-Con color)
- `AccentDim` — `#1C3A38` (muted teal for dim/secondary accent states)
- `UnsavedText` — `Accent`, matching the save icon and hint that also light up: on a Custom mapping,
  the player row's **Custom**, each row that differs from the closest layout, and its section's
  header, which shows through a collapsed section. Not `WarningText`: an unsaved change isn't a problem

**Status**
- `ErrorText` — `#FF6B6B` / `ErrorBg` — `#2D1B1B`
- `WarningText` — `#FFB454` / `WarningBg` — `#2D2113`: a limit or a recoverable state, not a fault —
  the no-gyroscope note, and a dropped controller's **Connection lost** (a `WarningBox` at the top
  of its player card, a link-off glyph in the compact row, a label in the unassigned card), and the
  tappable banners at the top of the connection screen: battery restriction, shown until the app runs
  unrestricted, and location off, shown below Android 12 where scans need it
- Battery ramp (`batteryColor()`): high `Accent` · medium `#FBBF24` · low `BatteryLow #FF8A8A`
  (a lighter red than `ErrorText` so the low % clears AA on the `AccentDim` pill). Shown with a
  battery icon whose fill tracks the level, so it isn't colour-only.

**Signature: the controller's shell colour.** The UI wears the colour of the actual hardware — the
app's identity move, so lean into it. The shell accent is read from SPI flash (`0xRRGGBB`) and
saturation-boosted ×1.4 (capped) in HSV. It drives:
- `joyconBorderColor()` — the card's hairline border, colour verbatim.
- `controllerActiveColor()` — the fill of every live input in a `JoyconCard` (pressed buttons, stick
  ring and dot), with a brightness floor of 0.72: a near-black shell would otherwise vanish on the
  dark UI. `ControllerAccent` provides it per card, so a pair lights each side in its own colour, and
  `readableInkOn()` picks dark ink or white for the label on it.

`JoyconBlue` / `JoyconRed` and the teal `Accent` are the fallbacks.

## Typography

`Type.kt` is a full Material 3 `Typography`: a fixed sp scale at ~1.2 ratio, with weight and
tracking carrying hierarchy alongside size, and a small line-height and tracking bump for
light-on-dark. UI text uses `MaterialTheme.typography.*`, never a `fontSize` literal.

| Role | Size / LH | Weight | Use |
|---|---|---|---|
| titleLarge | 22 / 28 | Bold | top-level heading (reserved) |
| titleMedium | 16 / 22 | SemiBold | player labels, primary CTA |
| titleSmall | 14 / 20 | SemiBold | card & section headings |
| bodyLarge | 15 / 22 | Normal | primary reading text |
| bodyMedium | 13 / 19 | Normal | secondary body, error/banner |
| bodySmall | 12 / 16 | Normal | captions, subtitles, guide steps |
| labelLarge | 14 / 20 | SemiBold | buttons |
| labelMedium | 12 / 16 | Medium | compact action labels |
| labelSmall | 11 / 16 | Medium | small labels |

Two app roles live in `AppTextStyles.kt` (`AppType`) because they aren't reading hierarchy:
- **`telemetry`** — monospace + tabular figures (`tnum`) + `includeFontPadding=false`, sized by the
  caller. All live numeric readouts (IMU, stick coords, battery %, DSU port, config snippets, the
  DS4 name table) share it, so digit columns stay aligned as values change.
- **`statusOverline`** — the wide-tracked `DISCONNECTED / SHIZUKU` chrome label in the app bar.

Controller-visualisation glyph sizes (d-pad arrows, face/shoulder labels, on-controller buttons)
stay in `Dimens` as geometry tuned to the drawn controls — deliberately outside the type scale.

## Layout & Shape

From `Dimens.kt` (all dp unless noted):
- Screen padding `16` H / `16` V · card padding `16`
- **Card:** corner `20`, **full border `2dp`** (`cardBorderAlpha` 1f) — no side-stripe accents
- Button: corner `12`, height `44` (large `52`); on-controller button corner `6`
  (`controllerButtonCorner`) · Pill: corner `20`
- Spacing rhythm: section `14`, element `8` (varied, not a single uniform gap)
- **Touch targets:** `minTouchTarget` `48` — every interactive control clears it via
  `minimumInteractiveComponentSize()` or a min-height, keeping visual size independent of tap size
- Rich controller-visualisation dims: stick canvas `110`, d-pad/face `46`, sideways-layout
  variants, IMU/legend/battery-icon sub-scales, plus stick sub-tokens (`stickValueGap`,
  `stickAxisGap`, `crosshairStroke`, `stickIdleRingAlpha`) — fully tokenised, no hard-coded values

Cards are the right affordance here — each is one controller or feature — and the shell-colour
border gives them identity beyond a plain grid.

### Highlights

**Every press and hover highlight is rounded.** A highlight fills whatever bounds its `clickable`,
`selectable` or `toggleable` has, so a bare full-width row lights up as a hard rectangle under a
mouse or a long press.

- **`Modifier.highlightShape()` goes just before it** (`ui/theme/Highlight.kt`): `HighlightShape`,
  the button corner `12`, or the element's own shape where it has one (a `SegmentedChoice` segment, a
  card, a pill).
- **A clip already there counts.** A card or box that clips to its shape before its `clickable`
  needs nothing more.
- **Content sits at least `highlightPadding` `8` inside it**, padding after the `clickable`, so a
  label never meets the highlight's edge (`iconHighlightPadding` `4` round a lone icon). A lone
  icon's highlight hugs it, its 48 tap area kept by `minimumInteractiveComponentSize()` around the
  highlight rather than inside it, so beside a label there's a clear gap (`WarningTip`). Where text
  must stay in line with what's around it (a Joy-Con card's type menu), the row moves out by the
  same amount with `offset`.
- **Menu items sit `menuItemInset` `4` in from the menu's sides** (`PanelDropdownMenu`), so their
  rounded highlight clears the menu border.
- Material's own controls (buttons, icon buttons, switches) keep their shapes. `SettingSwitch` draws
  no highlight at all, and the home-screen widget (Glance) has no hover.

### Connection-screen chrome

In `JoyconScreen.kt`:

- **Edge-to-edge.** `contentWindowInsets` reserves only the horizontal insets, so content passes
  under the transparent status and nav bars; each screen adds its own clearance.
- **Overlaid, scroll-away app bar.** Not in the Scaffold's `topBar` slot, which would reserve space.
  It overlays the content and is translated up in lockstep with the scroll, so it slides away with
  no gap and content passes behind the status bar. Screens add its height plus the status-bar
  inset as top clearance.
- **Settings behind a gear.** The app bar's only action opens the settings panel, an `EndDrawer`
  from the right so it sits under the icon that opened it. The Ko-fi banner sits under the panel title.
- **The type label is the type menu.** An unassigned controller's type at the top of its card opens
  a `PanelDropdownMenu`: Detect automatically first, sub-labelled with what was detected, then the
  four types. A manual choice shows `SET MANUALLY` beside the label. Only an unrecognised controller
  gets a `WarningBox`, which opens the same menu; a recognised one costs no extra row.
- **A GameCube controller is named and drawn as itself.** Its card, compact row and mapping card
  say GameCube, and its detailed view is the Pro layout without the buttons it lacks, with ZR marked
  Z and its triggers, L and R, above ZL and Z. `GameCubeButtons` is the one list of what it has, which the mapping editor offers too.

### Notification onboarding

- **Once, before the main screen, only where Android asks** (13+, notifications not yet allowed): an
  icon, a `titleLarge` heading, why the app wants notifications, **Allow notifications** (the large
  accent button) and **Not now**. Either choice marks it seen.
- **It asks in context.** Android's prompt opens from **Allow notifications**, never on launch.
  Afterwards only the **Low battery warning notification** and **Disconnect notification** switches ask.

### Quick Settings tile and notification

- **The tile is lit while a scan runs**, and a tap then stops it. Its subtitle (Android 10+) is the next step,
  **Hold SYNC**, or what blocks a scan. A blocked tile stays tappable and opens the app.
- **The notification offers Scan while connected**, for adding another controller. A scan replaces its text
  with **Hold SYNC on each controller** and drops the button.

### Home-screen widget

- **The app's dark palette and `Dimens`**, not the launcher's dynamic colours, so it reads as the app.
- **A tap in the middle (status and players) opens the app.** A gap separates it from **Scan** and the
  cells, so a near-miss on a control does nothing; the Scan-only size has no middle.
- **Top to bottom:** app name, the accent **Scan** button (**Scanning** while it runs),
  one status line, the players in a three-column grid ("P1 L/R", each controller's letter in its shell
  colour, brightened like the app's active controller so black shells stay readable; a dropped one all
  warning orange), then a row of
  picker cells: **Playing** (the emulator's name, or the game's) always, and **Layout** beside it once
  someone plays.
- **One status line, most urgent first:** what blocks a scan, Shizuku missing for a game that needs
  the pad, then the next step: **Hold SYNC** while scanning, **Press L+R** while a controller waits for a
  player (both while both). Nothing before a scan or once everyone's in. Blockers and Shizuku are
  warning orange; the rest dim.
- **Three layouts by the smaller side** (`SizeMode.Exact`): under 100 dp only **Scan**; under 180 dp the compact one drops
  the app name and the cells' titles, halves the padding, puts a slim **Scan** full width (Glance's `Button` is too
  tall for 2×2), and keeps cell values to one line. Eight players fit the grid at 2×2; RemoteViews can't scroll
  sideways, and Glance text takes one colour, so they can't share a wrapping line. The full layout wraps cell values to two lines rather than cutting them off.
- **Each cell opens a radio-list dialog over the home screen**, not the app (`OptionListDialog`).
  **Playing** offers the Output card's rows, one per installed emulator. **Layout** offers the group
  layouts that fit who's playing for that game, with the unsaved-mapping warning the editor gives.

### Output card

- **It asks what you're playing, not which output.** One picker (`PlayingPicker`) after a "Playing:" label, its
  `StatusLine` beneath: Eden, Eden Nightly, Dolphin (GameCube), Dolphin (Wii), Other emulator, Android
  games & apps, Mouse & keys. Each installed emulator is a row, so there's no second emulator picker;
  one not installed is a single row under its own name. The app works out the outputs, so there's
  nothing to pick per device.
- **The picker sits on `Background`**, as the mapping editor's layout picker does, so it reads as a
  field to tap rather than a line of text.
- **No switch.** Assigning a player turns the card on; nothing needs stopping by hand, since the
  outputs only act on what players press.
- **Setup sits under the picker**, cross-fading as the game changes:
  - an emulator the app sets up: Auto set up and Mapping, bare, since the picker names the emulator; an `InfoBox` saying it isn't installed when it's not;
  - Other emulator: an `InfoBox` with the steps, then Mapping. With Motion on it adds DSU's address,
    which a tap copies;
  - Android and Mouse & keys: Mapping alone.
- **Motion's switch is in the mapping editor**, not the card: it's a choice about the game's
  controls, beside the rest of them.
- **The status names what's actually up:** "Waiting for a player", "Starting…", or
  "On: gamepad, motion" or "On: mouse, keys", so a device that failed to start is missing from
  it. "· mouse on for P1" or "· mouse off for P2" follows while a player's combo has switched their
  mouse from where it starts.
- **Errors sit in a red line at the foot**: a planned device's failed start, or Shizuku's absence,
  which says what's lost ("buttons and motion go over DSU alone") where DSU carries on. A warning
  for the whole card, such as DSU's slot limit, sits below that.

### Mapping editor

- **A row per target**, its sources in a `MultiSelectDropdown`, sections in `MappingSection` order:
  the console's own, then Android, Mouse, Keyboard.
- **Thrusts and Motion sensitivity open the Motion section**, above Shake and Recenter: they shape the
  motion those rows act on. On Classic, with no rows, the section holds Sensitivity alone.
- **A Gamepad card follows the group layout** in Mouse & keys' mapping, off by default: one switch for
  every player, like Motion.
- **A Motion card follows the group layout** in Eden's and Other emulator's mapping: one
  `SettingSwitch` for every player, since DSU runs for the whole game or not at all.
- **Rumble is a section of its own under Sticks**, holding the strength slider: it describes what
  comes back to the controller, beside what goes out of it. Not for Mouse & keys. Where rumble rides
  the virtual gamepad beside DSU (Wii), an info icon by the section title opens a sheet saying so
  (`ExpandableInfoSection`'s `onInfoClick`).
- **Tapping a row listens first** (`PressToMapDialog`): it collects every button and half-way stick
  push until that player lets go of them all, then replaces the row's sources: one press binds that
  button, several held together bind as a combo ("Home + C"). What was held as it opened is ignored,
  and a rolling stick keeps its first direction. **Choose from list** opens the dropdown, the only way
  to bind several that each fire the row; it lists the row's own combos, to untick, but can't make one. A press
  the row doesn't offer (a stick on Android) is ignored. Live input reaches only the dialog
  (`LiveController`), so the screen doesn't recompose per frame. Android, keyboard and mouse keys
  pause, and the pad and DSU rest, while it's open and until the controller lets go: Android reads the
  pad's B as Back, which would close the dialog rather than bind. So its buttons need a touch.
- **The Wii controller is one untitled `SegmentedChoice`, not switches**, on the Wii console:
  Wiimote, Sideways (lone Joy-Con only) and Classic exclude each other, so two switches
  would offer a combination that can't exist. The options name themselves, so it needs no title. The
  chosen one's description cross-fades beneath it, and Thrusts hides on Classic.
- **Grip is an untitled `SegmentedChoice` above the sections** (Sideways, Upright), for a lone Joy-Con on
  every console but Wii, whose own choice covers it. On Eden and GameCube its description says only
  the pointer and keys turn.
- **Rows start `elementSpacing` below a section's heading**, and a switch or `SegmentedChoice` leads
  the next row by `mappingSwitchBottomPadding`; a choice's description sits `choiceDescriptionGap`
  under it.
- **Each section sits on its own panel**, `SectionBg` rounded inside the card, so scrolling shows
  where one ends and the next begins.
- **Every section starts collapsed**, so the screen opens as a short list of headers, and a changed
  section's teal header shows without opening it.
- **Keyboard lists only the keys in use.** Bound keys, then an "Add a key" `OptionDropdown` of the
  rest; a key added but left on None is gone next visit. Sixty rows of None would bury the few that
  matter. A bound letter adds a `SettingWarning` that the on-screen keyboard hides.
- **Mouse opens on a Use the mouse switch**, the rest expanding beneath it only while it's on, as an
  Output card's setup does: rows for a mouse that isn't up would read as broken.
- **Desk mouse is a `SettingSwitch`, and the hands a titled `SegmentedChoice`.** The desk works by
  itself once a Joy-Con is put down, so it's a switch beside, not a choice against, Stick and Motion;
  a combo cycling into Desk would land on a pointer the hands can't use. The switch shows only for a
  controller with the desk sensor. **In your hands** (Off, Stick, Motion) has its description
  cross-fading beneath; a controller without a gyroscope loses Motion. With both off, a
  `SettingWarning` says nothing moves the pointer rather than blocking the choice. Stick or Motion
  adds **Pointer speed** beneath, and Stick on a two-stick controller a **Pointer stick** row
  (`OptionDropdown`, Left or Right only): a single choice of two sticks, not a list of sources.
- **A mouse clash is a `WarningTip` beside each row's label**, on both sides (Hold to scroll and
  Tab), and a warning icon by the section's title, so a collapsed one shows it. The icon alone: the
  label keeps its colour, so the teal of a change still reads. Tapping the icon floats the clash in
  an amber tip bubble under it; a tap anywhere closes it. A sentence doesn't need a sheet, and unlike
  a tip it ignores **Show tips**: it's a warning ([rule](virtual-gamepad.md#clashes)).
- **Mouse is plain rows**, like Android: few enough to show whole, **Hold to scroll** only on Stick,
  then, while anything points, **Toggle on/off**, then **Toggle Stick/Motion** (with a held pointer, only where Stick and Motion can
  both point) and their shared **Hold for**.
  Tapping it opens `PressComboDialog`, which collects as `PressToMapDialog` does; **Clear** unbinds it. It has no list: a dropdown would tick sources that
  fire alone, which a combo doesn't. Its trigger reads "C + RS", "Hold for 1 second" beneath.
- **Menu controls is a combo row in Android** with its description under the label and its own **Hold
  for** once bound, as the mouse combos have.
- **A keys-only mapping says how to map by hand** in its tip, in place of trying another layout:
  another emulator is mapped in its own settings, and the info icon opens DSU's steps. Android's
  tip says its buttons and sticks can be remapped here, since an Android game can't remap a pad. Like every tip it hides with **Show tips** off.
- **Switching away from Custom asks first** (`UnsavedMappingDialog`), since a layout is only a name for
  bindings and nothing keeps the old ones. So does the Pro Controller switch, which resets to its grip's
  layout. A group switch asks when any player is Custom. **Don't show
  again** applies only on confirming, so cancelling can't turn it off; **Warn about unsaved mappings**
  in settings turns it back on.

### Landscape

Two-up, to use the wide, short viewport; portrait keeps single columns.

- **Players** — a two-column grid. Detailed players are shrunk to `LandscapePlayerScale` (0.7) by
  `scaleLayout`, which scales the whole controller uniformly and reflows, so a full player fits the
  short height. Compact rows aren't scaled.
- **Output card** — full width, not a cell: its picker and setup need the room, and
  its mapping button is labelled. The Shizuku card, when shown, sits beneath at full width too.
- **Scanning graphics** — the "Looking for Joy-Con 2" card and sync-button illustration side by side.
- **Action buttons** — Disconnect All left, Scan right; Disconnect keeps its half while Scan is hidden
  during a scan.

An odd trailing item takes a half cell, a weighted `Spacer` filling the other half.

## Components

Shared in `core/designsystem/.../ui/components/`:
- `StatusLine` — a status that cross-fades as it changes, lit in the accent (the Output card)
- `SegmentedChoice` — one of a few options, all in view, any of them lit in the accent (the Wii
  controller choice, the mouse's In your hands). Drawn 40 dp tall, slimmer than a button, as it
  sits among a section's rows; each segment still takes a 48 dp tap
- `OptionDropdown` / `DropdownOption` / `PanelDropdownMenu` — the app's picker: an accented current
  value over a panel of alternatives, each row optionally sub-labelled, dimmed or deletable
- `EmulatorOption` / `EmulatorAutoSetup` — one-tap setup and the mapping button
- `DolphinSetupButton` / `DolphinSetupPhase` / `CloseEmulatorDialog` — staged setup flow
- `SettingSwitch` — a titled, described switch (the settings panel)
- `SettingSlider` / `PercentSlider` / `PercentRangeSlider` — a titled, described slider. Left and
  right change it; up and down move focus on (`passesVerticalFocus`), as a Material slider takes
  every arrow and a d-pad could never leave it
- `InlineSlider` — an untitled slider with its value beside it, for a row's input column. A setting
  that belongs to the rows above (the mouse combos' hold time) hangs under them with a ↳ icon
- `EndDrawer` — a modal drawer from the end edge (the settings panel)
- `ConfirmDialog` · `TextInputDialog` — ask before a change lands, or ask it for a name
- `OptionListDialog` — `DropdownOption`s as a radio list in a dialog, for picking with no screen
  behind it (the widget's pickers)
- `InfoSheet` — help behind an info icon, as a bottom sheet (DSU mapping)
- `ErrorBox` · `WarningBox` · `CopyableCode`
- `ExpandableInfoSection` — a titled section its header expands, with an optional info icon and a
  `warning` icon for a problem inside
- `InfoBox` — an accent note with an exclamation-circle icon, at the top of a screen (mapping tips)
- `HintBubble` — an accent bubble pointing up at a control (the mapping button, under Auto set up; the save button, under a Custom group or player layout)
- `WarningTip` — a warning icon that floats a `HintBubble` in `WarningBg`/`WarningText` beneath it (mouse clashes)
- Tips (`InfoBox`, `HintBubble`) show only while `LocalTips` is visible and pass its `onTap`;
  `ProvideTips` at the root supplies it from **Show tips** and asks before turning them off

## Motion

Minimal and functional: the scroll-away app bar, a fade-through between detailed and compact player cards, and expand/fade
on error boxes and feature-card content. Ease-out curves, no bounce or elastic, and always honour the
system's reduced-motion setting.

- **An `ExpandableInfoSection` opens at full height, fading in, and shrinks to close.** Grown open, a
  D-pad press during the animation focuses a row the page can't yet scroll to, and Compose drops the
  scroll, leaving focus off-screen.
- **`Motion.easeOut()`** is the one spec for new transitions: 220 ms, decelerating. Compose scales it
  by the system's animation setting, so turning animations off makes it instant.
- **Every state change on the Output card moves.** The setup expands in as it's switched on and
  cross-fades between games as the card eases to its new height; the status cross-fades; error lines
  and DSU's slot warning expand in and out.

## Open work

- **Motion with character** — purposeful, reduced-motion-aware transitions for connect and assign
  moments, which the "playful gaming gear" personality still lacks.
- **Density check** — the dual layout at ≤320dp and 200% font scale (needs a device).
