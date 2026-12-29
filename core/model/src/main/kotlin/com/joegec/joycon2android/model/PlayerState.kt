package com.joegec.joycon2android.model

data class PlayerState(
    val player: PlayerNumber,
    val left: ConnectedJoycon? = null,
    val right: ConnectedJoycon? = null,
    /** docs/virtual-gamepad.md#single-joy-con */
    val asSingleJoycon: Boolean = false,
    /** docs/virtual-gamepad.md#grip */
    val upright: Boolean = false,
    /** Ids of the chords held whole, whose own buttons are withheld: docs/virtual-gamepad.md#chords */
    val heldChords: Set<String> = emptySet(),
) {
    val hasPro: Boolean get() = left != null && left.side == Side.PRO
    val hasController: Boolean get() = left != null || right != null
    val hasFullController: Boolean get() = left != null && right != null
    val isLone: Boolean get() = hasController && !hasFullController && !hasPro
    val isSideways: Boolean get() = isLone && !asSingleJoycon && !upright
    val isSingleJoycon: Boolean get() = isLone && asSingleJoycon
    val isUpright: Boolean get() = isLone && upright && !asSingleJoycon
    val hasAnalogTriggers: Boolean get() = hasPro && left!!.model.hasAnalogTriggers
    val hasGameCube: Boolean get() = hasPro && left!!.model == ControllerModel.GAMECUBE
    val canMovePointer: Boolean get() = listOfNotNull(left, right).any { it.input.hasMouseSensor }
    val canPointWithMotion: Boolean get() = motionSource?.input?.motionSupport?.measuresRotation == true

    // As the hardware reports it, before any sideways rotation or rail remap ([gamepad]).
    val pressed: Set<String>
        get() = if (hasPro) left!!.input.pressed
                else (left?.input?.pressed ?: emptySet()) + (right?.input?.pressed ?: emptySet())

    val leftStickX: Int get() = left?.input?.stickX ?: 2048
    val leftStickY: Int get() = left?.input?.stickY ?: 2048
    val rightStickX: Int get() = if (hasPro) left!!.input.rightStickX else right?.input?.stickX ?: 2048
    val rightStickY: Int get() = if (hasPro) left!!.input.rightStickY else right?.input?.stickY ?: 2048

    val leftInput: JoyconInput get() = left?.input ?: JoyconInput()
    val rightInput: JoyconInput get() = right?.input ?: JoyconInput()

    // A pair's right Joy-Con is the Wii Remote hand.
    val motionSource: ConnectedJoycon? get() = right ?: left

    val gamepad: GamepadState get() = GamepadState.from(this)

    fun withoutLiveInput(): PlayerState = copy(left = left?.withoutLiveInput(), right = right?.withoutLiveInput())

    fun atRest(): PlayerState = copy(left = left?.atRest(), right = right?.atRest(), heldChords = emptySet())

    /** [ids] pressed on whichever controller carries each, a Pro Controller carrying all. */
    fun withPressed(ids: Set<String>): PlayerState {
        if (hasPro || right == null) return copy(left = left?.withPressed(ids))
        if (left == null) return copy(right = right.withPressed(ids))
        val leftIds = JoyconButton.leftJoycon.map { it.id }.toSet()
        return copy(left = left.withPressed(ids intersect leftIds), right = right.withPressed(ids - leftIds))
    }

    fun withoutPressed(ids: Set<String>): PlayerState =
        copy(left = left?.withoutPressed(ids), right = right?.withoutPressed(ids))

    fun withLiveInput(inputs: Map<String, JoyconInput>): PlayerState =
        copy(left = left?.withLiveInput(inputs), right = right?.withLiveInput(inputs))
}
