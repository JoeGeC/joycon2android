# Emulator setup

[← README](../README.md) · [Mapping](mapping.md) · [Settings](settings.md) · [FAQ](../FAQ.md)

## Auto set up

Pick Eden or Dolphin on the Output card and tap **Auto set up**. The app writes the emulator's
controller config, then offers to start it: emulators only read their config at startup.

| Playing | What it writes |
|---|---|
| Eden, Eden Nightly | buttons, sticks and rumble on the virtual gamepad; motion over DSU while **Motion** is on |
| Dolphin (GameCube) | buttons, sticks and rumble; analog L/R on a GameCube controller |
| Dolphin (Wii) | buttons, sticks and motion over DSU; rumble from the virtual gamepad |

Each installed Eden build is its own choice on the Output card.

> [!NOTE]
> - Run **Auto set up** again after changing players or updating the app.
> - Emulators rewrite their config when they exit, so let the app close an open one first.
> - It needs Shizuku. Some devices block writing into another app's `Android/data`: use
>   [manual setup](#manual-setup) if it fails.

## Motion (DSU)

- The DSU server is at `127.0.0.1:26760`, for emulators on the same device.
- Players 1–4 get motion, on slot N−1. A pair streams from its right Joy-Con, and its left one too
  when a slot is free.
- Rest each controller for about 2 s at the start. The gyro recalibrates whenever it's still.

> [!TIP]
> With the gamepad and DSU both on, an emulator sees each controller twice. Map buttons from the
> gamepad, and pick DSU inputs from the list: press-to-detect only ever grabs the gamepad.

## Manual setup

Android emulators' press-to-detect never sees DSU inputs, so pick them from the input list. The info
button on the Eden, Dolphin (Wii) and Other emulator mapping screens has these steps and the server
address to copy.

<details>
<summary><b>DSU input names</b></summary>

DSU uses DS4 names. SL, SR and C aren't streamed, except that a lone Joy-Con's SL/SR arrive as the
shoulder buttons its body lacks.

| Button | DSU name | Button | DSU name |
|---|---|---|---|
| A | `Circle` | B | `Cross` |
| X | `Triangle` | Y | `Square` |
| L / R | `L1` / `R1` | ZL / ZR | `L2` / `R2` |
| − / + | `Share` / `Options` | LS / RS | `L3` / `R3` |
| Home | `PS` | Capture | `Touch Button` |
| D-pad | `Pad N/S/E/W` | Sticks | `Left X±/Y±`, `Right X±/Y±` |

</details>

<details>
<summary><b>Eden</b></summary>

1. In Eden's controller settings, turn on motion and the UDP controller, and add `127.0.0.1:26760` as
   a server.
2. Point each player's buttons, sticks and motion at the UDP controller. A pair has two motion
   inputs: the second reads the left Joy-Con's own slot.

</details>

<details>
<summary><b>Dolphin (Wii)</b></summary>

1. Create `Android/data/org.dolphinemu.dolphinemu/files/Config/DSUClient.ini` containing exactly:

   ```ini
   [Server]
   Enabled = True
   Entries = Joycon2:127.0.0.1:26760;
   ```

2. Restart Dolphin and open **Wii Remote N → Emulated**. A `DSUClient/<slot>/Joycon2` device appears
   once Dolphin's DSU client starts: open a mapping screen or a game first.
3. Map buttons from the input list (long-press → Advanced Mapping).
4. Under **Motion Input**, map the accelerometer, the gyroscope and **Recenter** (press it while
   aiming at the screen centre to bring the pointer back). A pair maps name to name. A single
   Joy-Con streams in its sideways grip, so map it back to the remote's body:

   | Dolphin input | Pair | Left Joy-Con | Right Joy-Con |
   |---|---|---|---|
   | Accelerometer Up / Down | `Accel Up` / `Down` | same | same |
   | Accelerometer Left / Right | `Accel Left` / `Right` | `Accel Backward` / `Forward` | `Accel Forward` / `Backward` |
   | Accelerometer Forward / Backward | `Accel Forward` / `Backward` | `Accel Left` / `Right` | `Accel Right` / `Left` |
   | Gyroscope Pitch Up / Down | `Gyro Pitch Up` / `Down` | `Gyro Roll Right` / `Left` | `Gyro Roll Left` / `Right` |
   | Gyroscope Roll Left / Right | `Gyro Roll Left` / `Right` | `Gyro Pitch Up` / `Down` | `Gyro Pitch Down` / `Up` |
   | Gyroscope Yaw Left / Right | `Gyro Yaw Left` / `Right` | same | same |

   The remote's nose is then the shoulder edge, so aim R/ZR (or L/ZL) at the screen. Set **Total
   Yaw** to about 60: Dolphin's default 25 clamps the cursor after ±12.5° of turn.

   **For sideways-remote games** (Mario Kart Wii and its Wheel), which both **Mario Kart** layouts
   write for you:

   - Give a **right** Joy-Con the *left* column, or the wheel steers backwards. Aiming then moves to
     its tail.
   - **Turn the D-pad a quarter**: the source you'd bind to Up goes on **D-Pad/Right**, Right on
     Down, Down on Left, Left on Up.
   - For **tricks and wheelies**, append
     ``+ pulse(<flick>, 0.6) * max(sin(timer(0.15) * 6.2832), 0) * 50`` to **IMUAccelerometer/Up**,
     where `<flick>` is ``(\`Gyro Pitch Up\` / 9) & not(pulse(\`Gyro Pitch Down\` / 9, 0.4))``,
     then the same on **/Down** with Up and Down swapped
     ([why](../docs/dsu-motion.md#tricks-and-wheelies)). Dolphin's **Shake** group doesn't land
     tricks, but you can bind **Shake** to a button.

5. **Only for games that measure a push**, like Wii Play Billiards: under **Swing**, set **Forward** to
   ``($n = timer(1000), $d = clamp(($n - $l) * 1000, 0, 0.1) / 0.03, $l = $n, $s = $s + clamp((`Accel Forward` - `Accel Backward`) - $s, 0 - $d, $d), (`Accel Forward` - `Accel Backward`) - $s)``,
   **Range** to 7% and **Dead Zone** to 20%. For a single Joy-Con, use the pair its nose reads above
   (`Accel Right`/`Left` on a right Joy-Con, the other way round sideways). Leave it empty for other
   games, or Wii Sports swings read too strong ([why](../docs/dsu-motion.md#thrusts)). Don't use
   Dolphin's `smooth()` here ([why](../docs/dsu-motion.md#high-pass-without-smooth)).
6. **Pair only:** under **Nunchuk → Motion Input**, map each accelerometer entry to the left Joy-Con's
   slot, e.g. `` `DSUClient/3/Joycon2:Accel Up` ``: the highest slot no player uses (3 with one player).

> [!WARNING]
> Leave Dolphin's **Sideways Wii Remote** off with this mapping: it rotates motion a second time.

</details>
