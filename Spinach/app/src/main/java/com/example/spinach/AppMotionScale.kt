package com.example.spinach

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.MotionDurationScale

// This code was produced partly by Claude Opus 5.5, 29/11/2026 over the prompt "build the accessibility menu (#95)"

/**
 * The animation speed for every Compose screen and dialog (US 01.15.01). 0 means animations
 * jump straight to their end. MainActivity gives this to Compose when it sets its content.
 * Compose stops reading the phone's own animation setting once it is given one of these, so
 * this class reads that setting too.
 */
class AppMotionScale : MotionDurationScale {

    /** Whether the user turned on Reduce motion. */
    @Volatile
    var reduceMotion = false

    /** The animation speed from the phone's settings. 0 when animations are off there. */
    @Volatile
    var systemScale = 1f

    override val scaleFactor: Float
        get() = if (reduceMotion) 0f else systemScale

    /**
     * Reads the phone's animation speed again, in case it changed while the app was closed.
     * @param context The app's context.
     */
    fun readSystemScale(context: Context) {
        systemScale = Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
        )
    }
}
