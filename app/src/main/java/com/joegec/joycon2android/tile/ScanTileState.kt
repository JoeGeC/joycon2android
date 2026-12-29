package com.joegec.joycon2android.tile

import com.joegec.joycon2android.ble.ScanBlocker

data class ScanTileState(val scanning: Boolean, val blocker: ScanBlocker?) {

    fun tap(): ScanTileTap = when {
        scanning -> ScanTileTap.STOP
        blocker != null -> ScanTileTap.OPEN_APP
        else -> ScanTileTap.SCAN
    }
}
