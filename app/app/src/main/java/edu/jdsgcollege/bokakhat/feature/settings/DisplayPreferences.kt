package edu.jdsgcollege.bokakhat.feature.settings

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** These options stay on the device and never alter global Android settings. */
internal data class ComfortOptions(val largerText: Boolean, val reducedMotion: Boolean)
internal val LocalComfortOptions = staticCompositionLocalOf { ComfortOptions(false, false) }
internal val LocalSetComfortOptions = staticCompositionLocalOf<(ComfortOptions) -> Unit> { {} }

@Composable
internal fun WithDisplayPreferences(content: @Composable (reduceMotion: Boolean) -> Unit) {
    val context = LocalContext.current.applicationContext
    val prefs = remember(context) { context.getSharedPreferences("campus_reading_v1", Context.MODE_PRIVATE) }
    var options by remember(prefs) { mutableStateOf(ComfortOptions(
        prefs.getBoolean("largerText", false), prefs.getBoolean("reducedMotion", false)
    )) }
    val system = LocalDensity.current
    val density = remember(system, options.largerText) {
        if (options.largerText) Density(system.density, system.fontScale * 1.18f) else system
    }
    val update: (ComfortOptions) -> Unit = { next ->
        prefs.edit().putBoolean("largerText", next.largerText)
            .putBoolean("reducedMotion", next.reducedMotion).apply()
        options = next
    }
    CompositionLocalProvider(LocalDensity provides density, LocalComfortOptions provides options, LocalSetComfortOptions provides update) {
        content(options.reducedMotion)
    }
}
