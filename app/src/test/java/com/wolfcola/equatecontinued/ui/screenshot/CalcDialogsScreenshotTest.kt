package com.wolfcola.equatecontinued.ui.screenshot

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wolfcola.equatecontinued.R
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickButtons
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickUnit
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.longClickButton
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.longClickUnit
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.openDrawer
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.openDrawerItem
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.selectUnitType
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.typeInSearch
import com.wolfcola.equatecontinued.ui.testutil.CalcTestRule
import com.wolfcola.equatecontinued.ui.testutil.NIGHT
import com.wolfcola.equatecontinued.ui.testutil.idleMain
import com.wolfcola.equatecontinued.ui.testutil.snap
import org.hamcrest.Matchers.allOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Drawer and dialogs. About and What's New are left out on purpose: both
 * show versionName, which differs between branch and tag builds.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalcDialogsScreenshotTest {

    @get:Rule
    val calc = CalcTestRule()

    @Test
    fun drawer() {
        openDrawer()
        snap("dialog_drawer")
    }

    @Test
    @Config(qualifiers = NIGHT)
    fun drawer_dark() {
        openDrawer()
        snap("dialog_drawer_dark")
    }

    @Test
    fun resetDialog() {
        longClickButton(R.id.clear_button)
        snap("dialog_reset")
    }

    @Test
    fun findUnit() {
        openDrawerItem("Find Unit")
        typeInSearch("sato")
        snap("dialog_find_unit")
    }

    @Test
    @Config(qualifiers = NIGHT)
    fun findUnit_dark() {
        openDrawerItem("Find Unit")
        typeInSearch("sato")
        snap("dialog_find_unit_dark")
    }

    @Test
    fun swapCurrencyButtonSearch() {
        selectUnitType("Currency")
        longClickUnit("CHF")
        snap("dialog_currency_swap_search")
    }

    @Test
    fun moreUnitsList() {
        selectUnitType("Weight")
        onView(allOf(withId(R.id.convert_button10), withText("More…"), isDisplayed()))
            .perform(click())
        idleMain()
        snap("dialog_more_units_list")
    }

    @Test
    fun clickDifferentUnit() {
        clickButtons("5")
        clickUnit("ft")
        clickButtons("=")
        snap("dialog_click_different_unit")
    }
}
