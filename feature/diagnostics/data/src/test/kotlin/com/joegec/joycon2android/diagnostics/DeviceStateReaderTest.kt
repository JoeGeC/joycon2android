package com.joegec.joycon2android.diagnostics

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceStateReaderTest {

    @Test
    fun `keeps only the input devices from the dump`() = runBlocking {
        val dump = """
            |Input Manager State:
            |  Interactive: true
            |
            |Event Hub State:
            |  Devices:
            |    137: Odin Controller
            |
            |  Unattached video devices:
            |    <none>
            |
            |Input Dispatcher State:
            |  FocusedApplications: com.example.private
        """.trimMargin()

        assertEquals(
            listOf("  Devices:", "    137: Odin Controller", "", "  Unattached video devices:", "    <none>"),
            DeviceStateReader { dump }.inputDevices(),
        )
    }

    @Test
    fun `a dump without the devices reads as unavailable`() = runBlocking {
        assertNull(DeviceStateReader { "Input Manager State:\n  Interactive: true" }.inputDevices())
    }

    @Test
    fun `leaves the player's chosen sounds out of the settings`() = runBlocking {
        val settings = "alarm_alert=a\nfont_scale=1.0\nnotification_sound=b\nringtone=c\nringtone_set=1\n"

        assertEquals(listOf("font_scale=1.0"), DeviceStateReader { settings }.systemSettings())
    }

    @Test
    fun `no shell reads as unavailable`() = runBlocking {
        val reader = DeviceStateReader { null }

        assertNull(reader.inputDevices())
        assertNull(reader.systemSettings())
    }

    @Test
    fun `a shell that fails reads as unavailable`() = runBlocking {
        val reader = DeviceStateReader { error("binder died") }

        assertNull(reader.inputDevices())
        assertNull(reader.systemSettings())
    }
}
