package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler

/** Opens [packageName]'s Play Store page, or the web page where no store app is installed. */
@Composable
internal fun rememberPlayStoreLink(packageName: String): () -> Unit {
    val uriHandler = LocalUriHandler.current
    return remember(uriHandler, packageName) {
        {
            try {
                uriHandler.openUri("market://details?id=$packageName")
            } catch (_: IllegalArgumentException) {
                uriHandler.openUri("https://play.google.com/store/apps/details?id=$packageName")
            }
        }
    }
}
