package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.model.PlayerNumber

data class MouseModeStatus(val on: Set<PlayerNumber> = emptySet(), val off: Set<PlayerNumber> = emptySet())
