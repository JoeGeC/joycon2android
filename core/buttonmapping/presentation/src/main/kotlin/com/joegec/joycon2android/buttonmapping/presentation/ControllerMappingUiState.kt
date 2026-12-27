package com.joegec.joycon2android.buttonmapping.presentation

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.DEVICE_KEY_TARGETS
import com.joegec.joycon2android.buttonmapping.GlobalMapping
import com.joegec.joycon2android.buttonmapping.Grip
import com.joegec.joycon2android.buttonmapping.MappingChanges
import com.joegec.joycon2android.buttonmapping.MappingLayout
import com.joegec.joycon2android.buttonmapping.MappingLayouts
import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.PlayerMapping
import com.joegec.joycon2android.buttonmapping.SavedLayout
import com.joegec.joycon2android.buttonmapping.WiiController
import com.joegec.joycon2android.buttonmapping.deviceKeysHeldSideways
import com.joegec.joycon2android.buttonmapping.gameHeldSideways
import com.joegec.joycon2android.buttonmapping.grip
import com.joegec.joycon2android.buttonmapping.isSingleJoycon
import com.joegec.joycon2android.buttonmapping.proController
import com.joegec.joycon2android.buttonmapping.rumblePercent

data class ControllerMappingUiState(
    val console: Console,
    val global: GlobalMapping,
    val players: List<PlayerMappingUiState>,
    val savedLayouts: List<SavedLayout>,
)

data class PlayerMappingUiState(
    val body: PlayerBody,
    val layouts: List<MappingLayout>,
    val layout: MappingLayout?,
    val wiiController: WiiController,
    /** Empty off the Wii. */
    val wiiControllers: List<WiiController>,
    val grip: Grip,
    val offersGrip: Boolean,
    /** docs/virtual-gamepad.md#grip */
    val deviceKeysSideways: Boolean,
    val gameSideways: Boolean,
    val thrust: Boolean,
    val offersThrust: Boolean,
    val sensitivityPercent: Int,
    val offersSensitivity: Boolean,
    val proController: Boolean,
    val offersProController: Boolean,
    val rumblePercent: Int,
    val offersRumble: Boolean,
    val mapping: Map<String, String>,
    val changes: MappingChanges = MappingChanges(),
    /** Target key to the warning its row shows: [mouseClashMessages]. */
    val clashes: Map<String, String> = emptyMap(),
) {
    val singleJoycon: Boolean get() = offersProController && !proController

    fun heldSideways(targetKey: String): Boolean = if (targetKey in DEVICE_KEY_TARGETS) deviceKeysSideways else gameSideways

    val classicController: Boolean get() = wiiController == WiiController.CLASSIC
}

internal fun controllerMappingUiState(
    console: Console,
    mapping: GlobalMapping,
    savedLayouts: List<SavedLayout>,
) = ControllerMappingUiState(
    console = console,
    global = mapping,
    players = mapping.players.map {
        it.uiState(console, MappingLayouts.forBody(console, it.body.side, savedLayouts))
    },
    savedLayouts = savedLayouts,
)

private fun PlayerMapping.uiState(
    console: Console,
    layouts: List<MappingLayout>,
) = PlayerMappingUiState(
    body = body,
    layouts = layouts,
    layout = layout,
    wiiController = motion.controller,
    wiiControllers = MappingOptions.wiiControllers(console, body.side),
    grip = entries.grip,
    offersGrip = MappingOptions.offersGrip(console, body.side),
    deviceKeysSideways = deviceKeysHeldSideways(console, entries.grip, motion.controller),
    gameSideways = gameHeldSideways(console, entries.grip, motion.controller, entries.isSingleJoycon(console, body.side)),
    thrust = motion.thrust,
    offersThrust = MappingOptions.offersThrust(console, motion.controller),
    sensitivityPercent = motion.sensitivityPercent,
    offersSensitivity = console == Console.WIIMOTE_NUNCHUK,
    proController = entries.proController,
    offersProController = MappingOptions.offersProController(console, body.side),
    rumblePercent = entries.rumblePercent,
    offersRumble = MappingOptions.offersRumble(console),
    mapping = entries,
    changes = if (layout == null) MappingLayouts.changesFromClosest(console, body.side, entries, motion, layouts) else MappingChanges(),
)

internal fun ControllerMappingUiState.takenNames(session: Boolean): List<String> =
    if (session) global.savedLayouts.map { it.name }
    else players.flatMap { it.layouts }.filterIsInstance<SavedLayout>().map { it.name }.distinct()
