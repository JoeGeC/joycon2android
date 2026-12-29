# Joycon2Android

[![Latest release](https://img.shields.io/github/v/release/JoeGeC/joycon2android)](../../releases/latest)
[![Downloads](https://img.shields.io/github/downloads/JoeGeC/joycon2android/total?cacheSeconds=3600)](../../releases)
[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](#what-you-need)
[![License: GPL-3.0](https://img.shields.io/github/license/JoeGeC/joycon2android)](LICENSE)
[![Support on Ko-fi](https://img.shields.io/badge/Ko--fi-support-FF5E5B?logo=kofi&logoColor=white)](https://ko-fi.com/joestechprojects)

Use Nintendo Switch 2 **Joy-Con 2**, **Pro Controllers** and the **NSO GameCube controller** on
Android: as gamepads in any app, and with motion in emulators.

Android can't pair these from its Bluetooth settings, since they speak their own BLE protocol.
Joycon2Android connects to them itself and gives each player an ordinary gamepad.

**[Setup](#setup)** · **[Controllers](guide/controllers.md)** · **[Emulator setup](guide/emulator-setup.md)** · **[Mapping](guide/mapping.md)** ·
**[Settings](guide/settings.md)** · **[FAQ](FAQ.md)** · **[Credits](CREDITS.md)**

## Features

- **Up to 8 players**: a sideways Joy-Con, a pair, a Pro or a GameCube controller each, GL/GR paddles
  included.
- **A gamepad per player** that every app sees, so multiplayer just works, with HD rumble.
- **Motion for emulators** over DSU (cemuhook) for players 1–4.
- **One-tap setup** for Eden and Dolphin.
- **Custom mapping** per player and console, including keyboard keys, mouse clicks, Android's Home,
  Back and Screenshot, and hold-to-talk voice typing.
- **Joy-Con mouse**: stand a Joy-Con 2 on its rail, push any controller's stick, or point it, to move Android's pointer.
- **Home-screen widget and Quick Settings tile** to reconnect without opening the app.
- **Third-party Joy-Cons** that copy the Switch 2 protocol, such as the NYXI Hyperion 3 and Mobapad
  M12 S. See [supported controllers](guide/controllers.md) for what each one can do.

## Setup

### What you need

- Android 7.0 or newer, with Bluetooth LE
- [Shizuku](https://shizuku.rikka.app/) for the virtual gamepad and auto setup. DSU motion works without it.

> [!IMPORTANT]
> Press **SYNC** every time you connect. Only a Switch 2 can wake a controller with a button press
> ([why](docs/protocol.md#why-sync-is-needed-every-time)).

### 1. Install

1. Install the APK from the [latest release](../../releases/latest). Allow **Nearby devices**.
2. Install Shizuku from [Google Play](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api)
   or [GitHub](https://github.com/RikkaApps/Shizuku/releases) and start it:
   - **Wireless debugging** (no root): Developer options → Wireless debugging, then pair from
     Shizuku's notification.
   - **ADB:** `adb shell sh /storage/emulated/0/Android/data/moe.shizuku.privileged.api/start.sh`
   - **Root:** tap Start.

### 2. Connect

1. Hold **SYNC** on the controller and tap **Scan**.
2. Assign each controller to a player in the app, or with a combo: **L** on one Joy-Con and **R** on
   another for a pair, **SL + SR** for a sideways Joy-Con, **L + R** on a Pro or GameCube controller.
3. Wrong type? Tap the type at the top of its card and pick the right one. **Auto** goes back to what
   it reports.

The **widget** (long-press the home screen → Widgets) scans, picks the game and switches layouts
without opening the app. Each player gets back the mapping they last had.

To scan without leaving a game, add the **Scan Joy-Con** tile: swipe down twice, tap the pencil
and drag it in. Once a controller is connected, the app's notification has a **Scan** button too.

### 3. Pick what you're playing

The **Output** card turns on once a player is assigned. Grant Shizuku permission the first time.

| Playing | Runs | Setup |
|---|---|---|
| **Eden** | virtual gamepad, motion over DSU | [**Auto set up**](guide/emulator-setup.md) |
| **Dolphin (GameCube)** | virtual gamepad | [**Auto set up**](guide/emulator-setup.md) |
| **Dolphin (Wii)** | buttons and motion over DSU, rumble from the virtual gamepad | [**Auto set up**](guide/emulator-setup.md) |
| **Other emulator** | virtual gamepad and DSU (Azahar, Cemu…) | [in the emulator](guide/emulator-setup.md#manual-setup) |
| **Android games & apps** | virtual gamepad (`Joy-Con Virtual Gamepad <N>`) | none. Try the **Xbox** layout if A/B feel swapped |
| **Mouse & keys** | virtual keyboard and mouse (Winlator, GameHub…) | none |

Without Shizuku only DSU runs: no rumble, keys or mouse. Each game keeps its own mapping, and the app
stays connected in the background while its notification shows.

Next: [set up your emulator](guide/emulator-setup.md), or [change the mapping](guide/mapping.md).
Stuck? See the [FAQ](FAQ.md).

## Feedback and contributing

Planned work is on the [project board](https://github.com/users/JoeGeC/projects/2). Found a bug or
want something? [Open an issue](../../issues/new/choose). To contribute, start with
[CONTRIBUTING.md](CONTRIBUTING.md) and the [developer docs](docs/README.md).

## License

[GPL-3.0](LICENSE). If you find this useful, you can support development on
[Ko-fi](https://ko-fi.com/joestechprojects).

## Disclaimer

Not affiliated with, endorsed by, or sponsored by Nintendo. Joy-Con, Nintendo Switch and GameCube are
trademarks of Nintendo. The BLE protocol was reverse-engineered by the community from their own
hardware; this project contains no Nintendo code.

Claude (Anthropic's AI assistant) was used in building this project, directed and reviewed throughout
by a professional software and Android engineer.
