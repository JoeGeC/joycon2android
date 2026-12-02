package com.joegec.joycon2android.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LastCrashStoreTest {

    @get:Rule val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "diagnostics/last-crash.txt") }
    private val store by lazy { LastCrashStore(file) }

    @Test
    fun `reads back the crash it wrote, multi-line trace and all`() {
        val crash = LastCrash(timeMs = 1_234, thread = "main", stackTrace = "Boom\n\tat A.b(A.kt:1)\n\tat C.d(C.kt:2)\n")

        store.write(crash)

        assertEquals(crash, store.read())
    }

    @Test
    fun `a later crash replaces the earlier one`() {
        store.write(LastCrash(1, "main", "first"))
        store.write(LastCrash(2, "worker", "second"))

        assertEquals(LastCrash(2, "worker", "second"), store.read())
    }

    @Test
    fun `nothing recorded reads as no crash`() {
        assertNull(store.read())
    }

    @Test
    fun `a damaged file reads as no crash`() {
        file.parentFile!!.mkdirs()
        file.writeText("not a time")

        assertNull(store.read())
    }
}
