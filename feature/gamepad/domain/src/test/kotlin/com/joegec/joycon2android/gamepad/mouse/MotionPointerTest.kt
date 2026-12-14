package com.joegec.joycon2android.gamepad.mouse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MotionPointerTest {

    private val faceUp = PointerMotion.Vector(0f, 1f, 0f)
    private val topUp = PointerMotion.Vector(0f, 0f, 1f)

    /** The frames from [samples] reports of [motion], 7.5 ms apart unless [gapsMs] says otherwise. */
    private fun travel(
        motion: PointerMotion,
        samples: Int = 100,
        speedPercent: Int = 50,
        gapsMs: (Int) -> Long = { 8L },
        pointer: MotionPointer = MotionPointer(),
    ): MouseFrame {
        var now = 0L
        return (0 until samples).fold(MouseFrame()) { total, i ->
            now += gapsMs(i)
            total + pointer.read(motion, now, speedPercent, paused = false)
        }
    }

    @Test
    fun `a steady hand's tremor leaves the pointer where it was`() {
        val pointer = MotionPointer()
        val moves = (1..200).map { i ->
            val shake = if (i % 2 == 0) 2f else -2f
            pointer.read(PointerMotion(pitch = shake, yaw = shake, roll = 0f, up = faceUp), i * 8L, 50, paused = false)
        }

        assertTrue(moves.all { abs(it.dx) <= 1 && abs(it.dy) <= 1 })
        assertTrue(abs(moves.sumOf { it.dx }) <= 1 && abs(moves.sumOf { it.dy }) <= 1)
    }

    @Test
    fun `a slow drift moves the pointer far less than its share of a turn`() {
        val drift = travel(PointerMotion(pitch = 0f, yaw = -1f, roll = 0f, up = faceUp))
        val turn = travel(PointerMotion(pitch = 0f, yaw = -10f, roll = 0f, up = faceUp))

        assertTrue(drift.dx * 10 < turn.dx / 2)
    }

    @Test
    fun `turning one way and back moves the pointer opposite ways`() {
        val right = travel(PointerMotion(pitch = 0f, yaw = -30f, roll = 0f, up = faceUp))
        val left = travel(PointerMotion(pitch = 0f, yaw = 30f, roll = 0f, up = faceUp))

        assertTrue(right.dx > 0)
        assertEquals(-right.dx, left.dx)
        assertEquals(0, right.dy)
    }

    @Test
    fun `turning about gravity moves the pointer alike held flat or upright`() {
        val flat = travel(PointerMotion(pitch = 0f, yaw = -30f, roll = 0f, up = faceUp))
        val upright = travel(PointerMotion(pitch = 0f, yaw = 0f, roll = -30f, up = topUp))

        assertEquals(flat.dx, upright.dx)
    }

    @Test
    fun `tilting up moves the pointer up`() {
        val moved = travel(PointerMotion(pitch = 30f, yaw = 0f, roll = 0f, up = faceUp))

        assertTrue(moved.dy < 0)
        assertEquals(0, moved.dx)
    }

    @Test
    fun `a quick flick goes further than its share of a slow turn`() {
        val slow = travel(PointerMotion(pitch = 0f, yaw = -20f, roll = 0f, up = faceUp))
        val fast = travel(PointerMotion(pitch = 0f, yaw = -80f, roll = 0f, up = faceUp))

        assertTrue(fast.dx > slow.dx * 4)
    }

    @Test
    fun `pointer speed scales the travel`() {
        val half = travel(PointerMotion(pitch = 0f, yaw = -30f, roll = 0f, up = faceUp), speedPercent = 50)
        val full = travel(PointerMotion(pitch = 0f, yaw = -30f, roll = 0f, up = faceUp), speedPercent = 100)

        assertTrue(abs(full.dx - 2 * half.dx) <= 1)
    }

    @Test
    fun `reports that bunch up behind a late one still travel as far`() {
        val turn = PointerMotion(pitch = 0f, yaw = -30f, roll = 0f, up = faceUp)
        val steady = travel(turn, samples = 400)
        val bunched = travel(turn, samples = 400, gapsMs = { if (it % 4 == 0) 29L else 1L })

        assertTrue(abs(bunched.dx - steady.dx) <= steady.dx / 20)
    }

    @Test
    fun `held pause moves nothing`() {
        val pointer = MotionPointer()

        val frame = pointer.read(PointerMotion(pitch = 30f, yaw = -30f, roll = 0f, up = faceUp), 8L, 50, paused = true)

        assertEquals(MouseFrame(), frame)
    }

    private fun clickFrames(clickingFor: Int): List<MouseFrame> {
        val pointer = MotionPointer()
        val turn = PointerMotion(pitch = 0f, yaw = -60f, roll = 0f, up = faceUp)
        return (1..60).map { i -> pointer.read(turn, i * 8L, 50, paused = false, clicking = i <= clickingFor) }
    }

    @Test
    fun `a held click keeps the pointer still for 150 ms, then drags`() {
        val frames = clickFrames(clickingFor = 60)

        assertTrue(frames.take(18).all { it == MouseFrame() })
        assertTrue(frames.drop(19).sumOf { it.dx } > 0)
    }

    @Test
    fun `a quick tap's release stays put too`() {
        val frames = clickFrames(clickingFor = 3)

        assertTrue(frames.take(18).all { it == MouseFrame() })
    }
}
