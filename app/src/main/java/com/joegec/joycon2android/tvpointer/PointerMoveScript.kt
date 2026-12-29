package com.joegec.joycon2android.tvpointer

/** Shell scripts that move Android's pointer to the TV: docs/virtual-gamepad.md#pointer-on-tv */
object PointerMoveScript {

    const val FINISHED = "finished"
    private const val DESKTOP_MODE = "force_desktop_mode_on_external_displays"

    /** Leaves a device already in desktop mode, or whose second screen has a custom size, as it is. */
    fun move(secondScreen: Int): String = """
        size=${'$'}(wm size -d $secondScreen)
        case "${'$'}size" in *Override*) echo $FINISHED; exit;; "Physical size: "*x*) ;; *) echo $FINISHED; exit;; esac
        [ "${'$'}(settings get global $DESKTOP_MODE)" = 1 ] && { echo $FINISHED; exit; }
        size=${'$'}{size##* }
        restore() { ${restore(secondScreen)}; }
        trap restore EXIT
        trap 'exit 1' HUP INT TERM
        settings put global $DESKTOP_MODE 1
        sleep 0.5
        wm size ${'$'}{size%x*}x${'$'}((${'$'}{size#*x} - 1)) -d $secondScreen
        sleep 1
    """.trimIndent()

    // The size first: resizing with desktop mode off sends the pointer back.
    fun restore(secondScreen: Int): String =
        "wm size reset -d $secondScreen; sleep 1; settings put global $DESKTOP_MODE 0; echo $FINISHED"
}
