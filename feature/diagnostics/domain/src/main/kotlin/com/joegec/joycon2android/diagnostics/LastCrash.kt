package com.joegec.joycon2android.diagnostics

data class LastCrash(val timeMs: Long, val thread: String, val stackTrace: String)
