package com.joegec.joycon2android.gamepad

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconSide
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.emittedFor
import com.joegec.joycon2android.buttonmapping.target.ClassicButton
import com.joegec.joycon2android.buttonmapping.target.ClassicStick
import com.joegec.joycon2android.buttonmapping.target.GameCubeButton
import com.joegec.joycon2android.buttonmapping.target.GameCubeStick
import com.joegec.joycon2android.buttonmapping.target.WiimoteButton
import com.joegec.joycon2android.buttonmapping.target.WiimoteStick
import com.joegec.joycon2android.buttonmapping.toSourceMap
import com.joegec.joycon2android.buttonmapping.toStickDirectionMap
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState

/** Holds back a Home that Dolphin's setup leaves unbound: docs/virtual-gamepad.md#buttons-dolphin-leaves */
class UnreadHome(private val console: Console, private val players: Set<PlayerNumber>) {

    fun withheldFrom(frame: GamepadFrame): GamepadFrame =
        if (frame.state.player in players && isSetUp(frame.state)) frame.without(JoyconButton.Home) else frame

    // A Pro Controller's section is left to the player, who may have bound Home there.
    private fun isSetUp(state: PlayerState): Boolean =
        !state.hasPro || (console == Console.GAMECUBE && state.hasGameCube)

    companion object {
        val NONE = UnreadHome(Console.ANDROID, emptySet())

        /** Dolphin's consoles: every other emulator, and an Android game, may read any button. */
        val CONSOLES = setOf(Console.GAMECUBE, Console.WIIMOTE_NUNCHUK)

        /** Whether setup for one of [CONSOLES] binds what the pad sends as Home. */
        fun readsHome(console: Console, mapping: Map<String, String>, side: JoyconSide): Boolean =
            gameSources(console, mapping).any { (it as? MappingSource.Button)?.button?.emittedFor(side) == JoyconButton.Home }

        private fun gameSources(console: Console, mapping: Map<String, String>): List<MappingSource> = when (console) {
            Console.GAMECUBE -> mapping.sourcesOf<GameCubeButton, GameCubeStick>()
            Console.WIIMOTE_NUNCHUK -> mapping.sourcesOf<WiimoteButton, WiimoteStick>() + mapping.sourcesOf<ClassicButton, ClassicStick>()
            else -> emptyList()
        }

        private inline fun <reified B : Enum<B>, reified S : Enum<S>> Map<String, String>.sourcesOf(): List<MappingSource> =
            toSourceMap<B>().values.flatten() + toStickDirectionMap<S>().values.flatMap { it.values.flatten() }
    }
}
