package com.joegec.joycon2android.model

data class ConnectedJoycon(
    val address: String,
    val side: Side,
    val deviceName: String,
    val model: ControllerModel = ControllerModel.UNKNOWN,
    val detectedModel: ControllerModel = model,
    val typeOverride: ControllerModel? = null,
    val connectionState: JoyconConnectionState = JoyconConnectionState(),
    val input: JoyconInput = JoyconInput(),
    val assignedPlayer: PlayerNumber? = null,
    val ready: Boolean = false,
) {
    val accentColor: Int? get() = connectionState.accentColor
    val connectionLost: Boolean get() = connectionState.connectionLost

    /** Nothing held and every stick and trigger centred; motion and the packet clock kept. */
    fun atRest(): ConnectedJoycon = copy(
        input = input.copy(
            buttons = 0,
            pressed = emptySet(),
            stickX = CENTER,
            stickY = CENTER,
            rightStickX = CENTER,
            rightStickY = CENTER,
            triggerLeft = 0,
            triggerRight = 0,
        ),
    )

    fun withPressed(ids: Set<String>): ConnectedJoycon = copy(input = input.copy(pressed = input.pressed + ids))

    fun withoutPressed(ids: Set<String>): ConnectedJoycon = copy(input = input.copy(pressed = input.pressed - ids))

    /** Keeps what a packet rarely changes, so the result is equal from one packet to the next. */
    fun withoutLiveInput(): ConnectedJoycon =
        copy(
            input = JoyconInput(
                battery = input.battery,
                motionSupport = input.motionSupport,
                hasMouseSensor = input.hasMouseSensor,
            ),
        )

    fun withLiveInput(inputs: Map<String, JoyconInput>): ConnectedJoycon = copy(input = inputs[address] ?: input)
}

// docs/protocol.md#stick-range-and-centre
private const val CENTER = 2048
