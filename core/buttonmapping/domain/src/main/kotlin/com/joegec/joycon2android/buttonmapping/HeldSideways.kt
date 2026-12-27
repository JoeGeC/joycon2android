package com.joegec.joycon2android.buttonmapping

/** Which way the stick directions of keyboard, mouse and pointer face: docs/virtual-gamepad.md#grip */
fun deviceKeysHeldSideways(console: Console, grip: Grip, controller: WiiController): Boolean =
    if (console == Console.WIIMOTE_NUNCHUK) controller.heldSideways else grip == Grip.SIDEWAYS

/** Which way the stick directions of the game's own targets face. */
fun gameHeldSideways(console: Console, grip: Grip, controller: WiiController, singleJoycon: Boolean): Boolean = when (console) {
    Console.WIIMOTE_NUNCHUK -> controller.heldSideways
    Console.GAMECUBE -> true
    Console.SWITCH_PRO -> !singleJoycon
    Console.ANDROID, Console.EMULATOR, Console.PC -> grip == Grip.SIDEWAYS
}

/** An emulator the app sets up is written against a fixed pad, so its grip is its own setting. */
val Console.padFollowsGrip: Boolean
    get() = when (this) {
        Console.ANDROID, Console.EMULATOR, Console.PC -> true
        Console.GAMECUBE, Console.WIIMOTE_NUNCHUK, Console.SWITCH_PRO -> false
    }
