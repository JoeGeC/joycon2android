package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.output.DeviceKeyKind
import org.junit.Assert.assertEquals
import org.junit.Test

class MappedKeyKindsTest {

    private val bound = mapOf(PlayerNumber.P1 to KeyBindings(mapOf("key" to listOf(MappingSource.Button(JoyconButton.A)))))
    private val unbound = mapOf(PlayerNumber.P1 to KeyBindings<String>())

    @Test
    fun `a kind counts once any player binds a key of it`() {
        assertEquals(setOf(DeviceKeyKind.ANDROID), mappedKeyKinds(bound, unbound, unbound, emptySet()))
        assertEquals(setOf(DeviceKeyKind.ANDROID), mappedKeyKinds(unbound, bound, unbound, emptySet()))
        assertEquals(setOf(DeviceKeyKind.KEYBOARD), mappedKeyKinds(unbound, unbound, bound, emptySet()))
    }

    @Test
    fun `the mouse counts once any player uses it`() {
        assertEquals(setOf(DeviceKeyKind.MOUSE), mappedKeyKinds(unbound, unbound, unbound, setOf(PlayerNumber.P2)))
    }
}
