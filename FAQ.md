# FAQ and troubleshooting

[← README](README.md) · [Controllers](guide/controllers.md) · [Emulator setup](guide/emulator-setup.md) · [Mapping](guide/mapping.md) · [Settings](guide/settings.md)

Not listed? Settings → **Problem report** → **Logs**, then **GitHub**, and attach the file.

## Connecting

| Problem | Fix |
|---|---|
| Controller not found | Hold SYNC until the lights sweep (a press isn't enough after using a Switch), and move closer |
| Not found on Android 11 or older, or a Fire tablet | Turn Location on and allow it for the app. Older Bluetooth scans need it |
| Wrong controller type (stick sideways, no right stick) | Tap the type at the top of its card, pick the right one, then assign it |
| "Connection lost" | Press SYNC and it rejoins the same player. After two minutes it's removed |
| Controller stops responding | Press SYNC and reconnect |
| Controllers drop when a game starts | Tap the yellow banner to let the app run in the background, and exclude it from the game launcher's cleanup |
| The app closes by itself | Send a problem report (above) |
| "Shizuku is not running" | Open Shizuku and start it |
| "Shizuku permission denied" | Shizuku → Apps → allow Joycon2Android |

## Playing

| Problem | Fix |
|---|---|
| Missed presses, or lag further away | Keep **Faster controller updates** on and use 5 GHz Wi-Fi: 2.4 GHz shares the radio with Bluetooth |
| Gamepad doesn't show up in games | Check `adb shell getevent -p` lists "Joy-Con Virtual Gamepad" |
| No rumble on Wii or Switch | Check the player's **Rumble** isn't Off and Shizuku is running, then run **Auto set up** again |
| No rumble in Eden, or the phone vibrates | Run **Auto set up** again, or turn off **Use system vibrator** in Eden |
| No rumble on an AYN Thor or Odin | Switch the Output card off and on |
| Joy-Con mouse doesn't move | The Output card must list "mouse". On the desk, **Desk mouse** must be on: stand the Joy-Con on its rail on a flat, matte surface. In the hands, pick Stick or Motion under **In your hands**. Either way, **Toggle on/off** mustn't have the mouse off |
| Mouse pointer won't move with a Pro, GameCube or third-party Joy-Con | Only a Joy-Con 2 has the desk sensor. Under Mapping → Mouse these controllers move the pointer with a stick, or with Motion if they have a gyroscope: in a game, hold **Toggle on/off** to switch the mouse on |
| Pointer drifts or starts off-screen | Rest the controller for 2 s, then press Recenter |
| Motion pointer creeps on its own | Hold the controller still for 2 s; the app then learns its gyro's offset |
| Battery reads high after a short charge | It settles; it's accurate after a full charge |
| App is in the wrong language | It follows the phone's language (English or Simplified Chinese). On Android 13+, pick one for this app alone in Android Settings → Apps → Joycon2Android → Language |
| No battery or disconnect notification | Turn it on in Settings and allow notifications |
| Widget stops updating on the AYN Thor's second screen | Go Home on the top screen. If it still spins, force-stop Cocoon |

## Emulators

| Problem | Fix |
|---|---|
| No DSUClient device | Check the server address, restart the emulator and open a mapping screen. `adb logcat -s DsuServer` shows connections |
| Emulator won't detect DSU presses | Pick inputs from the list: detection never sees DSU |
| Motion aiming stutters in Eden | Keep **Ignore this device's motion in Eden** and **Faster controller updates** on |
| Tilting the device moves the aim in Eden | Turn on **Ignore this device's motion in Eden** |
| HOME or Capture does nothing in Eden | Eden only reads them from Player 1 ([why](docs/dsu-motion.md#eden-reads-home-and-capture-from-player-1-only)) |
| Twitchy sticks in Dolphin | Run **Auto set up** again. Pro Controller: map it in Dolphin first, then run it once |
| Home does nothing with a game on the TV (AYN Thor) | Use Home on a controller, bound in the mapping's **Android** section, with Shizuku running. Android ignores the Thor's own Home button there ([why](docs/virtual-gamepad.md#home-from-a-tv)) |
| B opens Dolphin's menu, or Home leaves Dolphin | Run **Auto set up** again. To leave with Home, bind it in the mapping's **Android** section ([why](docs/virtual-gamepad.md#buttons-dolphin-leaves)) |
| MotionPlus tutorial replays every boot (Dolphin) | Set `MPLS.MOVIE` in `Wii/shared2/sys/SYSCONF` with Dolphin closed ([why](docs/dsu-motion.md#motionplus-tutorial-replays)) |
