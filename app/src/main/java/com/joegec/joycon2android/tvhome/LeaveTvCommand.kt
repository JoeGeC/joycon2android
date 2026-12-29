package com.joegec.joycon2android.tvhome

import android.os.Build

/** Runs from the app's own APK through `app_process`, as the shell user. */
object LeaveTvCommand {

    const val FINISHED = "finished"
    private const val RECOVER = "recover"

    fun leave(apk: String, tv: Int): String = script(apk, tv.toString())

    fun recover(apk: String): String = script(apk, RECOVER)

    private fun script(apk: String, argument: String) =
        "CLASSPATH='$apk' app_process /system/bin ${LeaveTvCommand::class.java.name} $argument 2>&1"

    @JvmStatic
    fun main(args: Array<String>) {
        // Hiding another app's task came with Android 12.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return println(FINISHED)
        val leaveTv = LeaveTv(HiddenApiTasks(), ::pressHomeOnTopScreen, Thread::sleep)
        val argument = args.single()
        if (argument == RECOVER) leaveTv.recover() else println("Left the TV: ${leaveTv.leave(argument.toInt())}")
        println(FINISHED)
    }

    private fun pressHomeOnTopScreen() {
        Runtime.getRuntime().exec(arrayOf("input", "-d", "0", "keyevent", "HOME")).waitFor()
    }
}
