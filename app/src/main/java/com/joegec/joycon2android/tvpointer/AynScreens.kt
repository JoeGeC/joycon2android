package com.joegec.joycon2android.tvpointer

import android.content.Context
import android.hardware.display.DisplayManager

/** Finds a two-screen AYN handheld's displays by the names its firmware gives them. */
class AynScreens(context: Context) {

    private val displayManager = context.applicationContext.getSystemService(DisplayManager::class.java)

    fun second(): Int? = idOf(SECOND_SCREEN)

    fun withTv(): TvScreens? {
        return TvScreens(tv = idOf(TV) ?: return null, second = second() ?: return null)
    }

    private fun idOf(name: String): Int? = displayManager.displays.firstOrNull { it.name == name }?.displayId

    private companion object {
        const val SECOND_SCREEN = "Screen-2"
        const val TV = "DP Screen"
    }
}
