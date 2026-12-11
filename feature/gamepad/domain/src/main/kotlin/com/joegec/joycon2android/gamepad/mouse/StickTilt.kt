package com.joegec.joycon2android.gamepad.mouse

// Calibrated: docs/protocol.md#stick-range-and-centre. Up and right read high.
private const val STICK_CENTER = 2048
private const val STICK_HALF_SPAN = 2047f

/** -1 to 1 along one stick axis. */
internal fun stickTilt(raw: Int): Float = ((raw - STICK_CENTER) / STICK_HALF_SPAN).coerceIn(-1f, 1f)
