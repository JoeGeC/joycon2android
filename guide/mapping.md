# Mapping

[← README](../README.md) · [Emulator setup](emulator-setup.md) · [Settings](settings.md) · [FAQ](../FAQ.md)

Open the editor from the gamepad button beside **Auto set up** (**Mapping** for other choices). Each
connected player has a card: tap one for its bindings. Mappings are per player and per console.

## Binding

- **Tap a target**, then press the button or push the stick (past half-way) you want
  and let go. It replaces the old binding, and the controller buzzes.
- **Combos**: hold several together, then let go, and the target needs all of them, such as Home for
  the right stick click and Home + C for Back. While a combo is held, its buttons don't do their own
  jobs. Press them together: a button used in a combo waits a moment (0.05 seconds) for the rest
  before acting alone. For Eden and Dolphin, run **Auto set up** again after mapping a game's button.
- **Choose from list** lets one target take several sources: any of them fires it.

## Layouts

- Each player starts from a layout. Picking one resets their changes.
- After any change the card reads **Custom**, and teal marks what differs from the closest layout.
  Change it back and the layout's name returns.
- **Save** (beside the name) keeps the mapping as a layout for anyone holding the same controller.
  Deleting a layout keeps everyone's buttons; they just read **Custom**.
- **Group layout** at the top sets and saves everyone at once. It only offers layouts that fit
  someone connected. A grip only some controllers fit, such as **Mario Kart Wheel**, gives the rest
  the same game's other grip. A saved group remembers who held what and stays greyed out until
  those players are back.

On Eden, a lone Joy-Con is a real left or right Joy-Con. On Dolphin, or with **Pro Controller** on,
it's a sideways Pro Controller so every button works
([why](../docs/virtual-gamepad.md#why-theyre-set-up-as-pro-controllers)). A GameCube controller has
its own layouts, with Z on Z and analog L/R in Dolphin.

Layouts on the Wii console:

| Layout | For |
|---|---|
| Wii | The Wii Remote's arrangement: the trigger is B, 1 and 2 under the thumb |
| Joy-Con | The same with the Joy-Con's B as B, 1 and 2 on the shoulders, Recenter on the stick click. On GameCube: Recenter on Y, − on X |
| Mario Kart Wheel | A sideways lone Joy-Con steering by **tilt**, as in Mario Kart 8: 2 accelerates, 1 brakes, SR hops, SL throws an item |
| Mario Kart Nunchuck | Remote and Nunchuk, steering by **stick**. A pair splits it across hands; a lone Joy-Con plays both, with C and Z on its rails |
| Classic Controller | A Classic Controller, buttons where a Pro Controller has them. The only way to use a Pro or GameCube controller on Dolphin (Wii) |

## Console options

| Option | Where | What it does |
|---|---|---|
| **Sideways / Upright** | Lone Joy-Con, all but Wii | Whichever way you hold it. Turns the pointer (stick or motion), keyboard keys and scrolling to match, and in Android the menus too. Upright, buttons act as printed. Eden and Dolphin games keep their own grip |
| **Pro Controller** | Eden, lone Joy-Con | Off: Eden sees a real Joy-Con, which some games need (Super Mario Party Jamboree). On: a sideways Pro Controller, for games that reject the Joy-Con or read it upright (Moving Out). **Pro Controller (ZL/ZR)** layouts put SL/SR on ZL/ZR. Resets that player's buttons; run **Auto set up** again and restart Eden |
| **Wii controller** | Wii | **Wiimote**, **Sideways** (lone Joy-Con, for tilt-steering games) or **Classic**, which still points for menus. The layout sets it; you can override it |
| **Thrusts** | Wii, Motion | On for games that measure a push (Wii Play Billiards). Off for swings, or Wii Sports Golf putts too hard. Not with Classic |
| **Motion sensitivity** | Wii, Motion | 50–200%, scales swings and shakes but not tilt. 110% suits Wii Sports; 100% is unscaled |
| **Motion** | Eden, Other emulator | Turns gyro over DSU on or off for everyone. On Eden, run **Auto set up** again |
| **Rumble strength** | Rumble | Off to 100% of what the controller can safely do; starts at 20%. A GameCube controller's motor is on or off. On Dolphin (Wii), run **Auto set up** again after turning it on or off |

Saved layouts remember all of these.

## Android, keyboard and mouse

These never reach the game, and need Shizuku running.

- **Android**: bind **Home**, **Back** or **Screenshot** to a button or combo. Home always leaves the game.
  On an AYN Thor that includes a game on the TV: it pauses, and the TV shows your launcher.
  An upright left Joy-Con has no B, so bind Back to get around menus.
- **Menu controls** (in Android): hold its combo to move around Android and the emulator's own menus,
  and hold it again to go back to the game, which sees nothing meanwhile. The D-pad or left stick
  moves, A or the stick click selects, B or − goes back. On a lone left Joy-Con, held either way, the
  right button selects, the bottom one goes back and the stick moves. Unbound to start; **Hold for** sets how long.
- **Voice typing** (in Android): hold its button to dictate into the text box you're typing in, and keep
  holding until the text shows; let go to get your keyboard back. It listens through whichever mic Google voice typing normally uses.
  Needs **Speech Services by Google**: if it's missing, tap **Get it** under the row.
- **Keyboard**: **Add a key** binds a button or stick direction to a key (arrows, Enter, Esc, Space,
  letters, digits, F1–F12, Shift, Ctrl, Alt). A stick presses at half tilt. While a letter is bound,
  Android hides the on-screen keyboard: tap **Other** on the letter to bring it back.
- **Mouse**: **Use the mouse** (on for Mouse & keys, off elsewhere), then what moves the pointer.
  Both can be on:
  - **Desk mouse** (Joy-Con 2 only, on by default): stand a Joy-Con 2 on its rail and slide it like a
    mouse, even in an emulator. The buttons only leave the game while the Joy-Con stands on the desk.
  - **In your hands**: what points while you hold the controller.
    - **Off**: nothing. Where the desk can't point (a Pro, GameCube or third-party Joy-Con), Stick is
      the default instead.
    - **Stick**: **Pointer stick** (left by default; a lone Joy-Con uses its own, turned to match how you hold it) moves the pointer,
      as fast as **Pointer speed** says. Hold **Hold to scroll** (ZL on a pair, the button in A's
      place on a sideways Joy-Con) and push the stick any way to scroll, sideways too. If the
      **Scroll** rows sit on another stick, that stick scrolls only while Hold to scroll is held, or
      always if it's None.
    - **Motion**: point the controller (a pair's right Joy-Con) to move the pointer, flat or
      raised. Set a lone Joy-Con to **Upright** to point it like a remote.
      **Pointer speed** sets how far it goes for a turn. Hold **Hold to pause pointer** (ZL on a
      pair, the button in A's place on a lone Joy-Con) to stop it while you re-aim. A click holds the
      pointer still for a moment so it lands where you aimed; keep holding to drag. Hold still for a
      couple of seconds after connecting so it stops drifting.

  Put a Joy-Con down on the desk and it takes over the pointer; pick it up and your hands point
  again. Motion needs a controller with a gyroscope, and the screen only offers what the held
  controller has.

  Clicks default to R, ZR and RS (L, ZL and LS on a left Joy-Con). With your hands Off the right
  stick scrolls (the left on a left Joy-Con).
- **Toggle on/off**: hold it while playing to switch that player's mouse on or off: the desk and the
  pointer in your hands together, so it's also the quick way to stop a desk Joy-Con that wakes by
  mistake. With your hands Off it starts on. With Stick or Motion it starts on in Mouse & keys and
  off in a game: hold the combo to hand the whole controller to Android, so the game sees nothing
  until you hold it again. Want the desk in a game while the game keeps the controller? Set your
  hands to Off. Starts as **C** (**Capture** on a left Joy-Con); tap it and hold new buttons to change it.
- **Toggle Stick/Motion** (on a controller that can do both): hold it to flip between Stick and Motion,
  which also switches the pointer on. Unbound to start. The Output card says when you've switched.
- **Hold for**, under the combos, sets how long both are held: from Tap up to 2 seconds (1 second is the
  default), in tenths of a second. The game never sees a combo held, only a quick tap when you let go
  early, so pick buttons it rarely uses. On Tap the game never sees it at all. Restarting the app
  puts every pointer back where its layout starts.

The keyboard and mouse turn on by themselves once a mapping uses them.
