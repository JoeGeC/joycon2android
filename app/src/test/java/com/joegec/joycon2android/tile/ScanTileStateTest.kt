package com.joegec.joycon2android.tile

import com.joegec.joycon2android.ble.ScanBlocker
import org.junit.Assert.assertEquals
import org.junit.Test

class ScanTileStateTest {

    @Test
    fun `a tap scans when nothing blocks it`() {
        assertEquals(ScanTileTap.SCAN, ScanTileState(scanning = false, blocker = null).tap())
    }

    @Test
    fun `a tap while scanning stops the scan`() {
        assertEquals(ScanTileTap.STOP, ScanTileState(scanning = true, blocker = null).tap())
    }

    @Test
    fun `a tap opens the app for whatever blocks a scan`() {
        ScanBlocker.entries.forEach { blocker ->
            assertEquals(ScanTileTap.OPEN_APP, ScanTileState(scanning = false, blocker = blocker).tap())
        }
    }
}
