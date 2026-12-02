package com.joegec.joycon2android.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CrashRecorderTest {

    @get:Rule val folder = TemporaryFolder()

    private val store by lazy { LastCrashStore(File(folder.root, "last-crash.txt")) }
    private var handedOn: Throwable? = null
    private val androidHandler = Thread.UncaughtExceptionHandler { _, error -> handedOn = error }

    @Test
    fun `records the crash, then hands it to Android's handler`() {
        val error = IllegalStateException("boom")

        CrashRecorder(store, clock = { 42 }, next = androidHandler).uncaughtException(Thread.currentThread(), error)

        val recorded = store.read()!!
        assertEquals(42L, recorded.timeMs)
        assertEquals(Thread.currentThread().name, recorded.thread)
        assertTrue(recorded.stackTrace.startsWith("java.lang.IllegalStateException: boom"))
        assertSame(error, handedOn)
    }

    @Test
    fun `still hands the crash on when it can't be recorded`() {
        val unwritable = LastCrashStore(folder.newFile("a-file").resolve("last-crash.txt"))
        val error = RuntimeException()

        CrashRecorder(unwritable, clock = { 0 }, next = androidHandler).uncaughtException(Thread.currentThread(), error)

        assertSame(error, handedOn)
    }
}
