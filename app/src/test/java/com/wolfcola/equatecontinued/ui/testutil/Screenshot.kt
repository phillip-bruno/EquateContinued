package com.wolfcola.equatecontinued.ui.testutil

import android.view.View
import android.view.ViewGroup
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureScreenRoboImage

/** Where golden images live; matches `roborazzi.outputDir` in app/build.gradle.kts. */
const val SCREENSHOT_DIR = "src/test/screenshots"

/** Dark theme: the app uses Theme.Material3.DayNight with values-night colors. */
const val NIGHT = "+night"
const val LANDSCAPE = "+land"

/** ~10" tablet, so values-sw600dp / sw720dp-land dimens apply. */
const val TABLET = "sw800dp-w800dp-h1280dp-xlarge-port-xhdpi"

@OptIn(ExperimentalRoborazziApi::class)
private val options = RoborazziOptions(
    // tiny anti-aliasing differences between machines shouldn't fail CI
    compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.001f),
)

/**
 * Lets ripples, pager scrolls and dialog fades finish, then captures the
 * whole screen (activity window plus any dialog or drawer on top).
 */
fun snap(name: String) {
    CalcRobot.settle(2000)
    restAllViews()
    captureScreenRoboImage("$SCREENSHOT_DIR/$name.png", roborazziOptions = options)
}

/**
 * Clears pressed state and jumps every drawable (ripples, state lists) to its
 * resting frame. Under native graphics ripples animate on the render thread,
 * outside Robolectric's clock, so without this a just-tapped button can be
 * captured mid-ripple and the golden image would be flaky.
 */
private fun restAllViews() {
    fun rest(v: View) {
        v.isPressed = false
        v.jumpDrawablesToCurrentState()
        if (v is ViewGroup) for (i in 0 until v.childCount) rest(v.getChildAt(i))
    }
    rootViews().forEach { root -> rest(root); root.invalidate() }
    idleMain()
}

/** Every window's root view (activity, dialogs, drawer) via WindowManagerGlobal. */
@Suppress("UNCHECKED_CAST")
private fun rootViews(): List<View> {
    val wmg = Class.forName("android.view.WindowManagerGlobal")
    val instance = wmg.getMethod("getInstance").invoke(null)
    val field = wmg.getDeclaredField("mViews").apply { isAccessible = true }
    return (field.get(instance) as List<View>).toList()
}
