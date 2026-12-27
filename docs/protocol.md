# Joy-Con 2 BLE protocol

What the app speaks to the controllers, and the Android BLE behaviour it has to work around.

Values come from the confirmed-working macOS implementation,
[Joycon2forMac](https://github.com/seitanmen/Joycon2forMac)'s `Joycon2BLEReceiver.mm`. Where this
disagrees with community READMEs, trust this file.

## Identifiers

| Thing | Value |
|---|---|
| Manufacturer ID (advertising) | `0x0553` (Nintendo) |
| Input service | `ab7de9be-89fe-49ad-828f-118f09df7fd0` |
| Notify characteristic (input packets) | `ab7de9be-89fe-49ad-828f-118f09df7fd2` |
| Write characteristic (commands) | `649d4ac9-8eb7-4e6c-af44-1ea54fe5f005` |
| CCCD descriptor | `0x2902` |

The write characteristic is **write without response**. Writing to the similar-looking `...fdf`
enables a subscription that never delivers data.

## Advertising

Manufacturer data for ID `0x0553` carries:

- **Bytes `[5..6]`** — little-endian product ID: `0x2067` left Joy-Con 2, `0x2066` right Joy-Con 2,
  `0x2069` Switch 2 Pro Controller, `0x2073` NSO GameCube controller. Left, right and GameCube are
  confirmed on hardware. The Pro value comes from community reverse-engineering. The GameCube
  controller is held and decoded as a Pro Controller.
- **Bytes `[10..15]`** — the bonded host's MAC. Holding SYNC zeroes it; a button press on a synced
  controller wakes it into a short reconnect advertisement carrying the address. The scanner only
  accepts a zeroed field, so stray presses on nearby synced Joy-Cons don't flash into the list.

`JoyconAdvertisement.model` uses the Bluetooth name only if the product ID is missing or unknown.
The two halves of the Mobapad M12 Pro advertise `0x2067` and `0x2066` as `Mobapad-M12-Pro-L` and
`Mobapad-M12-Pro-R` (2026-12-17). The IDs let both halves share a player even with `Pro` in each name.

```
pairing:  01 00 03 7E 05 66 20 00 01 00 [00 00 00 00 00 00] 0F ...
wake:     01 00 03 7E 05 66 20 00 01 00 [09 A7 9A 55 E2 98] 0F ...   <- host MAC
```

### Why SYNC is needed every time

A button press only reconnects to the host the controller stored, and Android can't connect as that
host. Measured on genuine Joy-Con 2s (left and right) with an AYN Thor, Android 13, 2026-09-29:

- **The controller accepts the phone as its host.** The [console pairing
  handshake](#console-pairing-handshake) stores it, and the wake advertisement then carries the
  phone's address.
- **It still ignores the phone's connection.** Android starts LE connections from a resolvable
  private address, not the stored one. The controller never answers, and the link drops with `0x3E`
  (GATT status 62), the same as a Joy-Con stored to another host.
- **Android won't connect from its public address.** Setting `bluetooth.core.gap.le.privacy.enabled`
  to `false` from the shell is accepted but ignored on the Thor. A Galaxy S25 (Android 16) refuses it.
- Standard SMP bonding is rejected (drops the link, status 22). Whether a public-address connection
  would also need link-layer encryption with the LTK is untested.

#### Console pairing handshake

This is how a Switch 2 stores itself on the controller. Commands go to the side-specific command
characteristic (`ce49a830-dced-48ae-931e-c8cf88aadbea` left, `65a724b3-f1e7-4a61-8078-a342376b27ff`
right, write without response) as `id 91 01 sub 00 len 00 00` + data, behind 17 zero bytes, after
writing `01 00` to `00c5af5d-1964-4e30-8f51-1956f96bd282`. Replies notify on
`c765a961-d9d8-4d36-a20a-5315b111836a`, echoing `id` and `sub`.

1. `15/01`: `00 02`, the host address byte-reversed, then the same address with its lowest byte
   minus one.
2. `15/04`: `00` + A1 (any 16 bytes). The reply data is a status byte + B1. The LTK is `A1 xor B1`.
3. `15/02`: `00` + A2 (any 16 bytes). The reply is `AES-128-ECB(key = reversed LTK, block = reversed
   A2)`, which proves the key.
4. `15/03` `00`, then `03/07` with the second address + the reversed LTK, then `03/09` to store it.

A lone `15/01` doesn't change the stored host. Pairing replaces the console's entry: SYNC on the
Switch 2 restores it.

## Connection sequence

```
connectGatt(TRANSPORT_LE)
 └ onConnectionStateChange(CONNECTED)
     └ requestMtu(247)
         └ onMtuChanged
             └ discoverServices()
                 └ onServicesDiscovered
                     ├ find write char 649D4AC9..., notify char ...FD2
                     ├ enqueue: write CCCD(...FD2) = ENABLE_NOTIFICATION
                     ├ enqueue: write cmd1 to 649D4AC9... (NO_RESPONSE)
                     └ enqueue: write cmd2 to 649D4AC9... (NO_RESPONSE)
 └ onCharacteristicChanged(...FD2) → parse 63 bytes → emit input
```

Init commands, 12 bytes each, written without response 500 ms apart:

```
Command 1 (buttons/standard):  0C 91 01 02 00 04 00 00 FF 00 00 00
Command 2 (IMU/extended):      0C 91 01 04 00 04 00 00 FF 00 00 00
```

## Packet layout

63 bytes, little-endian. Each controller is its own BLE peripheral with its own notification
stream.

| Field | Offset | Type | Notes |
|---|---|---|---|
| PacketID | 0x00 | uint24 | millisecond clock; a report counter on some controllers ([below](#counter-packet-ids)) |
| Buttons | 0x03 | uint32 | bitmap, below |
| Back paddles | 0x07 | uint8 | Pro Controller only, below |
| Left Stick | 0x0A | 3 bytes | 12-bit X = `val & 0xFFF`, Y = `(val >> 12) & 0xFFF` |
| Right Stick | 0x0D | 3 bytes | same packing |
| Mouse X/Y | 0x10–0x13 | int16 ×2 | running counters ([below](#mouse-0x100x17)) |
| Mouse Unk | 0x14 | int16 | surface reading; saturates when lifted |
| Mouse Distance | 0x16 | int16 | ~150 on a surface, ~3100 lifted |
| Mag X/Y/Z | 0x18–0x1D | int16 ×3 | |
| Battery Voltage | 0x1F | uint16 | volts = raw / 1000 |
| Battery Current | 0x28 | int16 | mA = raw / 100 |
| Temperature | 0x2E | int16 | °C = 25 + raw / 127 |
| Accel X/Y/Z | 0x30–0x35 | int16 ×3 | 4096 = 1 g |
| Gyro X/Y/Z | 0x36–0x3B | int16 ×3 | 48000 = 360 °/s |
| Trigger L | 0x3C | uint8 | analog, GameCube controller only ([below](#analog-triggers)) |
| Trigger R | 0x3D | uint8 | analog, GameCube controller only |

A left Joy-Con's right-stick bytes are garbage, and a right Joy-Con's left-stick bytes are too.

### Counter packet ids

Some controllers count reports in the packet id's low byte, +1 each, without carrying into the next
byte: each wrap reads as a jump of `0xFFFF01`. Seen on a right controller of unknown make (#87, 2026-12).

`PacketCounterDetector` takes eight single steps in a row as a counter: at 7.5 ms or more between
reports, a millisecond clock can't make them. Such a controller has no clock to measure
[lateness](#falling-behind) by, so it never backs off.

### Buttons (uint32 at 0x03)

```
0x80000000 ZL          0x40000000 L           0x00010000 - (Select)
0x00080000 LS          0x01000000 Dpad Down   0x02000000 Dpad Up
0x04000000 Dpad Right  0x08000000 Dpad Left   0x00200000 Capture
0x10000000 SR (L)      0x20000000 SL (L)      0x00100000 Home
0x00400000 Chat (C)    0x00020000 + (Start)   0x00001000 SR (R)
0x00002000 SL (R)      0x00004000 R           0x00008000 ZR
0x00040000 RS          0x00000100 Y           0x00000200 X
0x00000400 B           0x00000800 A
```

A left or right Joy-Con keeps only its own half's bits. A NYXI Hyperion 3 Ultra (#75, 2026-11) sets
each pressed button's bit in both halves (Down with Y, L with R, Capture with Home).

### Back paddles (uint8 at 0x07)

```
0x01 GR                0x02 GL
```

### Mouse (0x10–0x17)

Filled once `CommonSession` selects and enables every feature (mask `0xFF`, which takes in the mouse).
Measured on a left and a right Joy-Con 2 over an AYN Thor, Android 13 (2026-10-16), each held on its
rail edge, with both outputs off (a report every 30 ms) and with one on (every 15 ms). Both sides
read alike:

| Field | Behaviour |
|---|---|
| X, Y | int16 counters that hold still at rest; movement is the int16-wrapped difference between reports. +X is right, +Y towards the player |
| Resolution | ~610 counts/cm (~1550 CPI): a 15 cm slide on the left read ~9,200 |
| Per-report cap | a delta clamps at ±2047: ~1.1 m/s at the 30 ms rate, where a fast slide lost ~17% (+10,800 out, −13,200 on the slow return). At 15 ms the cap is ~2.2 m/s and the same test lost nothing (+12,316 / −12,379, peak 1,659 a report) |
| Distance (0x16) | 117–158 on a desk (~151 at rest); 3083–3321 lifted. X and Y freeze while lifted |
| Unk (0x14) | ~2365 at rest on a desk, ~2620 on a second surface, dips to ~2100 in fast moves, pins at 4607 lifted |

No wrap was seen (X stayed within −3527 to 13625); the counters are int16, so one will wrap in a long session.
Cross-talk between X and Y was ~25% on the left but ~4% on the right, so it is most likely the hand,
not the sensor. The right side's longer slide read ~13,500, consistent with the same resolution. The 15 ms
rate is the high connection priority that **Faster controller updates** requests while an output runs.
What the app does with it: [virtual-gamepad.md](virtual-gamepad.md#mouse).

## Player LEDs

```
09 91 01 07 00 08 00 00 <mask> 00 00 00 00 00 00 00
```

The mask's low nibble lights P1–P4 solid (`0x01`, `0x02`, `0x04`, `0x08`), its high nibble flashes
them (`0x10` … `0x80`). `0xF0`, all flashing, is the controller's default cycling animation.

The controller echoes `09 01 01 07 …` on the command-response characteristic. **A write can be
lost**, so `LedDelivery` resends until the echo arrives, 300 ms apart, five attempts at most; the
echo takes about 50 ms. AYN Thor, Joy-Con 2 pair, 2026-10-30: assigned as the output started, the
left half never echoed a player LED written 35 ms after `requestConnectionPriority`, and stayed on
all four, though it echoed the vibration sample sent straight after. The right half took both.

## Vibration

Stored effects, from [ndeadly/switch2_controller_research](https://github.com/ndeadly/switch2_controller_research/blob/master/commands.md#command-0x0a---vibration):

```
0A 91 01 02 00 04 00 00 <sample> 00 00 00
```

| Sample | Effect | The console's use |
|---|---|---|
| `0x00` | silence, stops a playing sample | |
| `0x01` | low buzz, ~1 s | |
| `0x02` | high buzz, then a beep-beep alarm | Search for controllers |
| `0x03` | soft click-click | connection |
| `0x04` | rising beep-beep | low battery? |
| `0x05` | `0x03`, stronger | |
| `0x06` | short high beep | |
| `0x07` | short higher beep | |

The app plays `0x03` when a controller is assigned to a player, and `0x04` with a low battery warning.

### HD rumble

Free-form rumble, written without response to the controller's vibration characteristic. Layout from
[Nadeflore/switch2-controllers](https://github.com/Nadeflore/switch2-controllers) and DS4Windows'
Switch 2 codec, bit packing and frequencies from SDL's `SDL_hidapi_switch2.c`:

| Controller | Characteristic | Packet |
|---|---|---|
| Joy-Con 2 L | `289326cb-a471-485d-a8f4-240c14f18241` | `00` + group |
| Joy-Con 2 R | `fa19b0fb-cd1f-46a7-84a1-bbb09e00c149` | `00` + group |
| Pro Controller 2 | `cc483f51-9258-427d-a939-630c31f72b05` | `00` + left group + right group |
| Console-protocol clone | the side's command characteristic | `00` + group, the slot before a command |

- **Group**, 16 bytes: `0x50 | counter` (counter 0–15, +1 per packet), then three 5-byte subframes.
- **Subframe**, 40 bits little-endian: bits 0–9 high frequency, 10–19 high amplitude, 20–29 low
  frequency, 30–39 low amplitude. Amplitude runs to `0x3FF`. SDL uses frequencies `0x187` and `0x112`
  and caps amplitude at ~44%.
- **Cadence:** a packet carries ~12 ms. SDL resends every 12 ms while it rumbles, then sends zero
  amplitude to stop.

A virtual gamepad's rumble ([virtual-gamepad.md](virtual-gamepad.md#rumble)) streams through
`RumbleStream`: a packet every 12 ms while either motor is on, then one at zero. A packet still
waiting in the GATT queue is skipped rather than stacked.

A game's 0–1, times the player's [rumble strength](virtual-gamepad.md#rumble), maps 1 to SDL's cap,
`0x1C4`. Game rumble at full strength felt too strong in Dolphin and Eden at `0x1C4`, `0x0C0` and
`0x080`, and right at `0x060`, 21% of the cap (AYN Thor, Joy-Con 2, 2026-10-29): hence the 20%
default.

When the mapping editor binds a press, the app plays three packets at amplitude `0x040` 12 ms apart, then
silence: a ~36 ms faint buzz (`VibrationPlayback`). Clones are untested.

### GameCube rumble

The NSO GameCube controller has one on/off motor, not HD rumble. Layout from
[ndeadly](https://github.com/ndeadly/switch2_controller_research/blob/master/hid_reports.md#output-report-0x03)
and SDL's `SDL_hidapi_switch2.c`, written without response to `3f8fb670-ab25-45bf-b540-38c72834d064`:

```
00 <0x50 | counter> <state> 00 00
```

| State | Motor |
|---|---|
| `0x00` | coast |
| `0x01` | on |
| `0x02` | brake |

The packet streams on the HD rumble cadence. SDL runs the motor for a share of frames to give it a
strength. The app runs it on at any strength and brakes it at zero (`GameCubeRumbleEncoder`): Dolphin
sends GameCube rumble at 75%, which the default 20% strength would cut to one frame in seven, too
short for the motor to spin up. So the strength slider only turns it off, at 0%. Untested on hardware.

### Analog triggers

The NSO GameCube controller's L and R travel to a **first stop**, where analog travel ends, then
click through to a **second stop**, which sets the L/R button bit. Measured on three units with a
Retroid Pocket Nova, 2026-10-07:

| | Raw |
|---|---|
| Factory zero (SPI `0x013140`, byte 0 left, byte 1 right; `0xFF` unset) | 31–35 |
| Rest | factory zero −2..+4 |
| First stop | 170–196, differing by side and unit |
| Second stop, bit set | 209–242 |

- **The click is the bit, never an analog threshold.** In quick presses the bit can show with the
  analog value at 155, and values up to 220 pass without it.
- `TriggerCalibrator` maps factory zero plus a 5-count dead zone to 0 and the first stop to 255.
  Full starts at 170 and widens to a value **held** still for 5 packets without the click, up to 205,
  so quick presses through to the click don't move it. Without a factory zero, the lowest value seen
  stands in.
- Other drivers (Linux, SDL, BlueRetro) scale to ~225–232, the click point, which caps an unclicked
  trigger at ~80%.

## SPI reads

The controller keeps its factory data in SPI flash. `FactoryCalibrationReads` picks what a model
needs at connect:

| Field | Address | Length | Read for |
|---|---|---|---|
| Main stick calibration | `0x0130A8` | 9 | the GameCube controller (its main stick) |
| Right stick calibration | `0x0130E8` | 9 | the GameCube controller (its C-stick) |
| [Trigger zeros](#analog-triggers) | `0x013140` | 2 | the GameCube controller |
| Shell accent colour | `0x01301F` | 3 | every model, inside the DeviceInfo read below |

**Stick calibration** is three X/Y pairs, each packed in 3 bytes as two 12-bit values (X = `b0 |
(b1 & 0x0F) << 8`, Y = `b1 >> 4 | b2 << 4`): the centre, the span above it, the span below it. All
`FF` means unset. Layout and addresses are from the Linux `hid-nintendo` Switch 2 driver (v16) and
SDL's `SDL_hidapi_switch2.c`, both USB; the same flash serves BLE. A user calibration made on a
Switch 2 lives at `0x1FC040` (magic `B2 A1`, then the same 9 bytes); the app doesn't read it, and
sources disagree on the right stick's address. Only the GameCube controller's values have been
checked against its sticks, so Joy-Con 2 and Pro Controllers aren't read and learn theirs instead.

The **shell accent colour** is the per-side colour (coral right, blue left) the UI paints each
controller with. Not the body colour at `0x013019`: that is the near-black shell, the same on both
Joy-Cons.

The request reads the surrounding DeviceInfo block, `0x40` bytes from `0x013000`:

```
02 91 00 04 00 08 00 00  40 7E 00 00  00 30 01 00
report cmd               len magic    address, LE
```

Byte 2 must be `0x00`, as HandHeldLegend's procon2tool sends it. The init commands carry `0x01`
there, but an SPI read with `0x01` gets no reply.

The reply arrives on the command-response characteristic. Layout, little-endian, confirmed on a live
controller:

| Offset | Meaning |
|---|---|
| `0` | report type — `0x02` for SPI |
| `3` | command — `0x04` for SPI read |
| `8` | data length |
| `12..15` | source address, echoing the address requested |
| `16..` | data bytes, starting at that source address |

`SpiColorParser` finds the field at `16 + (wanted address − echoed address)`, so the block can be
requested at any alignment.

## Battery

Bytes `0x1F–0x20` are millivolts, ~0.6 V below the cell's: a full charge reads ~3.69 V (cell
~4.29 V) and the controller shuts down at 2.39 V (cell ~3.0 V).

`BatteryGauge`'s percentage is the **share of a full charge's play time left**, from a measured
discharge (2026-11-19, AYN Thor, a left and a right Joy-Con 2 streaming idle over BLE, 26.6 h from
full to shutdown, the two within 20 mV throughout):

| mV | 3685 | 3592 | 3503 | 3423 | 3345 | 3279 | 3242 | 3212 | 3178 | 3135 | 3127 | 3090 | 2997 | 2804 | 2390 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| % | 100 | 90 | 80 | 70 | 60 | 50 | 40 | 30 | 20 | 12 | 8 | 5 | 3 | 1 | 0 |

- **12% → 8% is a ~10 mV plateau** (~1 h of play), so each mV there is worth ~0.5%. Below 5% the
  voltage falls fast: 2.80 V is ~15 minutes from shutdown, 2.70 V ~7.
- **A short charge reads high.** A flat pair charged a few minutes read 3.137 V and ran 99 minutes
  (2026-11-18, Galaxy S25), ~6% by run time, while the table says 12%: the cell had not settled.
  The bottom ~50 minutes matched the full run within a few minutes.
- **The Switch 2 reads higher in the middle.** ~3.30 V was seen as 75% on one; by run time it's
  ~54%. The table goes by run time, which is what a low-battery warning needs.
- Nintendo's Joy-Con thresholds (3.3 / 3.6 / 3.76 / 3.9 / 4.2 V, from dekuNukem's docs) are battery
  bars, not percentages; a straight line through them read a near-empty cell as half full.

`JoyconInput` carries the result as a `BatteryCharge` percentage, since the console report gives a
level rather than a voltage.

Readings wobble by a few mV from packet to packet, a few percent on the plateau, and a rumble sags
them ~10 mV for a few packets: on the plateau one sagging packet reads 5% low. `SteadyBattery`
takes the median of the last 64 reports (~1–2 s), shows nothing until it has them, and holds the
shown charge until that median is 5% away, so neither the UI nor the low-battery warning reacts
to one packet. Below 5% it shows every change: tens of mV per percent there, well above the noise.

**Ran out of battery.** A dead cell and a controller out of range drop the link alike, so the
cause comes from the charge: `JoyconConnection` keeps the last reading on the lost state
(`batteryAtLoss`), and ≤1% (`BatteryCharge.flat`, 2.80 V, ~15 minutes from shutdown) counts as
flat.

## Stick range and centre

The raw 12-bit sticks neither span `0x000..0xFFF` nor rest at the midpoint, and both vary per
controller and per axis. Measured:

```
travel:  full left ~900   full right ~3400   full down ~890   full up ~3360   (half-span ~1250)
rest:    left Joy-Con  x 2080  y 2157        right Joy-Con  x 2014  y 2022
```

Rest isn't the midpoint of travel (those extremes midpoint to 2150/2125), so it has to be sampled.
Treating 2048 as centre and half-span leaves full deflection at ~60% with a 4–5% drift at rest.

`StickCalibrator` runs where packets are parsed, so the live display, gamepad and DSU all see
corrected values:

- **A GameCube controller's factory calibration wins** once its [flash read](#spi-reads) answers,
  about a second after connecting: it sets the centre and each direction's span. Everything below is
  how every other controller calibrates, and the GameCube controller's fallback for unset flash and
  the first packets before the reply.
- **Centre** is learned from the first still window (30 samples), then frozen: a stick held at full
  deflection is perfectly still too.
- **Each direction scales by its own span**, the centre/below/above triple the factory calibration
  stores. Spans are seeded just under the smallest travel measured (~1180 LSB), so full tilt works
  from the first packet, and only ever widen, factory spans included. The NSO GameCube controller's
  C-stick travels less, 1022–1204 from centre on three units (2026-10-07), so its spans are seeded
  at 1000.
- **The outer tenth of the radius is full tilt** (`StickRim`). Each stick is then scaled by its
  distance from centre and clamped to a circle. Learned spans widen to the furthest reading seen, so
  one hard shove or stray packet leaves later full pushes short in that direction. Measured on a
  Joy-Con 2's left stick through the virtual gamepad (AYN Thor, 2026-11-02): pushed to the gate,
  right reached 0.89, left 0.92, up 0.95 and down 0.98, while diagonals saturated. After Eden's 15%
  deadzone, that left up/down/left/right just under Fire Emblem: Three Houses' run speed.
- Changing a controller's type resets the calibrator; the factory values are applied again.

## Console-protocol controllers

Some third-party Joy-Con 2 clones (measured on a NYXI Hyperion 3, left and right, 2026-09) copy the
GATT table above but ignore the write characteristic and never notify on `...fd2`. They implement
only the side-specific channel a Switch 2 console uses, driven by `connection/console/`.

| Thing | Left | Right |
|---|---|---|
| Command write (no response) | `ce49a830-dced-48ae-931e-c8cf88aadbea` | `65a724b3-f1e7-4a61-8078-a342376b27ff` |
| Input notify | `cc1bbbb5-7354-4d32-a716-a81cb241a32a` | `d5a9e01e-2ffc-4cca-b20c-8b67142bf442` |
| Extended responses | `63a3810f-aec7-474b-9010-3d52403cb996` | `640ca58e-0e88-410c-a7f3-426faf2b690b` |
| Responses | `c765a961-d9d8-4d36-a20a-5315b111836a` | same |
| Session start | `00c5af5d-1964-4e30-8f51-1956f96bd282`, write `01 00` | same |
| Report rate descriptor | `679d5510-5a24-4dee-9557-95df80486ecb`, write `85 00` | same |

Commands take the same 8-byte header as above, behind 17 zero bytes. `ConsoleSession` replays the
console's order: hello (`07/01`), the DeviceInfo SPI read, firmware info (`10/01`), `16/01`, a
rumble sample, the player LED, feature mask `0x37`, four more SPI reads, `11/03`, `11/01`, then the
report-rate descriptor and the input CCCD. It does not pair (report `0x15`): pairing would store
this host on the controller and unpair it from its owner's console, and it buys nothing, because
Android connects from a resolvable private address the controller ignores.

### Input report

63 bytes on the input characteristic, report `0x07` left / `0x08` right:

| Offset | Size | Field |
|---|---|---|
| `0` | 1 | counter, +1 per report |
| `1` | 1 | power — bit 0 external, bit 1 charging, bits 2..5 battery level 0–9 |
| `2..3` | 2 | buttons, little-endian |
| `4` | 1 | always `0x07` |
| `5..7` | 3 | stick, packed 12-bit as above |
| `0x0E` (left) / `0x0F` (right) | 1 | motion block length — 4 during init, then 30 |
| `0x0F` (left) / `0x10` (right) | 30 | motion block, below |

#### Motion block

Seven 4-byte words and two spare bytes; the preceding byte gives the length. Offsets are from the
start of the block. ndeadly's reference calls this format unknown and allots it 0x28 bytes, listing
lengths {0, 30, 40}. A NYXI Hyperion 3 only ever sends 30: 8,830 consecutive reports (both sides, at
the 30 ms interval with no output running) are all length 30 and type `0x0C`, bar one 4-byte block
per side at init.

| Word | Contents |
|---|---|
| `0x00` | uint24 timestamp, climbing steadily even at rest, unit unmeasured ([`Link:` line](#link-quality)); then a block type at `0x03` — `0x0C` here |
| `0x04`, `0x08`, `0x0C` | a dead-reckoned estimate in world coordinates, not raw sensor data |
| `0x10`, `0x14`, `0x18` | accel x, y, z: int16 in each word's **high half**, low half always zero, 4096 = 1 g |
| `0x1C` | two spare bytes, always zero — the block ends here |

Accelerometer, measured on a NYXI Hyperion 3 (both sides, 2026-10) against gravity in six
orientations, magnitude 1.00 g throughout: x is the controller's right and z leaves the button face,
as on a genuine Joy-Con 2, but **y runs the opposite way**, so `ConsolePacketParser` negates it.
Confirmed by Mario Kart Wii's tilt steering in Dolphin.

No rotation data reaches the app at all, so these controllers report
`MotionSupport.AccelerometerOnly`: DSU advertises the slot as a pad without a gyroscope, the readout
names it, and nothing downstream reads zeros as a real measurement. The 12 bytes a 40-byte block
would add are exactly where a gyro triple would sit, but nothing moved them: no reply to feature
select (`0x0C`) changes the length, including configure (`0x06`) with the IMU flag and the
reference's own data bytes, dropping the mouse feature (mask `0x07`), or either one of enable and
set-mask. Get-feature-info (`0x0C/0x01`) answers with a bare header on this hardware, where the
reference documents 8 bytes of capability data, so the firmware stubs it. Nor does anything else
reach it: the two characteristics the reference lists as "Input Report (Unknown)"
(`ab7de9be…7fde` and `d3bd69d2…`) accept a subscription and then never notify, and the report-rate
descriptor takes ten different values, content byte included, without the length budging.

The sensor itself is present. NYXI specifies 9-axis motion, and the three words at `0x04`–`0x0F`
hold a world-frame estimate the firmware could only resolve from a gyroscope: they ramp at rest as
an accelerometer bias integrates, and after a 90° yaw the two largest swap roles and rotate with it
while the third stays small. It is the raw rate that never reaches this report.

A genuine Joy-Con 2 forced down this path does send more (measured on an AYN Thor, Android 13): its
length cycles 30 → 4 → 30 → 40, and the 40-byte block — type `0x0F` — arrives at a steady ~34/s per
side, bit-packed and probably several samples per report, which is most likely where the gyro sits.
Its 30-byte blocks carry type `0x0C` as these do but not this layout: their accel words have no zero
low half, so the guards report `MotionSupport.None` for a genuine controller that ends up here.
Asking for 7.5 ms suppresses the 40-byte stream, which drops from 34/s to between 2 and 30/s while
the smaller blocks flood the link, so that measurement needs faster updates off.

Mario Kart Wii tricks and wheelies ride `Gyro Pitch`, so they cannot fire; bind **Shake** to a
button instead ([why](dsu-motion.md#tricks-and-wheelies)). Tilt steering is accelerometer-only and
works.

Buttons, by bit: right `[2]` B A Y X R ZR + RS, `[3]` Home `0x01`, C `0x10`, SR `0x40`, SL `0x80`;
left `[2]` Down Right Left Up L ZL − LS, `[3]` Capture `0x01`, SR `0x40`, SL `0x80`.
`ConsolePacketParser` translates them into the bitmask above, so everything downstream is unchanged.

### Android workarounds

**Detection.** These controllers send an SMP Security Request on every connection; a genuine
Joy-Con 2 never does. Android pairs one device at a time, so a second clone connecting while the
first one's pairing is pending sends none, and no input report on `...fd2` 1.5 s after init
switches it over instead. Command replies don't count: a NYXI Hyperion 3 Ultra (#75) answers
common commands but sends no report there until the console channel opens, then reports on `...fd2`. Genuine Joy-Con 2s answer the console channel too, so a controller moved
over by that timeout returns to the common path on its first report on `...fd2`, which only a
controller speaking that protocol sends. A controller with analog triggers (the GameCube controller)
never switches: the console report has no trigger bytes, and it answers on the common channel.

**Holding the link.** The pairing never succeeds (Confirm Value Failed, or a 30 s timeout):

| Problem | Workaround |
|---|---|
| A system pairing dialog appears | `SecurityRequestReceiver` aborts the ordered `ACTION_PAIRING_REQUEST` broadcast |
| `l2cu_start_post_bond_timer` drops the link 3 s after the pairing fails, unless it carries a dynamic L2CAP channel | `LinkHolder` keeps a pending `createInsecureL2capChannel(0x80).connect()` on the link. The controller never answers LE credit-based connection requests, so each attempt pends ~20 s and is replaced when it ends |

- `createInsecureL2capChannel` is API 29+. Below Android 10 nothing holds the link, and a clone
  drops ~33 s after connecting.
- An attempt that fails at once (a stack that rejects the request) backs off from 200 ms to 5 s.
- Both workarounds depend on AOSP Bluetooth internals and may break on a future release.
- The pending channel outlives a drop: see [Coming back after a drop](#coming-back-after-a-drop).

**Connection interval.** 7.5 ms, as for every controller: see [Connection interval](#connection-interval).

## Coming back after a drop

Every controller, genuine or clone, is held for two minutes after it drops (`ReturnWindow`):

- `JoyconConnection` keeps its pool entry, player slot and LEDs, and arms
  `connectGatt(autoConnect = true)`.
- The UI marks it **Connection lost** and asks for SYNC, on the player card and the unassigned card.
- `ConnectionLossAlertPolicy` posts a notification for the drop, saying if the battery ran out
  ([Ran out of battery](#battery)), and clears it when the controller connects again.
- A scan that finds it hands it to the waiting connection (`ConnectionPool.connect` →
  `reconnect`), which connects directly instead of skipping a known address.
- After two minutes, or a tap on Disconnect, it leaves the pool as any dropped controller did.
- Only a controller that reached ready is held. One that never finished connecting leaves at once.

The hold exists for clones. When a clone drops, the stack turns `LinkHolder`'s in-flight `connect()`
into a pending direct connection, and closing the socket does not remove it; only process death
does. The phone then connects to the controller as soon as it advertises (`initiator:local` in the
HCI log), which consumes the advertisement, so a scan never sees it. Without a GATT client of ours on
that link, nothing aborts the pairing broadcast, and the failed pairing powers the controller off.
Holding the pool entry and arming `autoConnect` makes that link ours. A clone returns on its next
SYNC in ~6 s (5.9 s and 6.8 s, RedMagic Astra, 2026-10-05).

## Connection interval

High priority (**Faster controller updates**) asks every controller for 7.5 ms, the LE minimum.
A common-channel controller drops to 15 ms while its reports [fall behind](#falling-behind).
Off asks for balanced.

- `ConnectionInterval` calls the hidden `BluetoothGatt.requestLeConnectionUpdate` through
  HiddenApiBypass, because the method is on the blocked list. It falls back to
  `CONNECTION_PRIORITY_HIGH`, which settles at 15 ms.
- Every controller asks again when another one joins, since Android can slow an existing connection
  when one does.
- At 7.5 ms both console-protocol controllers deliver ~200 reports/s with no lost reports
  (RedMagic Astra, Android 16, 2026-09).
- A report the radio loses is resent at the next connection event, so a shorter interval also
  shortens the stall a weak link causes.

## Link quality

Further from the device (~1.5 m, AYN Thor, 2026-11), presses go missing and sticks keep moving after
release. A notification is acknowledged at the link layer, so interference delays reports rather than
losing them, until the controller's own queue overflows.

**`LinkStats`** (common channel) and **`ConsoleLinkStats`** (console protocol) log one line per
controller every 5 s (`adb logcat -s Joycon2 | grep Link:`). Both start with `ArrivalWindow`'s fields:

| Field | Reads as |
|---|---|
| reports in … ms | the report rate; ~133 per second at 7.5 ms, ~67 at 15 ms on the common channel |
| longest wait | the longest gap between arrivals: how long the sticks stayed stale |
| bunched | reports arriving < 3 ms after the one before: queued behind a resend |
| longest gap on the controller's clock | common only, from a millisecond clock. Over the interval, reports the controller never sent: lost |
| lost by the counter | console, and common with a [counter packet id](#counter-packet-ids). Reports skipped by the 8-bit counter |
| motion clock +N | console only. How far the [motion block](#motion-block)'s word `0x00` advanced over the window |

A long wait with nothing lost is a late link; lost reports are a lossy one.

The console protocol has no millisecond clock, so it doesn't [back off](#falling-behind). `motion clock`
against the window's ms gives that word's unit; if it holds steady across windows and intervals, it
can drive `LinkBacklog`.

**`PressHold`** keeps a press published for at least 34 ms (two 60 fps frames). Reports that queue
behind a resend arrive together, and every hop from `JoyconConnection.input` to the game is a
conflated `StateFlow`, so a press and its release in one bunch would otherwise never be seen.

## Falling behind

On a Galaxy Tab S9 (Android 16, Pro Controller, 2026-12) at 7.5 ms, reports sometimes arrive in
stalls of up to 2 s, or run a standing backlog of 200–300 ms for 30 s, with none lost. At 15 ms the
same setup plays without lag. The controller sends one report per connection event, so a backlog
drains only when the radio carries more than one report per event.

**`LinkBacklog`** measures lateness as arrival time minus the controller's clock (the packet id),
against the lowest such offset over the last 5–10 s. Reports more than 50 ms over it are late, timed
from when the first late one was due.

**`AdaptiveInterval`** (common channel only, and not with a [counter packet id](#counter-packet-ids)):

| Event | Action |
|---|---|
| Reports late for 500 ms at 7.5 ms | ask for 15 ms (`CONNECTION_PRIORITY_HIGH`), log `Reports late for` |
| Retry timer fires | ask for 7.5 ms again, log `Retrying 7.5 ms` |
| Falling behind again | the retry wait doubles: 30 s, 60 s … 8 min |
| 5 min at 7.5 ms without falling behind | the next wait starts at 30 s again |

The baseline forgets a standing backlog after 5–10 s, so it must be caught within that time.

## Android BLE gotchas

1. **MTU first.** The default ATT MTU of 23 truncates 63-byte notifications: `requestMtu(247)`
   after connecting, wait for `onMtuChanged`, then discover services.
2. **One GATT operation at a time.** A second issued before the callback is silently dropped.
   `GattOpQueue` carries every operation on a connection, whichever protocol issues it. A callback
   doesn't say which operation it answers, so a sent operation holds the queue until its callback or
   its own timeout, even after the queue is cleared for a protocol switch.
3. **Write the CCCD.** `setCharacteristicNotification(true)` alone delivers nothing; descriptor
   `0x2902` must be written too.
4. **Pass `TRANSPORT_LE`** to `connectGatt`, or it may try classic Bluetooth.
5. **Connect cooldown.** Rapid repeated connects make the controller stop responding. Press SYNC to
   re-advertise, and wait if it stays unresponsive.
6. **Connection interval is the report rate.** Each report carries buttons, sticks and motion.
   Balanced priority settled on 30 ms (~33 Hz), which reads as motion stutter at 60 fps; high
   priority brought it to 15 ms (~67 Hz) (AYN Thor, 2026-09). **Faster controller updates**
   requests high priority while the virtual gamepad or DSU is on (`FasterUpdatesPolicy`), at a
   battery cost on both ends. It asks for 7.5 ms: see [Connection interval](#connection-interval).
7. **Deprecated write APIs are deliberate.** The `.value =` pattern keeps API 24 support; the API
   33+ overloads behave the same.
