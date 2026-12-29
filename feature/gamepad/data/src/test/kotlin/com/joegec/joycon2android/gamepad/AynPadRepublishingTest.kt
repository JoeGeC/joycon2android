package com.joegec.joycon2android.gamepad

import com.joegec.joycon2android.gamepad.privileged.PrivilegedShell
import com.joegec.joycon2android.gamepad.privileged.ShellProcess
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class AynPadRepublishingTest {

    private val events = CopyOnWriteArrayList<String>()

    private val shell = object : PrivilegedShell {
        override val isReady = true
        override fun newProcess(argv: Array<String>): ShellProcess? = null
        override fun shell(script: String): ShellProcess? {
            events += if (script.endsWith(" 1")) "skip" else "resume"
            return null
        }
    }

    @Test
    fun `resumes once the pad is created`() {
        runBlocking { AynPadRepublishing(this, resumeDelayMs = 10).skipFor(shell) { events += "pad" } }

        assertEquals(listOf("skip", "pad", "resume"), events)
    }

    @Test
    fun `resumes only after the last of several pads`() {
        runBlocking {
            val republishing = AynPadRepublishing(this, resumeDelayMs = 300)
            republishing.skipFor(shell) { events += "pad 1" }
            delay(50)
            republishing.skipFor(shell) { events += "pad 2" }
        }

        assertEquals(listOf("skip", "pad 1", "skip", "pad 2", "resume"), events)
    }

    @Test
    fun `never resumes while a pad is being created`() {
        runBlocking {
            val republishing = AynPadRepublishing(this, resumeDelayMs = 20)
            republishing.skipFor(shell) { events += "pad 1" }
            republishing.skipFor(shell) {
                Thread.sleep(100)
                events += "pad 2"
            }
        }

        assertEquals(listOf("skip", "pad 1", "skip", "pad 2", "resume"), events)
    }

    @Test
    fun `resumes when creating the pad fails`() {
        assertThrows(IllegalStateException::class.java) {
            runBlocking {
                val republishing = AynPadRepublishing(this, resumeDelayMs = 0)
                try {
                    republishing.skipFor(shell) { error("no pad") }
                } finally {
                    delay(100)
                }
            }
        }

        assertEquals(listOf("skip", "resume"), events)
    }
}
