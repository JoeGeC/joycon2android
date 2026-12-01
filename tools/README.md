# Debug tools

## DSU debug client

`dsu_client.c` subscribes to the app's DSU server and prints live pad state (buttons,
sticks, accel in g, gyro in deg/s). Used to verify wire content and to calibrate IMU
axes against known physical motions.

The server binds loopback, so compile with the NDK and run on-device against localhost
via adb:

  ```sh
  $ANDROID_NDK/toolchains/llvm/prebuilt/*/bin/aarch64-linux-android24-clang \
      -O2 -o /tmp/dsu_client tools/dsu_client.c -lz
  adb push /tmp/dsu_client /data/local/tmp/dsu_client
  adb shell /data/local/tmp/dsu_client 127.0.0.1 60
  ```

The third argument sets the motion print interval; it defaults to a readable 0.25 s, and
`0` prints every packet, which is what differentiating the gravity vector needs.

## Flick measurement

`flick_stats.py` lists each flick in a `dsu_client` capture with its signed pitch, yaw and roll,
for setting `FLICK_RADIANS` from a hand rather than an assumption.

> [!WARNING]
> Its `residual` column still models the retired discriminator (summed `|pitch| + |yaw| + |roll|`
> minus a slew limiter). `DolphinWiimoteConfig` reads raw pitch alone
> ([why](../docs/dsu-motion.md#tricks-and-wheelies)), so go by the pitch figures.

Enable DSU in the app with a single Joy-Con on P1 (slot 0), then capture twice:

```sh
adb shell /data/local/tmp/dsu_client 127.0.0.1 20 0 > flick.log   # ~10 flicks, as if tricking
adb shell /data/local/tmp/dsu_client 127.0.0.1 20 0 > steer.log   # steering hard, as if racing
tools/flick_stats.py flick.log
tools/flick_stats.py steer.log
```

The motion interval must be `0`, or the peaks are averaged away before the file is written.

Three things to read out of it:

- **The interval.** A flick lasts 40–80 ms. At the ~30 ms of a balanced connection it is
  sampled once or twice and its crest is often missed entirely, which no threshold can
  recover; fast motion roughly halves that.
- **The spread across events.** Flicks of the same strength reading very different residuals
  means the stream is catching them at different points, not that the hand varied.
- **The gap between the two captures.** `FLICK_RADIANS` has to sit under twice the weakest
  flick and over twice the strongest steering. If those cross, no threshold will do.

## Axis calibration

1. Capture while performing slow single-axis motions with holds (still → yaw left →
   pitch up → roll right), or any rich motion if direction labels aren't trusted.
2. Static holds anchor the accel frame ([the frames](../docs/dsu-motion.md#motion-frame)).
3. Gyro signs follow from the physics constraint `dv/dt = v × ω` applied to the
   normalized accel vector — fit the 16 sign combinations and break the mirror
   degeneracy with one static-hold anchor. (Done for the right Joy-Con, 2026-06.)

### Checking a gyro sign against gravity

Cheaper than the full fit, and it catches what the pointer cannot: roll turns about the
pointing axis, so a mirrored roll leaves the IMUIR cursor exactly where it is.

Capture *still → one deliberate single-axis turn → still*. Gravity is world-fixed, so
between the two holds its direction in the body frame turns with the controller: for unit
gravity `a0` before and `a1` after, the controller turned about `-(a0 × a1)` by the angle
between them. That axis must point the same way as the gyro integrated over the same
span, `∫ω dt`. Antiparallel means that axis' sign is wrong.

Only pitch and roll are visible this way — yaw turns about gravity itself, which leaves
the vector unchanged, so verify yaw against the pointer's horizontal response instead.

## Release smoke test

`release-smoke-test.sh <apk>` installs an APK with every runtime permission granted, launches
it, and passes once the main screen's Settings button is on screen and the app is still alive.
It prints the crash log and the last UI dump when it fails.

R8 only runs on release builds, so this is the check that catches a release-only crash. CI runs it
on every push and PR (`release-smoke-test` job), and a release needs that job green. Run it locally
to debug a failure:

```sh
ANDROID_SERIAL=emulator-5554 tools/release-smoke-test.sh app/build/outputs/apk/release/app-release.apk
```

Cold-boot the emulator (`-no-snapshot`) if a snapshot left a Maestro driver running: it holds
UiAutomation, so `uiautomator dump` fails and the test times out.
