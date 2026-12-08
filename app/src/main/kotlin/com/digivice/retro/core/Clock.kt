package com.digivice.retro.core

fun interface Clock {
    fun nowMs(): Long
}

object SystemWallClock : Clock {
    override fun nowMs(): Long = System.currentTimeMillis()
}

class FixedClock(private val value: Long) : Clock {
    override fun nowMs(): Long = value
}
