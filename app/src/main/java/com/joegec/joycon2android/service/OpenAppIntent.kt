package com.joegec.joycon2android.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.joegec.joycon2android.MainActivity

fun openAppIntent(context: Context): PendingIntent =
    PendingIntent.getActivity(context, 0, mainActivityIntent(context), PendingIntent.FLAG_IMMUTABLE)

fun mainActivityIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
