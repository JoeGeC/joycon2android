package com.joegec.joycon2android.gamepad.mouse

import com.joegec.joycon2android.model.JoyconInput

/**
 * One gyro sample in pointing axes, turn rates in °/s: x across the controller, y out of its button face,
 * z out of its tail. [up] is the accelerometer's reading, which points away from the ground at rest.
 * Raw axes: docs/dsu-motion.md#motion-frame
 */
data class PointerMotion(
    val pitch: Float,
    val yaw: Float,
    val roll: Float,
    val up: Vector = Vector(0f, 0f, 0f),
) {
    data class Vector(val x: Float, val y: Float, val z: Float)

    companion object {
        private const val GYRO_DPS_PER_LSB = 0.06103515625f

        fun of(input: JoyconInput) = PointerMotion(
            pitch = input.gyroX * GYRO_DPS_PER_LSB,
            yaw = input.gyroZ * GYRO_DPS_PER_LSB,
            roll = -input.gyroY * GYRO_DPS_PER_LSB,
            up = Vector(input.accelX.toFloat(), input.accelZ.toFloat(), -input.accelY.toFloat()),
        )
    }
}
