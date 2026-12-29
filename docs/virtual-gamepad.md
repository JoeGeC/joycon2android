# Virtual gamepad

How each player becomes a system gamepad, and why emulator bindings look the way they do.

## uinput

Each player's gamepad is a Linux uinput device, so it can declare rumble (`FF_RUMBLE`), which
Android then offers apps as two vibrators. The [mouse](#mouse) and [keyboard](#keyboard) are UHID
devices.

- **`uinput_relay.c`** (`app/src/main/cpp`) — a native binary that creates the device and writes its
  events. It runs as the shell user (`u:r:shell:s0`), which can open `/dev/uinput`.
- **`UinputRelay`** — launches the relay through a `PrivilegedShell`, sends the device's setup, then
  event batches; reads rumble back. `PrivilegedAccess` supplies the shell via Shizuku's
  `IShizukuService.newProcess()`.
- **`GamepadEvents`** — turns a `PlayerState` into the pad's whole state as evdev events. Linux drops
  a repeated value, so only changes reach Android.
- **`GamepadManager`** — owns one relay per player and sends a frame per controller packet.

`BUS_USB`, generic IDs `0x1234:0x5678`, version 1 (the [mouse](#mouse) `0x5679`, the
[keyboard](#keyboard) `0x567A`). Nintendo's IDs would have `hid-nintendo` claim a UHID device and
reject it. A uinput device has no `uniq`, so Android's `UniqueId` for the pad is empty.

**Why not UHID with a rumble driver.** `hid-generic` has no force feedback. The kernel's
rumble-capable HID drivers (`hid-microsoft`, `hid-playstation`, `hid-sony`) bind only their vendor's
IDs and layouts, and the PlayStation ones read feature reports at probe that we would have to answer.

### uinput relay

Messages on stdin, each a little-endian `u32` length then that many bytes; length 0 shuts down.
The first byte is the kind:

| Kind | Body |
|---|---|
| `1` setup | `u16` bus, vendor, product, version; name and phys, each a `u8` length then bytes; `u16` key count, `u16` codes; `u16` axis count, per axis `u16` code and `s32` min, max, fuzz, flat, resolution; `u8` rumble effects (0 = none) |
| `2` events | `u16` count, per event `u16` type, `u16` code, `s32` value. The relay adds `SYN_REPORT`. |

On stdout: `OK` once the device exists, then `R <strong> <weak>` (0–65535 each) whenever the rumble
changes.

- **The relay keeps each effect's length.** A uinput device has no `ff-memless`, so nothing else
  stops an effect whose length runs out; the relay does, and reports the change.
- **Overlapping effects play as the strongest of each motor.**

Each assigned player gets its own device, `Joy-Con Virtual Gamepad <N>`, named by player number.
Emulators address it by enumeration rank instead: with P1, P2 and P4, P4 is the third pad,
`Android/3/Joy-Con Virtual Gamepad 4` ([Device identity](#device-identity)).

## Mouse

`Joy-Con Virtual Mouse` is one UHID device, shared by every player, with three buttons, a wheel and
a horizontal wheel (AC Pan, which Linux reads as `REL_HWHEEL` and Android as `AXIS_HSCROLL`, + right).
`PrivilegedDevicePolicy` keeps it up while Shizuku runs and the [output](architecture.md#output)
plans it: the mapping, for some player, has **Use the mouse** on (`JOYCON_MOUSE_KEY`).
Unset, it's on for Mouse & keys alone; stored only where it differs, so a body still matches its
layout. Off, that player's Joy-Cons move no pointer and their mapped clicks are dropped
(`ObserveJoyconMouseSetupsUseCase`); the editor hides the section's rows.

**One mouse, three inputs to it.** Clicks and scroll come from each player's **Mouse** mapping. Two
settings under the switch move the pointer, and both can be on:

| Setting | Stored | Moves the pointer | Offered |
|---|---|---|---|
| **Desk mouse** | `MOUSE_DESK`, unset = on | a Joy-Con 2 standing on a surface; lifting it stops it | a controller with the [sensor](protocol.md#mouse-0x100x17) (`canMovePointer`) |
| **In your hands**: Off | `MOUSE_POINTER` (`HeldPointer`) | nothing | always |
| Stick | | the [pointer stick](#stick-pointer) | always |
| Motion | | the [motion source's gyroscope](#motion-pointer) | a controller whose motion source measures rotation (`canPointWithMotion`): any but a console-protocol one |

`PointerOptions` holds what a controller offers. Unset, the held pointer is Off where the desk can
point and Stick where it can't (`PointerOptions.resolve`), as a body is a shape: a genuine pair and a
Mobapad M12 S pair share one mapping. A stored choice the controller can't make falls back to the
stick. `entryFor` stores whatever unset reads as empty, so a body keeps matching its layout. The
editor offers only what the held controller has, and everything for a body no one holds.

**The desk wins while a Joy-Con is on it** (`MouseModes.deskHasPointer`): the held pointer waits, as
sliding a Joy-Con turns its gyro and the motion pointer would fight the sensor. The stick stays
withheld from the game meanwhile.

`mouseDefaults` sits under every layout, as the console default does, so every body starts bound and
a layout's own mouse bindings win:

| Target | Left Joy-Con | Anything else |
|---|---|---|
| Left click | L | R |
| Right click | ZL | ZR |
| Middle click | LS | RS |
| Scroll up/down/left/right | left stick | right stick; a pair's left on Stick |
| Hold to scroll | Down | ZL on a pair, Pro or GameCube; X on a right Joy-Con |
| Hold to pause pointer | Down | ZL on a pair, Pro or GameCube; X on a right Joy-Con |
| Pointer stick | — | left; a lone right Joy-Con has only its own |
| Toggle on/off | Capture | C |

`mouseDefaults` takes the stored held pointer, so on Stick a pair's scroll sits on the stick that
points. The two holds share a button, as scroll acts only on Stick and pause only on Motion; a lone
Joy-Con's is the button in A's place when held sideways. WASD + Mouse leaves both unbound, since each of those buttons already presses a key or scrolls there, and points
with the right stick, as the left walks. On a lone Joy-Con it also leaves Scroll left/right unbound,
as the default scroll stick walks.

Scroll left/right a layout leaves unset follow its resolved Scroll up
(`withSidewaysScrollBesideVertical`): that stick's left and right, or None beside a button or None.
A layout saved before they existed, with up/down moved onto the pointer stick, then scrolls
sideways there too, not on the console default's stick.

A Joy-Con no player holds clicks and scrolls with fixed defaults on the surface (`JoyconMouse`):

| Input | Mouse | Notes |
|---|---|---|
| X/Y counters | REL_X / REL_Y, one count a unit | always; the change since the last report, int16-wrapped; +Y is towards the player, down the screen |
| L, R | primary button | unheld Joy-Con only |
| ZL, ZR | secondary button | unheld Joy-Con only |
| Stick Y | wheel | unheld Joy-Con only; rate set by tilt, up to 20 detents/s past a 25% dead zone, timed by the packet clock. No pan: on its rail the stick's X points up and down |

**On a surface** means the distance reading says so ([sensor](protocol.md#mouse-0x100x17)) **and**
the Joy-Con stands on its rail; lifted, it is a plain controller again.

- **Distance alone mistakes a hand for a desk.** AYN Thor, 2026-10-23, a pair held to play: fingers
  round the rail read as a surface in 1–2 s bursts, moving the pointer and taking the stick for the
  wheel. So `JoyconMouse` also wants raw accel x, which reads +1 g on whichever axis points up, at
  ≥ 0.71 g away from the rail (−x on a left Joy-Con, +x on a right): within 45° of rail-down. A
  grip leaves x level, and a sideways hold turns the rail up.
- **A held Joy-Con clicks only through its player's mapping**; a row cleared to None clicks nothing.
  An unheld one reaches no game, so its defaults need no withholding.
- **What the mouse spends, the game never sees.** Mapped actions are withheld by their
  `HeldKeyRouter`, like [keyboard keys](#keyboard).
- **Mapped actions act while the controller is the mouse** (`MouseRouting.clicks`): with the mouse
  [on](#mouse-on-and-off), whenever a held pointer points, and while one of the player's Joy-Cons is on
  a surface (`restsOnDesk`; both hands of a pair count, so the held hand can click for the one on the
  desk). Otherwise the buttons go back to the game. Mouse & keys, which has no game to hand them to,
  acts whenever the mouse is on.
- **One report a packet.** A report's buttons replace the last's, so `MouseMix` adds the mapped
  frame to the surface Joy-Cons', the pointer sticks' and the motion pointers' before pushing.
- **Movement is summed, never conflated.** A pad report replaces the last; a mouse delta skipped is
  lost, so `PendingMouseFrame` adds deltas up until the relay writes.
- **A mapped scroll steps once on press, then every 100 ms while held** (`RepeatingScroll`, one per
  axis, by uptime), whatever a stick's tilt.
- **A click lands where the pointer is.** Games that capture the mouse (most PC games under
  Winlator) read the clicks alone.
- **A separate device, not a collection on the pad.** Pointer axes on the gamepad's evdev node would
  have Android class it as a mouse too.
- Only `PacketParser` (Joy-Con 2, `Side.LEFT`/`RIGHT`) fills the sensor; Pro, GameCube and
  console-protocol controllers have none.
- **Faster controller updates** counts the mouse as an output, doubling its report rate.
- `UhidOutput` owns the shared-device lifecycle for the mouse and the [keyboard](#keyboard).

### Stick pointer

While the player's held pointer is Stick and on, `PointerStickRouter` reads the pointer stick into
`StickPointer` and takes the whole stick from the pad and DSU.

| Body | Pointer stick |
|---|---|
| Pair, Pro, GameCube | **Pointer stick** (`MOUSE_POINTER_STICK`, `LEFT` or `RIGHT`, default left) |
| Lone Joy-Con | its own, turned to its [grip](#grip) |

`MOUSE_POINTER_STICK` stores `LEFT`/`RIGHT`, not a `StickSource` name, which
`withLegacyStickRoutesExpanded` would expand as an old whole-stick route.

- **Speed from tilt.** 15% dead zone (radial), then counts/s = (tilt past the dead zone)² × 2000 ×
  **Pointer speed** (`MOUSE_POINTER_SPEED`, 10–100%, default 50%). Timed by uptime, not the packet
  clock, as console-protocol reports carry none; a gap counts as at most 100 ms.
- **Fractions carry over**, so a slight lean still creeps; they reset at rest.
- **Hold to scroll** (`MouseAction.SCROLL_HOLD`) gates the scroll rows (`MouseModes`):

  | Scroll rows on | Hold to scroll bound | Hold to scroll None |
  |---|---|---|
  | the pointer stick | while held, the stick scrolls instead of pointing | the stick never scrolls |
  | anything else | they scroll only while held | they always scroll |

  On the pointer stick each axis with a scroll row on it turns its own wheel, Y the wheel and X the
  pan (`ScrollAxes`), at the desk wheel's rate (`StickWheel`: 25% dead zone per axis, up to 20
  detents/s); the whole stick stops pointing either way. Elsewhere it steps as a
  [mapped scroll](#mouse) does. Dropped with no held stick, where it means nothing.
- **The pointer stick only points.** Other mouse rows bound to it are dropped (`MouseModes.actingBindings`).

### Motion pointer

While the player's held pointer is Motion and on, and no Joy-Con of theirs is on the desk,
`MotionPointerRouter` feeds each new report from the
player's motion source (a pair's right Joy-Con, else whichever it has) into `MotionPointer`. It takes
nothing from the pad; in a game the [pad rests](#mouse-on-and-off) anyway.

- **One sample a report.** A pair's frame comes with either Joy-Con's report, so a sample repeats;
  the router skips a packet id it has seen.
- **Bias off first.** Its own `GyroCalibrator` ([gyro bias](dsu-motion.md#gyro-bias)), kept for the
  router's lifetime, so a fresh controller drifts until it has been still ~2 s.
- **Pointing axes, not the DSU wire's** (`PointerMotion`): pitch about raw x, yaw about raw z (out of
  the face), roll about −y (out of the tail); `up` is the raw accel, which points away from the ground.
  A lone Joy-Con held [sideways](#grip) is turned first, by the DSU stream's own turn
  (`SidewaysMotion.turned`): vertical is pitch about the controller's own axis, which the grip moves.
- **Horizontal is player space** ([GyroWiki](http://gyrowiki.jibbsmart.com/blog:player-space-gyro-and-alternatives-explained)):
  the turn's size is |(yaw, roll)| and its sign the turn about gravity, squeezed to zero past ±60° from
  it (relax factor 2, as JoyShockMapper). So it turns the same held flat, upright or between.
  Vertical is pitch, local. Without an accel reading, plain yaw.
- **Tremor is tightened, not cut**: below 5 °/s the rate scales by speed / 5, so a still hand's shake
  cancels while a slow aim still moves.
- **Gentle acceleration**: the gain rises linearly from 1× at rest to 2× at 75 °/s (GyroWiki's
  example), so a flick crosses the screen and slow aiming stays fine.
- **Counts** = degrees × 100 × **Pointer speed** (the same `MOUSE_POINTER_SPEED`, default 50%: ~50
  counts a degree). Fractions carry over.
- **Timed by the report rate, not each arrival.** Reports bunch up behind a late one, so each sample
  counts the running average gap (5% a sample, gaps capped at 50 ms), starting at 7.5 ms. Neither
  protocol has a usable clock here: the console one's packet id is a report counter.
- **Hold to pause pointer** (`MouseAction.PAUSE_HOLD`) stops it while held, to re-aim as a mouse is
  lifted. Dropped off Motion.
- **A click holds it still for 150 ms** from the press of a left, right or middle click, as pressing a
  button turns the controller. The window outlasts a tap's release and restarts on a double-click's
  second press; a click held longer drags.
- **Signs confirmed by hand** with Joy-Con 2 on an AYN Thor (2026-12-14). If another controller
  reads backwards, flip it in `MotionPointer` (horizontal) or `PointerMotion` (pitch), and record it here.

### Clashes

One source may fire several device keys on purpose ([Home and Enter](#keyboard)), so overlaps are
marked, never held back. `mouseClashes` reports only those that hurt while a held pointer the layout
can reach points (`PointerOptions.reachable`: its own, and the other with Toggle Stick/Motion bound):

| Clash | Effect |
|---|---|
| A keyboard or Android key on the pointer stick | pointing types |
| Hold to scroll on a source another keyboard key, Android key or mouse row uses | scrolling presses it |
| Hold to pause pointer, on Motion, the same | pausing presses it |

The game's own bindings on the same stick or button don't count: mouse mode takes those from the game
on purpose. Nothing clashes with the held pointer Off, where none of them acts. The editor puts a warning icon on every row
involved (`mouseClashMessages`).

### Mouse on and off

Each player switches their own mouse while playing with two combos, both
[device key](#android-keys) targets so a grip switch and layouts keep them, and both held for **Hold for** (`MOUSE_MODE_HOLD`, in ms, 0–2000
in steps of 100, unset = 1000; 0 is Tap, acting on the first frame the combo is whole). Each buzzes
as a mapped press does.

| Combo | Key | Default | Does |
|---|---|---|---|
| **Toggle on/off** | `MOUSE_MODE` | C (Capture on a left Joy-Con) | switches the whole mouse, desk and held pointer together, on or off |
| **Toggle Stick/Motion** | `MOUSE_POINTER_SWITCH` | none | flips it between Stick and Motion, and switches it on |

| In your hands | Starts | On means |
|---|---|---|
| Off | on | the desk points, if Desk mouse is on; mapped actions act only while a Joy-Con is there |
| Stick, Mouse & keys | on | the pointer stick and the desk point, and mapped actions act, always |
| Stick, any other game | off | the same, and the game loses the whole pad until switched back |
| Motion | as Stick | the gyroscope points instead of the stick |

One switch covers both, so a false desk reading has a quick way off. A held pointer starts off in a
game, as it takes the pad; the desk alone takes nothing, so it starts on, as Desk always did. The
cost: in a game with Stick or Motion, the desk can't be on while the game keeps the pad; set the
hands to Off for that.

`MouseModes` holds the rule, and `MouseCombo` pairs each combo with its `MouseComboAction`. The
Output card's status names players the combos have away from where they start: "· mouse on for P1",
"· mouse off for P2", "· motion pointer for P1".

- **The toggle sets on or off, not a flip.** Switched on, a mouse stays on through a change of
  layout or game, even where the new one starts off.
- **Toggle Stick/Motion offers only for a held pointer where both can point** (`PointerOptions.canSwitch`);
  elsewhere the editor hides it and `MouseModes.actingCombos` drops it. A flip back to the layout's own pointer
  leaves the status.
- **A combo inside a longer one holds too**, so when both hold the longer acts.
- **Only while Use the mouse is on and something can point** (`MouseModes.canToggle`). Every layout
  binds a toggle (`mouseDefaults`), so elsewhere a held C would buzz and change nothing; there the
  game keeps it.
- **Off**, `MouseRouter`, `PointerStickRouter` and `MotionPointerRouter` skip the player, so no
  pointer, and their mapped mouse actions are dropped, so those buttons and the stick reach the game
  again. Other players' mice carry on.
- **A combo acts only held whole** (`HoldCombo`): every source down at once. Its value joins source
  ids like any target's, but they're ANDed, not ORed; each running console's combo is kept whole.
- **On, a held pointer in a game takes the whole pad** (`PadRest`): every button, stick and trigger
  rests on the pad and DSU, even while the desk has the pointer. The player is driving Android, and a
  pad button nothing reads [falls back](#buttons-and-keycodes) to Home, Back or select; on Android's
  own screens nothing reads them. Mouse & keys keeps the pad, as it's the player's on purpose.
- **A combo never reaches the game while held** (`MouseComboHoldback`), so C can't select on the way
  into mouse mode. Let go before it changes anything, it reaches the game as a one-packet tap: a combo
  bound to a game button loses its hold and arrives late. The default, C, has no game use. On Tap a
  combo always acts, so it never reaches the game.
- **Acts once a hold.** Latched until a source lifts, so holding on doesn't act again.
- **Not saved.** A player who leaves, or a relaunch, starts as their layout does.
- Like other device keys they wait while the mapping editor listens for a press.

### Pointer on TV

Android alone picks the display a mouse is on; a UHID device can't. AYN Thor, Android 13, firmware
1.0.0.377, 2026-12-29:

- **The TV mirrors the top screen until an app opens on it.** Then it's a display of its own, and the
  pointer stays on the top screen (display 0). Peanuts opens its game there.
- **`force_desktop_mode_on_external_displays` makes Android prefer another display**, but it chooses
  only when a display changes, and keeps its choice after the setting goes off.
- So `PointerMoveScript` turns the setting on, makes the second screen one pixel shorter, puts the
  size back, then turns the setting off. In that order: resizing with it off sends the pointer back.
- **Never left on.** An empty TV would show the launcher's second home, not the mirror.
- **Never while mirroring.** The pointer would go to the second screen.
- **A relaunch or replug undoes it**, and the TV's display id is new after each replug. `TvPointer`
  checks as the player points, at most every 3 s, in one `dumpsys input`.
- **A move that didn't work isn't retried** until the TV mirrors again or is replugged.
- **An interrupted move is put right** by the script's own trap, or by `UnfinishedMove` when Shizuku
  is next up.
- A device already in desktop mode, or with a custom second-screen size, is left alone.

## Menu controls

A combo in the mapping's Android section (`MENU_CONTROLS`, unbound by default) hands a player's whole
controller to menus, Android's or an emulator's own, until held again. `MenuControls` runs before every
other device key; `MenuKeys` says what presses what.

| Controller | Sends |
|---|---|
| D-pad, or the left stick past half tilt, one direction at a time | arrow keys |
| A, stick click | Enter |
| B, − | Back |
| Home | Home |

- **Through the [keyboard](#keyboard), not the pad.** Pad buttons would reach a running game, and what
  they mean there is the emulator's config. Pad and DSU buttons rest meanwhile, and so does the
  player's mouse. A game that reads a keyboard still sees the keys. A held arrow repeats, as Android
  does for any keyboard.
- **A lone Joy-Con follows its [grip](#grip) on every console**, Eden included: buttons are read as the
  sideways or upright pad has them. A lone left Joy-Con has no D-pad to spare in either: its right
  button is A and its bottom one B as held, and the stick moves.
- **Held for its own Hold for** (`MENU_CONTROLS_HOLD`, as the [mouse combos](#mouse-on-and-off)').
  Withheld while held, and played as a one-frame tap if let go early.
- **Off without the keyboard** (no Shizuku), so nobody is stuck in it; unbinding the combo ends it too.
  Not saved: a player who leaves starts in the game.
- The Output card says "· menu controls for P1" while it's on.

## Keyboard

`Joy-Con Virtual Keyboard` is one UHID device shared by every player, up while Shizuku runs and the
[output](architecture.md#output) plans it (`PrivilegedDevicePolicy`): Mouse & keys, or a mapped
keyboard key, Android key or menu controls combo. It carries the mapping's **Keyboard** keys, and the
[Android keys](#android-keys) the pad does not, in place of the shell.

| Report | Bytes | Carries |
|---|---|---|
| ID 1, Keyboard | modifiers (Ctrl, Shift, Alt), reserved, 6 key slots | keyboard keys; Screenshot as `0x46` Print Screen → `KEY_SYSRQ` |
| ID 2, Consumer | bit 0 AC Home, bit 1 AC Back | Home and Back, as on the pad |

- **Two descriptors, one up at a time.** The key slots span `0x1E`–`0x65`, past the letters, until a
  binding on either output's console uses a letter; then `0x00`–`0x65`. `KeyboardOutput` swaps
  devices when `KeyboardDeclarationPolicy` reports the change.
- **Keys are positions.** `KeyboardUsages` sends HID usages, which Android reads through the system
  layout, so on AZERTY the `Q` binding types `A`.
- **Buttons and stick directions, withheld like Android keys.** `HeldKeyRouter` runs after
  `AndroidKeyRouter`, each output withholding what its own console's mapping binds. It reads what is
  held from the state before any key withholding, so one button bound to Home and Enter fires both.
- **A stick key presses at half tilt and releases below 35%**, so one resting near the threshold
  doesn't chatter. Diagonals hold both keys.
- **A bound direction is cut at centre for the game**, its opposite passed through, so binding only
  up to W leaves down on the stick.
- **Directions are read in the hardware's own axes** (`PlayerSticks`). The mapping stores them as the
  player holds the controller, so a sideways [grip](#grip)'s are turned back from the rail-up frame
  when parsed (`hardwareDirection`).
- **Six keys at once**, the boot-keyboard limit; Screenshot takes a slot. Modifiers don't.
- **Coming and going changes Android's configuration** (`keyboard`, `keyboardHidden`, `navigation`;
  the mouse too). `MainActivity` declares those in `configChanges`. AYN Thor, 2026-10-23: without
  it, each output-mode switch relaunched the activity and cut its animations.

AYN Thor, Android 13, 2026-10-23:

- **Print Screen takes a screenshot here**, unlike on the pad. Home, Back and Screenshot all fire,
  bound with either output.
- **A letter key hides the on-screen keyboard.** Android classes a keyboard with `KEY_Q` as
  alphabetic (`ALPHAKEY`, `KeyboardType: 2`) and Gboard stays hidden, even with
  `show_ime_with_hard_keyboard` on. So the key slots start at `0x1E` (`1`), past the letters;
  with no `KEY_Q` it is `KeyboardType: 1` and Gboard shows.
- Keys felt as quick as the pad's, with the gamepad or DSU alone. Not timed.
- Binding a letter swaps to the letters device (`ALPHAKEY`) and hides Gboard; clearing it swaps back
  and Gboard returns. Bound buttons reach the keyboard and never the pad.

## Buttons and keycodes

The codes are the ones Linux's HID layer gives a HID Game Pad's buttons, which the app's emulator
configs are written against. Android's `Generic.kl` names each code; `GamepadEvents` gives each
button the code whose keycode carries its own name:

| Button | Code | Keycode | Button | Code | Keycode |
|---|---|---|---|---|---|
| A | `BTN_A` | 96 `BUTTON_A` | ZL | `BTN_TL2` | 104 `BUTTON_L2` |
| B | `BTN_B` | 97 `BUTTON_B` | ZR | `BTN_TR2` | 105 `BUTTON_R2` |
| Capture | `BTN_C` | 98 `BUTTON_C` | − | `BTN_SELECT` | 109 `BUTTON_SELECT` |
| X | `BTN_X` | 99 `BUTTON_X` | + | `BTN_START` | 108 `BUTTON_START` |
| Y | `BTN_Y` | 100 `BUTTON_Y` | Home | `BTN_MODE` | 110 `BUTTON_MODE` |
| GL | `BTN_Z` | 101 `BUTTON_Z` | LS | `BTN_THUMBL` | 106 `BUTTON_THUMBL` |
| L | `BTN_TL` | 102 `BUTTON_L1` | RS | `BTN_THUMBR` | 107 `BUTTON_THUMBR` |
| R | `BTN_TR` | 103 `BUTTON_R1` | GR | `BTN_0` | 188 `BUTTON_1` |
| | | | C | `BTN_1` | 189 `BUTTON_2` |

- **Capture and GL** take `BUTTON_C` / `BUTTON_Z`, the two slots with no Switch equivalent.
- **A controller with analog triggers moves its shoulders:** ZL/ZR onto L1/R1, the trigger clicks onto
  the stick clicks ([below](#analog-triggers)).
- **GR and C sit past the gamepad range.** `BTN_A`–`BTN_THUMBR` is 15 codes; the next, `0x13F`, has
  no keycode, and the Switch 2 controllers have 17 buttons. Firmware that re-publishes pads (see
  [Device identity](#device-identity)) forwards only keys it knows, so it may drop these two.
- **Triggers are Brake (left) and Accelerator (right)**, never reversed. On Android 14+ these arrive
  as `AXIS_LTRIGGER`/`AXIS_RTRIGGER` with compat copies as `AXIS_BRAKE` (23) and `AXIS_GAS` (22);
  Android 7–13 report only 23 and 22. Re-publishing firmware synthesises `L2`/`R2` from those axes —
  reversed, a ZR pull arrives as L2.
- **A button no app handles falls back to a key** (`Generic.kcm`): A, Capture, GL, GR, C, + and the
  stick clicks to `DPAD_CENTER` (select), B to Back, X to Delete, Y to Space, − to Menu, Home to Home.
  An app can't change it: a device's own map lives in `/system`, `/vendor` or `/data/system`.
  So Back and Home work around the device, and leak into a game that leaves them unread
  ([Dolphin](#buttons-dolphin-leaves)).
- **D-pad** is the hat (`AXIS_HAT_X` 15, `AXIS_HAT_Y` 16), one direction winning a conflict. Sticks
  are axes 0/1 (left) and 11/14 (right). Eden's config uses numeric keycodes; Dolphin's uses names (`Button L2` = ZL,
  `Select` = −, …).

## Axes

The values Linux's HID layer (`hid-input.c`) gives the same axes on a HID Game Pad, so Android's
dead zones match a HID pad's: a gamepad axis gets fuzz `(max − min) >> 8` and flat `(max − min) >> 4`.

| Axis | Code | Range | Fuzz | Flat | Resolution |
|---|---|---|---|---|---|
| Left stick | `ABS_X`, `ABS_Y` | ±32767, up negative | 255 | 4095 | 0 |
| Right stick | `ABS_Z`, `ABS_RZ` | ±32767, up negative | 255 | 4095 | 0, 11921 |
| ZL / ZR | `ABS_BRAKE`, `ABS_GAS` | 0–255 | 0 | 15 | 0 |
| D-pad | `ABS_HAT0X`, `ABS_HAT0Y` | −1–1 | 0 | 0 | 0 |

`ABS_RZ`'s resolution is what a HID descriptor declaring the hat (unit degrees) before the sticks
leaves on it.

## Rumble

An app vibrates the pad; the relay reports each motor's strength, and `GamepadManager` hands it to
`ControllerRumble` (`:app`), which plays it on the player's controllers as
[HD rumble](protocol.md#hd-rumble): strong on the low band, weak on the high. A GameCube controller's
motor is [on or off](protocol.md#gamecube-rumble).

**Rumble strength** is a per-player slider in the mapping editor's Rumble section: the share of the actuator's safe
maximum ([SDL's cap](protocol.md#hd-rumble)) a game's full rumble reaches, 0–100% in steps of 5,
default 20%. `ControllerRumble` scales the game's rumble by it for the output's console. It is a
mapping entry (`RUMBLE_PERCENT`), so layouts carry it; the default is stored empty, so a body left
there still matches its layout, and a shipped layout resets it. A grip switch keeps it. Offered on every console
but PC, which has no pad to rumble.

- **Dolphin** lists the pad's vibrators as `Motor 0` and `Motor 1`; setup writes
  ``Rumble/Motor = `Motor 0` `` to each section it builds, and to a hand-made Pro Controller section
  without one. GameCube rumble arrives as on/off pulses of 15–200 ms at 49152.
- **Eden** sends rumble to the pad unless a player's `use_system_vibrator` is on, which is its default
  for player 1 and vibrates the phone instead; setup writes `player_<n>_use_system_vibrator=false`.
- Confirmed in Dolphin (GameCube) and Eden on an AYN Thor, Android 13, with a Joy-Con 2 pair,
  2026-10-29.
- Destroying a pad stops its rumble.
- **AYN's Odin/Thor firmware hides the pad** and republishes it ([below](#device-identity)), and the
  copy has no vibrators. It skips a pad created while the system setting
  `no_create_gamepad_button_layout` is `1`; a pad already created keeps its node. So
  `AynPadRepublishing` sets it to `1` before each pad, where it reads `0`.
- **Left at `1`, the built-in pad disappears**: the firmware removes it when a pad arrives and doesn't
  recreate it, so the handheld's own buttons die until an app switch resets the setting. So it goes
  back to `0` 1 s after the last pad, which brings the built-in pad back. Too soon and our pad is
  swapped after all: reset at once it was, 0.1 s later it wasn't. AYN Thor, Android 13, 2026-12-29.

### Rumble over DSU

DSU carries no rumble, so a game played over DSU rumbles through the pad, which is up whenever
Shizuku is.

- **Dolphin (Wii)**: setup points each remote it writes at the player's pad,
  ``Rumble/Motor = `Android/<id>/Joy-Con Virtual Gamepad <n>:Motor 0` `` (`DolphinWiimoteConfig.withRumble`).
  Buttons, sticks and motion stay on DSU. Turning rumble on or off changes what it writes, so it
  needs setting up again.
- **Eden** rumbles only the device a player's buttons are bound to, so setup binds every player's
  buttons and sticks to the pad (`EdenGamepadConfig.bindToPads` over `EdenDsuConfig.merge`) and leaves
  motion on DSU. With motion off it writes the pad alone and unbinds the DSU motion it wrote
  (`EdenDsuConfig.withoutMotion`).
  Splitting just the buttons Eden routes rumble through (D-pad Right and A) onto the pad was rejected:
  one device per player for buttons.
- A player whose pad isn't enumerated at Auto set up keeps all-DSU bindings and gets no rumble.

## Android keys

Each player's mapping, per console, has an **Android** section: buttons bound to Home, Back or
Screenshot act as the device's own keys and never reach the game. `AndroidKeyRouter` applies the
mapping of the [output's](architecture.md#output) console, while it runs. A key the pad does not
send goes through the [keyboard](#keyboard), which a bound Android key brings up, or the shell while it is down (set Off).

| Key | Virtual gamepad | DSU only |
|---|---|---|
| Home | `KEY_HOMEPAGE` → `HOME` | keyboard, Consumer AC Home |
| Back | `KEY_BACK` → `BACK` | keyboard, Consumer AC Back |
| Screenshot | keyboard, `0x46` Print Screen → `KEY_SYSRQ` | same |

The shell's `input keyevent`, once per press, stands in for the keyboard only if it failed to come up.

- **Withheld before either output.** `KeyBindings.withheldFrom` drops bound buttons from the
  player's input as the controller reports it, so the same rule covers sideways Joy-Cons and both
  outputs. Android keys take buttons only.
- **Home and Back ride the pad when it runs**, even for a DSU binding, so a key bound on both
  screens fires once.
- **The shell is the slow path.** AYN Thor, Android 13, 2026-10-12: `input keyevent` took 50 ms to
  1.5 s and twice hung; the pad's keys are immediate, and so are the keyboard's.
- **Screenshot skips the pad.** Retroid Pocket Nova, Android 13, 2026-10-09: a Keyboard `0x46`
  Print Screen usage on the pad took no screenshot; on the [keyboard](#keyboard) it does.
- **Android handles `HOME` itself** and never passes it to the app in front, so a bound Home always
  leaves the game. With the game on a TV that takes [more](#home-from-a-tv).

### Home from a TV

AYN Thor, Android 13, firmware 1.0.0.377, 2026-12-29:

- **Android ignores Home while an app on the TV has focus**: it wants a home screen on that display,
  and only desktop mode allows one there.
- So as Home goes down with a TV connected, `HomeFromTv` runs `LeaveTvCommand` in the shell, straight
  from the app's APK with `app_process`. `LeaveTv` hides the TV's app, moves it to the top screen,
  sends Home there, then shows the app again. It stays stopped behind the launcher, which the TV mirrors.
- **Hidden before it's moved.** Moved awake, Peanuts sends its game back to the TV within a second.
  Reopened from the launcher it does the same, which is how the game returns.
- **Android gets its Home too**, as ever: only the shell can tell whether an app is on the TV.
- **The launcher's own page on the TV is left alone.**
- **An app left hidden** by a killed command is shown again when Shizuku is next up (`UnfinishedMove`).
- **The handheld's own Home button isn't covered**: the app never sees it.

## Voice typing

Held, `VOICE_TYPING` swaps the device's keyboard for Google's voice typing IME, which starts
listening on its own; released, it puts the keyboard back. The app records nothing: mic, headset
routing and recognition are the IME's.

| Step | Shell (Shizuku) |
|---|---|
| Press | `settings get secure default_input_method` (kept), `ime enable` and `ime set` the voice IME |
| Release | `ime set` the kept keyboard, unless it was the voice IME |

- **The voice IME** is `com.google.android.tts/…voiceime.VoiceInputMethodService`, in Speech
  Services by Google. No keycode or public intent opens a keyboard's own mic button.
- **Swapping in starts dictation.** Pixel 9, Android 17, 2026-12-15: `ime set` took 229 ms and the
  IME listened without a tap, then said "Didn't catch that" after silence.
- **Not on every device.** AYN Thor, 2026-12-15: no Speech Services and no recognition service, so
  the Voice typing row warns while bound, and its **Get it** opens its Play Store page
  (the web page without a store app).
- **Press and release are queued**, so a quick release can't overtake its press.
- **Buttons only**, like Android keys, and withheld from the game the same way.

## Buttons Dolphin leaves

Dolphin takes a pad key only if a binding read that input in the last second
(`dispatchKeyEventNative`, `ACTIVE_INPUT_TIMEOUT`); any other key falls back to Android. An unread B
is Back, which opens and closes Dolphin's in-game menu (held, stops emulation), and an unread Home
leaves Dolphin. So setup makes Dolphin read the pad's buttons, and the pad holds back a Home it can't:

| Playing | Pad buttons |
|---|---|
| Wii | Each remote button binds the pad's button as well as DSU's (`` `PS` \| `Android/<id>/Joy-Con Virtual Gamepad <n>:Mode` ``), for every [written](dsu-motion.md#dolphin-wii-remote-mapping) remote with a pad up at setup. Sticks stay on DSU |
| GameCube | Bound as mapped. An unbound Home (a pair's default) is held back (`UnreadHome`) |

- **Only while a game runs.** Dolphin's game list and other apps still get Back and Home, and with
  Dolphin's menu open it passes every key on, so B closes the menu.
- **Home is held back** on either console when the mapping binds nothing to what the pad sends as
  Home, for a player setup writes; a Pro Controller's section is the player's own. Bound in the
  [Android section](#android-keys), Home still goes Home.
- **Only bound buttons are read.** Any other but Home still takes its [fallback](#buttons-and-keycodes)
  mid-game. Until Auto set up writes the pad's bindings, a Wii Remote reads DSU alone.
- Confirmed in Dolphin (Wii and GameCube) on an AYN Thor, Android 13, with a Joy-Con 2 pair,
  2026-12-09: B and Home did nothing mid-game.

## Chords

A source may be several buttons and stick directions held together (`MappingSource.Chord`), its parts'
ids joined by `+`. Players see it as a combo. Any target takes one, beside or instead of single
sources; the hold combos ([mouse](#mouse-on-and-off), [menu controls](#menu-controls)) keep their own
`|` form and timing.

`ChordFrames` finds held chords before anything else reads the frame. `ChordPresses` withholds their
parts and puts the chord's id in `PlayerState.heldChords`:

- **A chord's button waits 50 ms before acting alone**, so Home bound to one thing and Home + C to
  another don't both fire. Let go sooner, it plays as a one-frame tap. Only buttons in a chord wait; a
  stick never does, as holding back its travel would jolt it.
- **Whole, it takes its parts until each is let go**, so releasing one first doesn't fire the other.
  A part already acting alone stops.
- **The longest held chord wins** over one inside it.

| Target | How the chord reaches it |
|---|---|
| Android, keyboard, mouse and Android game targets | `KeyBindings` reads `heldChords` |
| Eden and Dolphin targets | a carrier: one pad button the mapping leaves free (`chordCarriers`) |

- **Why a carrier.** Eden binds one input per target and can't AND two. Setup writes the carrier in the
  chord's place (`withChordsCarried`) and `PlayerChords.carriedBy` presses it, so pad, DSU and both
  config generators see an ordinary button.
- **Carriers come from the mapping alone**, in a fixed order, so setup and play agree. Changing a game
  target's binding may move them, so it needs Auto set up again, as any binding does.
- **Never Home, GR or C** ([Home](#buttons-dolphin-leaves) is held back unread; GR and C lack names in
  Dolphin and may be [dropped](#buttons-and-keycodes)). The carrier's own button does nothing in the game.
- **None free, the target stays unbound.** It takes a mapping with nearly every button bound twice.

## Android games

An Android game can't remap a pad, so with **Android games & apps** picked the app applies the
mapping itself: `AndroidPadLayout` builds what the pad sends from the player's `Console.ANDROID`
mapping, whose targets are the pad's own buttons and sticks (`PadButton`, `PadStick`). Every other
game gets the pad unmapped, since Auto set up writes the mapping into the emulator.

- **As labelled** (`AndroidMapping`, the default) puts each button on the pad button its grip sends
  unmapped (`emittedFor`), so the pad sends what it always has. A test holds every button of every
  body to that.
- **Upright** and **Upright (Xbox)** are the same two for a lone Joy-Con held [upright](#grip).
- **Xbox** swaps A/B and X/Y. Android games follow Xbox positions, A at the bottom,
  where Nintendo prints B, so as labelled the face buttons feel swapped.
- **A whole stick stays analog** (`wholeEmittedStick`), a sideways Joy-Con's still turned; directions
  bound any other way push the stick to the gate.
- **ZL/ZR pull the triggers** wherever they're bound, except on a controller with
  [analog triggers](#analog-triggers), whose triggers keep their own travel.
- Sources are read as the controller reports them, as [Android keys](#android-keys) are, after those
  keys are withheld.

## Dolphin stick calibration

Dolphin setup writes `Main Stick/Calibration = 100.00` and `C-Stick/Calibration = 100.00` for each
stick it binds, keeping any `Calibration` the section already has. Setup leaves a Pro Controller
player's section to the player, so there it only adds both calibration keys, and only to a section
that already exists.

- **Uncalibrated, Dolphin passes the stick straight through:** a full ±1.0 tilt becomes GameCube ±127.
  A real pad's gate stops near ±101 (main) and ±92 (C-stick), so every push lands about a quarter
  further than on hardware, and walking or fine aiming is hard.
- **Calibrated to a full circle,** Dolphin maps the rim onto its `Gate Size` octagon: 79.37 (main)
  and 72.21 (C-stick) by default, averaged from genuine controllers.
- Dolphin for Android has no Calibrate button, and nothing else sets it. Sources: Dolphin's
  `GCPadEmu.h` and `StickGate.cpp`, and Dolphin PR #8963.
- Confirmed on a Retroid Pocket Nova with NSO GameCube controllers, 2026-10-11: walking and scope
  aiming feel like an original controller.

## Sideways Joy-Cons

### Why they're set up as Pro Controllers

Eden doesn't translate a sideways Joy-Con. For a `JoyconLeft` / `JoyconRight` npad it copies the raw
button bits and only sets an `is_horizontal` flag; on a real Switch the game's own `nn::hid` does the
rotation. Eden also masks an npad by type — a `JoyconLeft` has no A/B/X/Y at all, a `JoyconRight` no
D-pad or left stick.

So a single Joy-Con with the [Pro Controller](#single-joy-con) switch on, or on Dolphin, is
configured as a **Pro Controller**, rotated on our side. It loses the single-Joy-Con icon but every
input works in every game. Dolphin's GameCube pad has no sideways concept either, so
`DolphinGcpadConfig` binds the same rotated inputs.

### `SidewaysMapper`

Left Joy-Con turned 90° counter-clockwise, right 90° clockwise, as on a Switch:

| | Left Joy-Con | Right Joy-Con |
|---|---|---|
| Stick | `(4096 − rawY, rawX)` | `(rawY, 4096 − rawX)`, reported as LS |
| Button cluster → faces | Right → X, Down → A, Left → B, Up → Y | Y → X, X → A, A → B, B → Y |
| SL / SR | R / ZR | L / ZL |

- The cluster lands on **real face buttons, never the hat**. A sideways Joy-Con has no D-pad, and
  anything that binds a hat axis without its sign (Eden's press-to-detect does) can't tell left from
  right.
- **SL/SR fill the shoulders the body lacks** — a left Joy-Con already has L/ZL — which is why a
  single Joy-Con's `button_l` isn't keycode 102 on both sides. ZL/ZR get no default: held sideways,
  the body's own shoulders point away from the player.
- **A left Joy-Con's − is the Pro Controller's +** in both sideways layouts: a lone Joy-Con has only
  one of the two, and games pause on +.

Motion is turned too, but for DSU only — see [dsu-motion.md](dsu-motion.md#sideways-joy-cons).

### Grip

How a player holds a lone Joy-Con (`Grip`: Sideways, the default, or Upright). A mapping entry (`GRIP`
= `UPRIGHT`), so each console has its own and layouts carry it; Sideways is stored empty.

| | Follows |
|---|---|
| Stick and motion pointers, and stick directions bound to keyboard keys or mouse actions | the grip, on every console but Wii, where the [Wii controller](dsu-motion.md#wii-controller) says it (`deviceKeysHeldSideways`) |
| Pad and motion: Android games, another emulator, Mouse & keys | the grip (`Console.padFollowsGrip`) |
| Pad and motion: Eden, Dolphin | nothing: setup writes their config against a fixed pad. Eden has its [Pro Controller](#single-joy-con) switch |

- **Upright passes the body through** (`UprightMapper`): cluster as printed, so a left Joy-Con's is the
  hat, and SL/SR on the shoulders the body lacks. The stick isn't turned but is reported as the left
  one on either side, since Android navigates with the left stick only.
- **An upright left Joy-Con has no Back.** Its stick click and Capture select by Android's fallback
  ([keycodes](#buttons-and-keycodes)); Back needs an [Android key](#android-keys) binding or [menu
  controls](#menu-controls).
- `UprightJoycons` (`:app`) marks `PlayerState.upright` before device keys are routed, and `GameFrames`
  clears it where the pad doesn't follow.
- **Switching moves a shipped Android layout** to the new grip's (`AndroidGripLayouts`), as the two
  bind different buttons, keeping device keys and rumble. A custom mapping keeps its buttons. The
  Upright layouts set the grip themselves.
- **Press to map** reads a stick in the frame its target uses: `gameHeldSideways` for the game's own.

### Single Joy-Con

Eden's default for a lone Joy-Con: it reaches Eden as itself and the game rotates it, as on a Switch.
The Eden mapping card's **Pro Controller** switch (off by default) sets up the sideways grip instead.

- **The switch is a mapping entry.** `PRO_CONTROLLER` = `true` among the body's bindings
  (`ProControllerEntry`), so layouts, saved sets and matching carry it with no extra store. The two
  grips bind different targets, so flipping it (`SetProControllerUseCase`) applies that grip's
  shipped layout — `SwitchProMapping` (Standard) or `SwitchProSidewaysMapping` (Pro Controller) — keeping the
  Android keys. `SwitchProSidewaysTriggersMapping` is the same grip with SL/SR on ZL/ZR, not L/R.
- **Targets** (`SwitchProTargets`): only the body's own buttons — left: D-pad, L, ZL, −, stick click,
  Capture; right: A/B/X/Y, R, ZR, +, stick click, Home — plus **SL/SR**, which `EdenControls.buttonKey`
  writes to `button_slleft`/`button_srleft` or `button_slright`/`button_srright`. Its one stick is
  `lstick` or `rstick`. The sideways grip offers neither SL nor SR.
- **Eden-only.** `ObserveSingleJoyconBodiesUseCase` reads which bodies are single; `EdenSingleJoycons`
  (`:app`) sets `PlayerState.asSingleJoycon` only on an output whose selected emulator is Eden, and on
  the players handed to the Eden generators. Dolphin keeps the sideways grip.
- **No rotation.** `GamepadState` passes buttons and stick through; a right Joy-Con's stick stays on
  the right-stick axes. `SidewaysMotion` leaves motion alone (`DsuStream.heldSideways` is false).
- **SL/SR ride the shoulders the body lacks** (`SingleJoyconMapper`), the same keycodes the sideways
  grip uses: left SL/SR → R/ZR (103/105), right SL/SR → L/ZL (102/104). The pad's codes are unchanged.
- **Npad type** `LeftJoycon` (2) / `RightJoycon` (3). Eden masks by type, which is why only the
  body's own buttons are targets.
- **Games that need one Joy-Con per player** (Super Mario Party Jamboree's motion games) won't take a
  Pro Controller. Games without single-Joy-Con support refuse a Joy-Con, and some read it upright
  (Moving Out, Eden 2026-10): Eden never rotates a `JoyconLeft`/`JoyconRight` and reports hold type
  `Vertical` unless the game sets `Horizontal`. For those the player turns on Pro Controller.
- **Older mappings** predate the switch and were all sideways. `LegacyGripMigration` (stored
  bindings) and `LayoutJson` (layouts without `format` 2) turn the switch on for them.
- Changing it needs Eden setup run again: the npad type lives in Eden's config.

### Analog triggers

A controller with analog triggers (`ControllerModel.hasAnalogTriggers`, the NSO GameCube controller)
drives `ABS_BRAKE`/`ABS_GAS` with its calibrated L/R travel instead of ZL/ZR
([calibration](protocol.md#analog-triggers)). `AnalogTriggerMapper` moves its other shoulder buttons
so each lands where Android expects that control:

| Button | Codes | Keycodes |
|---|---|---|
| ZL / Z (the ZR button) | `BTN_TL` / `BTN_TR` | `BUTTON_L1` / `BUTTON_R1` |
| L / R click at the bottom | `BTN_THUMBL` / `BTN_THUMBR` | `BUTTON_THUMBL` / `BUTTON_THUMBR` |

Confirmed in Dolphin on a Retroid Pocket Nova (Android 13) with an NSO GameCube controller,
2026-10-13. Eden is untested on hardware.

- **Nothing goes on `BUTTON_L2`/`BUTTON_R2`:** they can follow the trigger axes. Retroid Pocket Nova,
  Android 13, 2026-10-08: with Z on R2, pulling R fired Dolphin's `Button R2` and Z fired nothing.
  The Nova's L2/R2 setting wasn't the cause.
- **The stick-click codes are free to reuse:** the controller has no stick clicks. So no binding of
  its can use LS/RS: `emittedFor` resolves them to nothing for it, and its Switch Pro layout leaves
  the stick-click targets unbound.
- **DSU carries no trigger travel.** Its packet has analog L2/R2 bytes, but `DsuPacketEncoder` fills
  each analog byte from its button, 0 or 255, and this controller's ZL/ZR bits are moved, so L2/R2
  stay 0. Its buttons reach DSU as they reach the pad: ZL/Z as L1/R1, the clicks as L3/R3.

For such a player, Dolphin setup adds ``Triggers/L-Analog = `Axis 23+` `` and
``Triggers/R-Analog = `Axis 22+` ``. Dolphin names Android axes by number, and a trigger has only a `+`
half. Those two ids exist on every Android version the app supports. `Triggers/L`/`R` stay on the
click: while it is held, Dolphin reports the analog value as full.

## Emulator config

- **Dolphin's names** for each Android keycode and hat direction (`DolphinPadInputs`) are
  captured from a real mapping, not derived.
- **Every stick direction is its own Dolphin input**, so a stick target can mix tilts and buttons
  freely without the tilts losing their analog range.
- **Eden nests whole bindings inside one value** for a stick assembled from digital inputs, so
  `EdenControls` escapes their `:`, `,` and `$` as `$0`, `$1` and `$2` — exactly as Eden's own
  `ParamPackage` serializes them.
- **Sources resolve to what the body emits.** The relay rotates a lone Joy-Con
  ([`SidewaysMapper`](#sidewaysmapper)) before anything reaches an emulator, so both generators map a
  chosen source through that rotation.

## Device identity

An emulator addresses a pad by `port` — its enumeration rank, not the player number — plus, for
Eden, a `guid` built from vendor/product IDs. Both are read from the live input-device list on every
setup, never derived: a guessed number binds a config to the wrong device or to none, and a handheld's
built-in controller already occupies the low numbers. A player whose pad isn't enumerated yet is
skipped.

Each emulator counts differently. Each rule below is read from that emulator's source and mirrored
in `VirtualGamepadIdentity`:

- **Dolphin** takes the id in its `Android/<id>/<name>` qualifier from
  `InputDevice.getControllerNumber()`, Android's gamepad enumeration counter.
  `ControllerInterface::AddDevice` prefers `GetPreferredId()`, which the Android backend fills from
  `getControllerNumber()`, falling back to a duplicate-name index only for non-gamepads.
- **Eden** (yuzu lineage) numbers `port` by walking `InputDevice.getDeviceIds()` and counting
  *every* physical game controller it passes, so any built-in pad shifts ours along. In
  `InputHandler.getDevices()` a controller number already registered is skipped but still consumes
  a port, which `edenGamepads` reproduces.

Eden's `guid` is product then vendor ID, each a 16-digit hex half. Some handheld firmware
re-publishes an external gamepad under the built-in controller's IDs. AYN's Odin/Thor line removes
our device's `/dev/input` node and adds a copy with our name and its own IDs (`2020:0111`), keys and
axes, but no rumble. A binding with the wrong guid is silently ignored, so every field of a player's
identity comes from one `InputDevice`: the last match, the republished one where that happens.

Each setup also clears the player's old keys, so a layout or port change can't leave a stale
binding firing on another player's port.
