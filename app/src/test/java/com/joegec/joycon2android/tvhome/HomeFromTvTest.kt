package com.joegec.joycon2android.tvhome

import com.joegec.joycon2android.tvpointer.FakeUnfinishedMove
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFromTvTest {

    private val apk = "/data/app/base.apk"
    private var tv: Int? = 17
    private var output: String? = "Left the TV: [game]\n${LeaveTvCommand.FINISHED}\n"
    private val unfinished = FakeUnfinishedMove()
    private val scripts = mutableListOf<String>()

    private val homeFromTv = HomeFromTv(apk, { tv }, unfinished) { script ->
        scripts += script
        output
    }

    @Test
    fun `Home leaves the TV`() = runBlocking {
        homeFromTv.onHome()

        assertEquals(listOf(LeaveTvCommand.leave(apk, 17)), scripts)
        assertFalse(unfinished.pending)
    }

    @Test
    fun `without a TV Home is Android's alone`() = runBlocking {
        tv = null
        homeFromTv.onHome()

        assertTrue(scripts.isEmpty())
    }

    @Test
    fun `an interrupted Home is recovered once`() = runBlocking {
        output = null
        homeFromTv.onHome()
        assertTrue(unfinished.pending)

        output = LeaveTvCommand.FINISHED
        homeFromTv.recover()
        homeFromTv.recover()
        assertEquals(listOf(LeaveTvCommand.leave(apk, 17), LeaveTvCommand.recover(apk)), scripts)
    }
}
