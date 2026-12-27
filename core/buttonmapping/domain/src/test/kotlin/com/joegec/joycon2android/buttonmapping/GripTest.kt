package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.buttonmapping.preset.AndroidMapping
import com.joegec.joycon2android.buttonmapping.preset.AndroidUprightMapping
import com.joegec.joycon2android.buttonmapping.preset.AndroidUprightXboxMapping
import com.joegec.joycon2android.buttonmapping.preset.AndroidXboxMapping
import com.joegec.joycon2android.buttonmapping.preset.WasdMouseMapping
import com.joegec.joycon2android.buttonmapping.target.PadButton
import com.joegec.joycon2android.model.AndroidKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GripTest {

    private val fixture = MappingFixture(Console.ANDROID)
    private val left = MappingFixture.left()
    private val right = MappingFixture.right()

    @Test
    fun `a lone Joy-Con starts sideways`() = runBlocking {
        assertTrue(fixture.observeHeldSideways(Console.PC, left).first())
    }

    @Test
    fun `each player and console has its own grip, and the Wii goes by its controller`() = runBlocking {
        Console.entries.forEach { fixture.setGrip(it, left, Grip.UPRIGHT) }
        fixture.setWiiController(Console.WIIMOTE_NUNCHUK, left, WiiController.SIDEWAYS_REMOTE)
        fixture.setGrip(Console.PC, left, Grip.SIDEWAYS)

        val sideways = Console.entries.filter { fixture.observeHeldSideways(it, left).first() }

        assertEquals(listOf(Console.WIIMOTE_NUNCHUK, Console.PC), sideways)
        assertTrue(fixture.observeHeldSideways(Console.ANDROID, right).first())
    }

    @Test
    fun `a saved layout brings its grip back, and changing the grip leaves it`() = runBlocking {
        val pc = MappingFixture(Console.PC)
        pc.setGrip(Console.PC, left, Grip.UPRIGHT)
        assertNull(pc.playerMapping(left).layout)
        pc.saveCustomLayout(Console.PC, left, "Upright keys")
        val saved = pc.savedLayoutNamed("Upright keys")
        assertEquals(saved, pc.playerMapping(left).layout)

        pc.setGrip(Console.PC, left, Grip.SIDEWAYS)
        assertEquals(WasdMouseMapping, pc.playerMapping(left).layout)

        pc.applyLayout(Console.PC, left, saved.id)
        assertEquals(Grip.UPRIGHT, pc.playerMapping(left).entries.grip)
    }

    @Test
    fun `picking an Upright layout holds the Joy-Con upright`() = runBlocking {
        fixture.applyLayout(Console.ANDROID, left, AndroidUprightMapping.id)

        assertFalse(fixture.observeHeldSideways(Console.ANDROID, left).first())
    }

    @Test
    fun `Pro Controller keeps the grip`() = runBlocking {
        val eden = MappingFixture(Console.SWITCH_PRO)
        eden.setGrip(Console.SWITCH_PRO, left, Grip.UPRIGHT)

        eden.setProController(Console.SWITCH_PRO, left, true)

        assertEquals(Grip.UPRIGHT, eden.playerMapping(left).entries.grip)
    }

    @Test
    fun `switching the grip moves a shipped Android layout to that grip's and back`() = runBlocking {
        fixture.setGrip(Console.ANDROID, left, Grip.UPRIGHT)
        assertEquals(AndroidUprightMapping, fixture.playerMapping(left).layout)

        fixture.setGrip(Console.ANDROID, left, Grip.SIDEWAYS)
        assertEquals(AndroidMapping, fixture.playerMapping(left).layout)
    }

    @Test
    fun `an Xbox layout stays Xbox where the upright cluster has A and B`() = runBlocking {
        fixture.applyLayout(Console.ANDROID, right, AndroidXboxMapping.id)
        fixture.applyLayout(Console.ANDROID, left, AndroidXboxMapping.id)

        fixture.setGrip(Console.ANDROID, right, Grip.UPRIGHT)
        fixture.setGrip(Console.ANDROID, left, Grip.UPRIGHT)

        assertEquals(AndroidUprightXboxMapping, fixture.playerMapping(right).layout)
        assertEquals(AndroidUprightMapping, fixture.playerMapping(left).layout)
    }

    @Test
    fun `a player's own Android bindings stay as they are`() = runBlocking {
        fixture.setMapping(Console.ANDROID, left, PadButton.A.name, "Minus")
        val before = fixture.playerMapping(left).entries

        fixture.setGrip(Console.ANDROID, left, Grip.UPRIGHT)

        assertNull(fixture.playerMapping(left).layout)
        assertEquals(before + (GRIP_KEY to Grip.UPRIGHT.name), fixture.playerMapping(left).entries)
    }

    @Test
    fun `the grip switch keeps the device keys`() = runBlocking {
        fixture.setMapping(Console.ANDROID, left, AndroidKey.BACK.targetKey, "Minus")

        fixture.setGrip(Console.ANDROID, left, Grip.UPRIGHT)

        val entries = fixture.playerMapping(left).entries
        assertEquals("Minus", entries[AndroidKey.BACK.targetKey])
        assertEquals("Down", entries[PadButton.DPadDown.name])
    }
}
