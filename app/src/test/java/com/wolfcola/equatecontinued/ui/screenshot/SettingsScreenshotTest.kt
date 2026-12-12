package com.wolfcola.equatecontinued.ui.screenshot

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wolfcola.equatecontinued.ui.testutil.CalcTestRule
import com.wolfcola.equatecontinued.ui.testutil.NIGHT
import com.wolfcola.equatecontinued.ui.testutil.idleMain
import com.wolfcola.equatecontinued.ui.testutil.snap
import com.wolfcola.equatecontinued.view.SettingsActivity
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenshotTest {

    private lateinit var scenario: ActivityScenario<SettingsActivity>

    @Before
    fun launch() {
        CalcTestRule.resetAppState(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        scenario = ActivityScenario.launch(SettingsActivity::class.java)
        idleMain()
    }

    @After
    fun close() = scenario.close()

    @Test
    fun settings() = snap("settings")

    @Test
    @Config(qualifiers = NIGHT)
    fun settings_dark() = snap("settings_dark")

    @Test
    fun unitTypeDialog() {
        onView(withText("Displayed Unit Types")).perform(click())
        snap("settings_unit_types_dialog")
    }

    @Test
    @Config(qualifiers = NIGHT)
    fun unitTypeDialog_dark() {
        onView(withText("Displayed Unit Types")).perform(click())
        snap("settings_unit_types_dialog_dark")
    }
}
