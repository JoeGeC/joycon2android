package com.joegec.joycon2android.connection

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkBacklogTest {

    private val backlog = LinkBacklog(lateMs = 50, baselineWindowMs = 5_000)

    @Test
    fun `reports arriving on the controller's pace are not late`() {
        (0..20).forEach { i -> assertEquals(0L, backlog.onReport(arrivalMs = 1_000L + i * 8, controllerMs = 500 + i * 8)) }
    }

    @Test
    fun `jitter under the threshold is not late`() {
        backlog.onReport(arrivalMs = 1_000, controllerMs = 500)

        assertEquals(0L, backlog.onReport(arrivalMs = 1_057, controllerMs = 508))
    }

    @Test
    fun `a stall counts as late from when its first report was due`() {
        backlog.onReport(arrivalMs = 1_000, controllerMs = 500)

        assertEquals(600L, backlog.onReport(arrivalMs = 1_608, controllerMs = 508))
    }

    @Test
    fun `a standing backlog stays late until it drains`() {
        backlog.onReport(arrivalMs = 1_000, controllerMs = 500)
        backlog.onReport(arrivalMs = 1_208, controllerMs = 508)

        assertEquals(400L, backlog.onReport(arrivalMs = 1_408, controllerMs = 708))
        assertEquals(0L, backlog.onReport(arrivalMs = 1_416, controllerMs = 916))
    }

    @Test
    fun `the controller's clock wrapping is not a stall`() {
        backlog.onReport(arrivalMs = 1_000, controllerMs = 0xFFFFFC)

        assertEquals(0L, backlog.onReport(arrivalMs = 1_008, controllerMs = 4))
    }

    @Test
    fun `the baseline follows the clocks after two windows`() {
        backlog.onReport(arrivalMs = 1_000, controllerMs = 500)
        backlog.onReport(arrivalMs = 6_100, controllerMs = 5_500) // window 2, offset +100
        backlog.onReport(arrivalMs = 11_200, controllerMs = 10_600) // window 3, offset +100

        assertEquals(0L, backlog.onReport(arrivalMs = 11_208, controllerMs = 10_608))
    }
}
