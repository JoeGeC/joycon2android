# Controllers

[← README](../README.md) · [Emulator setup](emulator-setup.md) · [Mapping](mapping.md) · [Settings](settings.md) · [FAQ](../FAQ.md)

Joycon2Android works with Switch 2 controllers, and with third-party ones that speak the same
Bluetooth protocol. Press **SYNC** every time you connect.

## Supported

| | Joy-Con 2 | Pro Controller 2 | NSO GameCube | Mobapad M12 S | NYXI Hyperion 3 / 3 Ultra |
|---|---|---|---|---|---|
| Buttons and sticks | ✓ | ✓ | ✓ | ✓ | ✓ |
| GL / GR paddles | | ✓ | | M1/M2 only as a copy of another button | |
| Analog triggers | | | ✓ | | |
| Rumble | HD | HD | on/off, untested | ? | ? |
| Motion (DSU) | gyro + tilt | gyro + tilt | | ? | tilt only, no gyro |
| Desk mouse | ✓ | | | ? | |
| Motion pointer | ✓ | ✓ | | ? | |
| Stick pointer | ✓ | ✓ | ✓ | ✓ | ✓ |
| Battery | % | % | % | ? | 10 steps |
| Android | 7.0+ | 7.0+ | 7.0+ | 7.0+ | 10+ |

## Third-party notes

Third-party Joy-Cons that copy the Switch 2's protocol are found and connected like genuine ones.
Some use the protocol a Switch 2 console speaks rather than the one the app normally uses; the app
detects these and switches over on its own.

**NYXI Hyperion 3 and 3 Ultra**

- **No gyro.** The controller measures rotation but never sends it, so gyro aiming and the motion
  pointer don't work. Tilt steering does, Mario Kart Wii's included. Tricks and wheelies need a
  rotation, so bind **Shake** to a button for them.
- **Android 10 or newer.** On older Android the controller drops about 30 seconds after connecting.
- **After a drop, press SYNC** and it rejoins the same player in a few seconds.
- The app never pairs with it, so it stays paired to your Switch 2.

**Mobapad M12 S**

- Works as a genuine Joy-Con 2 pair.
- M1 and M2 only reach the app when the Mobapad app maps them to another button. Left blank, they
  send nothing ([#80](https://github.com/JoeGeC/joycon2android/issues/80)).

Another third-party Joy-Con not listed? Try it: if it connects to a Switch 2 over Bluetooth, it may
work. Either way, send a [problem report](../FAQ.md) or open an issue so it can be added here.

## Not supported

| Controller | Why |
|---|---|
| Switch 1 Joy-Con and Pro Controller | They use classic Bluetooth, not the Switch 2 protocol. Pair them in Android's Bluetooth settings instead; they show up as separate gamepads ([#48](https://github.com/JoeGeC/joycon2android/issues/48)) |
| NSO SNES ([#44](https://github.com/JoeGeC/joycon2android/issues/44)), N64 ([#74](https://github.com/JoeGeC/joycon2android/issues/74)) | Not yet: no hardware to test on. Pull requests welcome |
| Third-party controllers that don't copy the Switch 2 protocol | Pair them in Android's Bluetooth settings |
