package com.joegec.joycon2android.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLogReaderTest {

    @Test
    fun `keeps only the newest lines`() {
        val reader = AppLogReader(maxLines = 2, command = listOf("printf", "one\\ntwo\\nthree\\n"))

        assertEquals(listOf("two", "three"), reader.recent())
    }

    @Test
    fun `a log it can't start reads as unavailable`() {
        val reader = AppLogReader(command = listOf("no-such-logcat-binary"))

        assertNull(reader.recent())
    }
}
