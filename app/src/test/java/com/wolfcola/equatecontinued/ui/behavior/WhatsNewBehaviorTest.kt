package com.wolfcola.equatecontinued.ui.behavior

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickDialogText
import com.wolfcola.equatecontinued.ui.testutil.CalcTestRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

// NATIVE: views really draw, so draw-driven animations (drawer slide) run
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WhatsNewBehaviorTest {

    @get:Rule
    val calc = CalcTestRule(firstLaunch = true)

    @Test
    fun showsOnFirstLaunchOnly() {
        val version = calc.context.packageManager
            .getPackageInfo(calc.context.packageName, 0).versionName
        onView(withText("What is new in v$version")).inRoot(isDialog()).check(matches(isDisplayed()))
        clickDialogText("OK")

        calc.scenario.close()
        calc.launch()
        onView(withText("What is new in v$version")).check(doesNotExist())
    }
}
