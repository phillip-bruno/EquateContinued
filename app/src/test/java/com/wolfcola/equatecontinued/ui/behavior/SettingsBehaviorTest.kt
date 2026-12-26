package com.wolfcola.equatecontinued.ui.behavior

import android.widget.ListView
import androidx.lifecycle.Lifecycle
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wolfcola.equatecontinued.ResourceArrayParser
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickDialogText
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.unitTypeTabs
import com.wolfcola.equatecontinued.ui.testutil.CalcTestRule
import com.wolfcola.equatecontinued.ui.testutil.idleMain
import com.wolfcola.equatecontinued.view.SettingsActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import org.robolectric.Shadows.shadowOf

// NATIVE: views really draw, so draw-driven animations (drawer slide) run
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsBehaviorTest {

    @get:Rule
    val calc = CalcTestRule()

    private val resources get() = calc.context.resources
    private fun allKeys() = ResourceArrayParser.getUnitTypeKeyArrayList(resources).toSet()
    private fun savedKeys(): Set<String>? = PreferenceManager.getDefaultSharedPreferences(calc.context)
        .getStringSet(SettingsActivity.UNIT_TYPE_PREF_KEY, null)

    private fun withSettings(block: (ActivityScenario<SettingsActivity>) -> Unit) {
        // CalcActivity goes to the background while Settings is open
        calc.scenario.moveToState(Lifecycle.State.CREATED)
        ActivityScenario.launch(SettingsActivity::class.java).use { s ->
            idleMain()
            block(s)
        }
        calc.scenario.moveToState(Lifecycle.State.RESUMED)
        idleMain()
    }

    private fun openUnitTypeDialog() {
        onView(withText("Displayed Unit Types")).perform(click())
        idleMain()
    }

    private fun checkedItems(): List<Boolean> {
        var checked = emptyList<Boolean>()
        onView(org.hamcrest.Matchers.instanceOf(ListView::class.java)).inRoot(isDialog()).check { v, _ ->
            val list = v as ListView
            checked = (0 until list.count).map { list.isItemChecked(it) }
        }
        return checked
    }

    @Test
    fun drawerSettings_startsSettingsActivity() {
        CalcRobot.openDrawerItem("Settings")
        calc.onActivity { a ->
            val started = shadowOf(a).nextStartedActivity
            assertEquals(SettingsActivity::class.java.name, started.component!!.className)
        }
    }

    @Test
    fun toolbarBack_closesSettings() {
        withSettings { settings ->
            onView(withText("Settings")).check(matches(isDisplayed()))
            onView(withContentDescription("Back")).perform(click())
            settings.onActivity { assertTrue(it.isFinishing) }
        }
    }

    @Test
    fun unitTypeDialog_allCheckedByDefault() {
        withSettings {
            openUnitTypeDialog()
            val checked = checkedItems()
            assertEquals(allKeys().size, checked.size)
            assertTrue(checked.all { it })
        }
    }

    @Test
    fun uncheckingTypes_savesPrefAndHidesTabs() {
        withSettings {
            openUnitTypeDialog()
            clickDialogText("Weight")
            clickDialogText("Temperature")
            clickDialogText("OK")
        }

        assertEquals(allKeys() - setOf("key_weight", "key_temp"), savedKeys())
        val tabs = unitTypeTabs()
        assertFalse("Weight" in tabs)
        assertFalse("Temp" in tabs)
        assertTrue("Length" in tabs)
    }

    @Test
    fun recheckingType_restoresTab() {
        CalcTestRule.seedDisplayedUnitTypes(calc.context, allKeys() - "key_weight")
        calc.scenario.recreate()
        idleMain()
        assertFalse("Weight" in unitTypeTabs())

        withSettings {
            openUnitTypeDialog()
            clickDialogText("Weight")
            clickDialogText("OK")
        }

        assertEquals(allKeys(), savedKeys())
        assertTrue("Weight" in unitTypeTabs())
    }

    @Test
    fun unitTypeDialog_survivesTwoRotations() {
        withSettings { settings ->
            openUnitTypeDialog()
            repeat(2) {
                settings.recreate()
                idleMain()
            }

            assertEquals(allKeys().size, checkedItems().size)
            clickDialogText("Weight")
            clickDialogText("OK")
        }

        assertEquals(allKeys() - "key_weight", savedKeys())
    }
}
