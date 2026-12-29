package com.joegec.joycon2android.tvpointer

const val MOUSE = "Joy-Con Virtual Mouse"

/** What [PointerScreens.DUMP] prints on an AYN Thor. */
fun pointerDump(mouseOn: Int, tvShows: Int): String = """
  Device 166: $MOUSE
      DisplayId: $mouseOn
  Device 11: ODIN Station Virtual Mouse
      DisplayId: 0
  Device 7: fts_ts
      Viewport INTERNAL: displayId=0, uniqueId=local:1, port=131, orientation=1
  Device -1: Virtual
        Viewport INTERNAL: displayId=0, uniqueId=local:1, port=131, orientation=1
        Viewport EXTERNAL: displayId=4, uniqueId=local:2, port=132, orientation=1
        Viewport EXTERNAL: displayId=$tvShows, uniqueId=local:3, port=5, orientation=0
""".trim('\n')
