package com.joegec.joycon2android.connection

import com.joegec.joycon2android.model.ControllerModel
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Manufacturer data for Nintendo's ID: docs/protocol.md#advertising */
object JoyconAdvertisement {

    private const val PRODUCT_ID_OFFSET = 5
    private const val HOST_MAC_OFFSET = 10
    private const val HOST_MAC_LENGTH = 6

    fun model(manufacturerData: ByteArray, name: String = ""): ControllerModel? = when (productId(manufacturerData)) {
        0x2067 -> ControllerModel.JOYCON_LEFT
        0x2066 -> ControllerModel.JOYCON_RIGHT
        0x2069 -> ControllerModel.PRO_CONTROLLER
        0x2073 -> ControllerModel.GAMECUBE
        else -> modelFromName(name)
    }

    private fun productId(data: ByteArray): Int? {
        if (data.size < PRODUCT_ID_OFFSET + Short.SIZE_BYTES) return null
        return ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getShort(PRODUCT_ID_OFFSET).toInt()
    }

    private fun modelFromName(name: String): ControllerModel? = when {
        name.contains("(L)") || name.contains("Left") -> ControllerModel.JOYCON_LEFT
        name.contains("(R)") || name.contains("Right") -> ControllerModel.JOYCON_RIGHT
        name.contains("Pro") -> ControllerModel.PRO_CONTROLLER
        else -> null
    }

    // Bonded-host MAC, zeroed while pairing.
    fun isPairing(manufacturerData: ByteArray): Boolean {
        if (manufacturerData.size < HOST_MAC_OFFSET + HOST_MAC_LENGTH) return true
        return (HOST_MAC_OFFSET until HOST_MAC_OFFSET + HOST_MAC_LENGTH)
            .all { manufacturerData[it] == 0.toByte() }
    }
}
