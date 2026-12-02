package com.joegec.joycon2android.diagnostics.presentation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** [action], once storage is allowed where it's needed; asks first if it isn't. */
@Composable
internal fun rememberStorageGuarded(needed: Boolean, action: () -> Unit, onDenied: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) action() else onDenied()
    }
    return {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED
        if (!needed || granted) action() else launcher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }
}
