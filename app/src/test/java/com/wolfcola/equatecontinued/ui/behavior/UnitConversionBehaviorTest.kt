package com.wolfcola.equatecontinued.ui.behavior

import android.os.Bundle
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withSubstring
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.wolfcola.equatecontinued.Calculator
import com.wolfcola.equatecontinued.R
import com.wolfcola.equatecontinued.ResourceArrayParser
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.assertExpression
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.assertUnitVisible
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.assertUnitVisibleWithArrow
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickButtons
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickDialogText
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickHistoryAnswer
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickSearchResult
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickUnit
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.lastToast
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.longClickButton
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.longClickUnit
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.openDrawerItem
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.selectUnitType
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.settle
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.typeInSearch
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.unitTypeTabs
import com.wolfcola.equatecontinued.ui.testutil.CalcTestRule
import com.wolfcola.equatecontinued.ui.testutil.idleMain
import com.wolfcola.equatecontinued.view.CalcActivity
import com.wolfcola.equatecontinued.view.CalcViewModel
import com.wolfcola.equatecontinued.view.ConvKeysFragment
import org.hamcrest.Matchers.allOf
import com.wolfcola.equatecontinued.view.SpinIndicators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.GraphicsMode

// NATIVE: views really draw, so draw-driven animations (drawer slide) run
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UnitConversionBehaviorTest {

    @get:Rule
    val calc = CalcTestRule()

    private fun allTabNames(): List<String> =
        ResourceArrayParser.getUnitTypeTabNameArrayList(calc.context.resources).map { it.trim() }

    // ---- ported from TestEspressoUnitTypeVisibility -----------------------

    @Test
    fun allUnitTypesShownByDefault_lengthSelected() {
        assertEquals(allTabNames(), unitTypeTabs())
        calc.onActivity { a ->
            val pager = a.findViewById<androidx.viewpager2.widget.ViewPager2>(R.id.unit_pager)
            assertEquals(allTabNames().indexOf("Length"), pager.currentItem)
        }
    }

    @Test
    fun convertLengthThenVolume_showsArrowsAndClearsOnTabSwitch() {
        selectUnitType("Length")
        clickUnit("ft")
        clickUnit("in")
        assertExpression("12 in")

        selectUnitType("Volume")
        clickUnit("qt")
        assertExpression("Convert 12 qt to:")
        assertUnitVisible("qt")
        assertUnitVisibleWithArrow("cup")

        // a different tab clears the unit selection and the arrows
        selectUnitType("Length")
        assertExpression("12")
        assertUnitVisible("yd")
        assertUnitVisible("mi")

        selectUnitType("Volume")
        assertUnitVisible("pt")
    }

    @Test
    fun equalsWithOnlyAUnit_asksForADifferentUnit() {
        clickButtons("5")
        clickUnit("ft")
        clickButtons("=")
        onView(withText("Click a different unit to perform a conversion"))
            .inRoot(isDialog()).check(matches(isDisplayed()))
        assertEquals("Convert 5 ft to:", com.wolfcola.equatecontinued.ui.testutil.CalcRobot.expressionText(calc.scenario))
    }

    @Test
    fun convertAndSolve_unitResultGoesToHistory() {
        clickButtons("3")
        clickUnit("ft")
        clickUnit("in")
        assertExpression("36 in")
        assertEquals(1, Calculator.getCalculator(calc.context).resultList.size)
        assertTrue(Calculator.getCalculator(calc.context).resultList[0].containsUnits())
    }

    @Test
    fun tappingUnitHistory_reenablesHiddenUnitTypeAndSelectsUnit() {
        // convert ft -> in so history holds a Length result
        clickButtons("1")
        clickUnit("ft")
        clickUnit("in")

        // hide Length (as Settings would) and come back to the calculator
        CalcTestRule.seedDisplayedUnitTypes(calc.context,
            ResourceArrayParser.getUnitTypeKeyArrayList(calc.context.resources).toSet() - "key_len")
        calc.scenario.recreate()
        idleMain()
        assertFalse("Length" in unitTypeTabs())

        clickButtons("C")
        clickHistoryAnswer(0)
        settle()
        assertTrue("Length" in unitTypeTabs())
        assertExpression("Convert 12 in to:")
    }

    @Test
    fun allUnitTypesHidden_hidesUnitPane() {
        CalcTestRule.seedDisplayedUnitTypes(calc.context, emptySet())
        calc.scenario.recreate()
        idleMain()
        calc.onActivity { a ->
            assertEquals(View.GONE, a.findViewById<View>(R.id.unit_container).visibility)
        }
    }

    // ---- rotation -----------------------------------------------------------

    @Test
    fun rotationAfterUnitHistoryTap_doesNotSelectUnitAgain() {
        clickButtons("1")
        clickUnit("ft")
        clickUnit("in")
        clickButtons("C")
        clickHistoryAnswer(0)
        assertExpression("Convert 12 in to:")
        clickButtons("CC")

        calc.scenario.recreate()
        idleMain()

        assertFalse(Calculator.getCalculator(calc.context).isUnitSelected)
        clickButtons("7")
        assertExpression("7")
    }

    @Test
    fun rotationAfterAllUnitTypesHidden_doesNotCrash() {
        showOnlyUnitTypes(emptySet())

        calc.scenario.recreate()
        idleMain()
        calc.onActivity { a ->
            assertEquals(View.GONE, a.findViewById<View>(R.id.unit_container).visibility)
        }

        // the unit types work again after the user shows them
        showOnlyUnitTypes(allKeys())
        selectUnitType("Length")
        clickButtons("1")
        clickUnit("ft")
        clickUnit("in")
        assertExpression("12 in")
    }

    @Test
    fun rotationsInSettingsWithAllTypesHidden_doNotLeaveBlankPages() {
        calc.scenario.close()
        var activity = Robolectric.buildActivity(CalcActivity::class.java).setup()

        activity = rotateInSettings(activity, emptySet())
        activity = rotateInSettings(activity, emptySet())
        activity = rotateInSettings(activity, allKeys())

        selectUnitType("Length")
        assertUnitVisible("ft")
        clickButtons("1")
        clickUnit("ft")
        clickUnit("in")
        assertExpression("12 in")
        activity.close()
    }

    @Test
    fun rotationInSettingsWithChangedTypes_showsUnitsOfEachTab() {
        calc.scenario.close()
        var activity = Robolectric.buildActivity(CalcActivity::class.java).setup()

        // Speed gets the position that Length had
        activity = rotateInSettings(activity,
            setOf("key_weight", "key_area", "key_vol", "key_speed", "key_time"))

        selectUnitType("Speed")
        assertUnitVisible("mph")
        activity.close()
    }

    private fun allKeys() =
        ResourceArrayParser.getUnitTypeKeyArrayList(calc.context.resources).toSet()

    /**
     * Stops the calculator, changes the visible unit types and creates the
     * activity again from the state that it saved at the stop. (ActivityScenario
     * resumes the activity before it recreates it, which hides these bugs.)
     */
    private fun rotateInSettings(
        old: ActivityController<CalcActivity>, visible: Set<String>,
    ): ActivityController<CalcActivity> {
        val state = Bundle()
        old.pause().stop().saveInstanceState(state)
        CalcTestRule.seedDisplayedUnitTypes(calc.context, visible)
        old.destroy()
        val new = Robolectric.buildActivity(CalcActivity::class.java).setup(state)
        idleMain()
        return new
    }

    /** Leaves the calculator, changes the visible unit types, and comes back. */
    private fun showOnlyUnitTypes(visible: Set<String>) {
        calc.scenario.moveToState(Lifecycle.State.CREATED)
        CalcTestRule.seedDisplayedUnitTypes(calc.context, visible)
        calc.scenario.moveToState(Lifecycle.State.RESUMED)
        idleMain()
    }

    // ---- unit search (ported testUnitSearch, offline-safe parts) ------------

    @Test
    fun longPressCurrencyUnit_swapsInSatoshi() {
        selectUnitType("Currency")
        longClickUnit("CHF")
        typeInSearch("sato")
        clickSearchResult("Satoshi")

        // Satoshi took CHF's button
        assertUnitVisible("SAT")
        onView(allOf(withText("CHF"), isDescendantOfA(withId(R.id.unit_pager)), isDisplayed()))
            .check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist())

        clickUnit("BTC")
        clickUnit("SAT")
        // fixed ratio, independent of downloaded rates
        assertExpression("100,000,000 SAT")
    }

    @Test
    fun swapOfSelectedUnit_removesItsHighlight() {
        fun assertNotHighlighted() = calc.onActivity { a ->
            val pager = a.findViewById<View>(R.id.unit_pager)
            val buttons = ArrayList<View>()
            pager.findViewsWithText(buttons, "SAT", View.FIND_VIEWS_WITH_TEXT)
            assertEquals(1, buttons.size)
            assertFalse(buttons[0].isSelected)
        }
        selectUnitType("Currency")
        clickUnit("CHF")
        longClickUnit("CHF")
        typeInSearch("sato")
        clickSearchResult("Satoshi")

        // CHF is still the selected unit, but it has no button now
        assertUnitVisibleWithArrow("SAT")
        assertNotHighlighted()
        clickButtons("CC")
        assertNotHighlighted()
    }

    @Test
    fun swapWithSelectedHiddenUnit_showsItsNameAndHighlight() {
        selectUnitType("Currency")
        onView(allOf(withId(R.id.convert_button10), withText("More…"), isDisplayed()))
            .perform(click())
        idleMain()
        typeInSearch("sato")
        clickSearchResult("Satoshi")

        // the long press text starts with an arrow, because a unit is selected
        onView(allOf(withSubstring("CHF"), isDescendantOfA(withId(R.id.unit_pager)), isDisplayed()))
            .perform(androidx.test.espresso.action.ViewActions.longClick())
        idleMain()
        typeInSearch("sato")
        clickSearchResult("Satoshi")

        onView(allOf(withText("SAT"), isDescendantOfA(withId(R.id.unit_pager)), isDisplayed()))
            .check(matches(androidx.test.espresso.matcher.ViewMatchers.isSelected()))
    }

    @Test
    fun longPressUnit_doesNotSelectIt() {
        selectUnitType("Currency")
        longClickUnit("CHF")
        androidx.test.espresso.Espresso.pressBack()
        idleMain()
        assertExpression("")
    }

    @Test
    fun moreButtonSearch_selectsUnit() {
        selectUnitType("Currency")
        clickButtons("C")
        onView(allOf(withId(R.id.convert_button10), withText("More…"), isDisplayed()))
            .perform(click())
        idleMain()
        typeInSearch("sato")
        clickSearchResult("Satoshi")
        clickUnit("BTC")
        assertExpression("0.00000001 BTC")
    }

    @Test
    fun drawerFindUnit_jumpsToTypeAndSelectsUnit() {
        selectUnitType("Volume")
        openDrawerItem("Find Unit")
        typeInSearch("mil")
        clickSearchResult("Thousandths of an inch")

        assertExpression("Convert 1 mil to:")
        assertUnitVisibleWithArrow("in")
        assertUnitVisibleWithArrow("ft")
        clickUnit("in")
        assertExpression("0.001 in")
    }

    @Test
    fun drawerFindUnit_selectsUnitAfterReturnToApp() {
        repeat(2) { leaveAndReturn() }
        selectUnitType("Volume")
        openDrawerItem("Find Unit")
        typeInSearch("mil")
        clickSearchResult("Thousandths of an inch")

        assertExpression("Convert 1 mil to:")
        assertUnitVisibleWithArrow("in")
    }

    @Test
    fun drawerFindUnit_selectsUnitOnPageNotOpenedBefore() {
        openDrawerItem("Find Unit")
        typeInSearch("mil")
        clickSearchResult("Thousandths of an inch")
        clickUnit("in")
        openDrawerItem("Find Unit")
        typeInSearch("pt")
        clickSearchResult("Pints (US)")
        assertExpression("Convert 0.001 pt to:")
    }

    @Test
    fun drawerFindUnit_selectsUnitWhenAllTypesWereHidden() {
        showOnlyUnitTypes(emptySet())
        openDrawerItem("Find Unit")
        typeInSearch("mil")
        clickSearchResult("Thousandths of an inch")

        assertEquals(listOf("Length"), unitTypeTabs())
        assertExpression("Convert 1 mil to:")
    }

    // ---- unit selection during the page scroll ------------------------------

    @Test
    fun secondSelectionBeforePageExists_selectsLastUnit() {
        // one block, because onActivity lets the scroll finish before it starts
        calc.onActivity {
            it.selectPowerUnit("W")
            it.selectPowerUnit("kW")
        }
        settle()

        assertExpression("Convert 1 kW to:")
        assertNoPendingUnit()
    }

    @Test
    fun secondSelectionDuringScroll_selectsLastUnitAndDoesNotConvert() {
        selectUnitType("Power")
        calc.onActivity { a ->
            // the state during a scroll: the page exists and waits for W, but it
            // opens only when the scroll ends (Robolectric can't stop there)
            val viewModel = ViewModelProvider(a)[CalcViewModel::class.java]
            viewModel.setUnitToSelectAfterScroll(powerUnitPos("W"), "key_power")
            viewModel.setPageWaitingForUnit(true)

            a.selectPowerUnit("kW")
            assertFalse(Calculator.getCalculator(calc.context).isUnitSelected)

            // the scroll ends
            val page = a.supportFragmentManager.findFragmentByTag("f" + "key_power".hashCode())
            (page as ConvKeysFragment).onResume()
        }
        settle()

        assertExpression("Convert 1 kW to:")
        assertNoPendingUnit()
    }

    @Test
    fun leavingDuringScroll_doesNotSelectUnitLater() {
        // one block, because moveToState lets the scroll finish before it starts
        calc.onActivity { a ->
            a.selectPowerUnit("W")
            InstrumentationRegistry.getInstrumentation().callActivityOnPause(a)
            InstrumentationRegistry.getInstrumentation().callActivityOnResume(a)
        }
        settle()

        assertNoPendingUnit()
        assertFalse(Calculator.getCalculator(calc.context).isUnitSelected)
    }

    private fun powerUnitPos(name: String): Int {
        val power = Calculator.getCalculator(calc.context).getUnitType("key_power")
        return power.findUnitPosInUnitArray(power.getUnit(name))
    }

    private fun CalcActivity.selectPowerUnit(name: String) =
        selectUnitAtUnitArrayPos(powerUnitPos(name), "key_power")

    private fun assertNoPendingUnit() = calc.onActivity { a ->
        assertNull(ViewModelProvider(a)[CalcViewModel::class.java].unitToSelectAfterScroll)
    }

    /** Goes to the background and comes back to the calculator. */
    private fun leaveAndReturn() {
        calc.scenario.moveToState(Lifecycle.State.CREATED)
        calc.scenario.moveToState(Lifecycle.State.RESUMED)
        idleMain()
    }

    @Test
    fun moreButtonList_onMidSizeUnitType_selectsHiddenUnit() {
        // Weight has 15 units: more than the 10 buttons, fewer than the 30
        // that switch to the search dialog, so More… shows a plain list
        selectUnitType("Weight")
        clickButtons("2")
        onView(allOf(withId(R.id.convert_button10), withText("More…"), isDisplayed()))
            .perform(click())
        idleMain()
        onView(withText("Select a unit:")).inRoot(isDialog()).check(matches(isDisplayed()))

        val weight = Calculator.getCalculator(calc.context).currUnitType
        val firstHidden = weight.getUndisplayedUnitNames(9)[0].toString()
        clickDialogText(firstHidden)
        settle()
        onView(withId(R.id.textDisplay)).check { v, _ ->
            val text = (v as android.widget.EditText).text.toString()
            assertTrue("expression was \"$text\"", text.startsWith("Convert 2 ") && text.endsWith(" to:"))
        }
    }

    // ---- unit pane and currency refresh --------------------------------------

    @Test
    fun longPressEight_togglesUnitPane() {
        fun paneVisibility() = calc.onActivity { it.findViewById<View>(R.id.unit_container).visibility }
        assertEquals(View.VISIBLE, paneVisibility())
        longClickButton(R.id.eight_button)
        assertEquals(View.GONE, paneVisibility())
        longClickButton(R.id.eight_button)
        assertEquals(View.VISIBLE, paneVisibility())
    }

    @Test
    fun forcedCurrencyRefresh_offline_reportsNoInternet() {
        selectUnitType("Currency")
        longClickButton(R.id.nine_button)
        assertEquals("Update error: no internet connection", lastToast())
        assertFalse(Calculator.getCalculator(calc.context).currUnitType.isUpdating)
    }

    @Test
    fun currencyRefresh_whilePending_marksTypeUpdating() {
        calc.updates.hold = true
        selectUnitType("Currency")
        longClickButton(R.id.nine_button)
        val currency = Calculator.getCalculator(calc.context).currUnitType
        assertTrue(currency.isUpdating)
        assertTrue(calc.updates.pendingCount > 0)

        calc.updates.release()
        assertFalse(currency.isUpdating)
    }

    private fun spinningUnits(): List<String> {
        val spinning = ArrayList<String>()
        fun collect(view: View) {
            if (SpinIndicators.isSpinning(view))
                spinning.add((view as android.widget.TextView).text.toString())
            if (view is android.view.ViewGroup)
                for (i in 0 until view.childCount) collect(view.getChildAt(i))
        }
        calc.onActivity { collect(it.findViewById(R.id.unit_pager)) }
        return spinning
    }

    @Test
    fun updateIndicator_stopsOnTheSelectedUnit() {
        calc.updates.hold = true
        selectUnitType("Currency")
        longClickButton(R.id.nine_button)
        assertTrue("EUR" in spinningUnits())
        clickUnit("EUR")

        calc.updates.release()
        idleMain()
        assertEquals(emptyList<String>(), spinningUnits())
    }

    @Test
    fun updateIndicator_stopsWhenTheHistoricalDollarTakesTheButton() {
        calc.updates.hold = true
        selectUnitType("Currency")
        longClickButton(R.id.nine_button)
        longClickUnit("EUR")
        typeInSearch("1975")
        clickSearchResult("Dollars in 1975")
        assertTrue("CAD" in spinningUnits())
        assertFalse(spinningUnits().any { "1975" in it })
    }

    @Test
    fun switchToCurrency_startsOneUpdate() {
        repeat(2) { leaveAndReturn() }
        calc.updates.countStarted = 0

        selectUnitType("Currency")

        assertEquals(1, calc.updates.countStarted)
    }

    @Test
    fun returnToAppOnCurrency_startsOneUpdate() {
        selectUnitType("Currency")
        // each update fails offline, so each return tries one time again
        repeat(3) {
            calc.updates.countStarted = 0
            leaveAndReturn()
            assertEquals(1, calc.updates.countStarted)
        }
    }

    @Test
    fun returnToAppWithCurrencyHidden_startsNoUpdateUntilItIsShown() {
        selectUnitType("Currency")
        calc.updates.countStarted = 0
        showOnlyUnitTypes(emptySet())
        leaveAndReturn()
        assertEquals(0, calc.updates.countStarted)

        openDrawerItem("Find Unit")
        typeInSearch("sato")
        clickSearchResult("Satoshi")
        assertExpression("Convert 1 SAT to:")
        assertEquals(1, calc.updates.countStarted)
    }

    @Test
    fun launchOnCurrency_startsOneUpdate() {
        selectUnitType("Currency")
        calc.closeAndForgetCalculator()
        calc.updates.countStarted = 0

        calc.launch()

        assertEquals("Currency", Calculator.getCalculator(calc.context).currUnitType.unitTypeName)
        assertEquals(1, calc.updates.countStarted)
    }

    @Test
    fun currencyRefresh_whilePending_doesNotStartAnotherUpdate() {
        calc.updates.hold = true
        selectUnitType("Currency")
        longClickButton(R.id.nine_button)
        leaveAndReturn()
        assertEquals(1, calc.updates.pendingCount)

        // a later request works again
        calc.updates.release()
        calc.updates.countStarted = 0
        longClickButton(R.id.nine_button)
        assertEquals(1, calc.updates.countStarted)
    }

    @Test
    fun unitAfterTabSwitchAndSolve_showsConvertPrompt() {
        clickButtons("C12345")
        selectUnitType("Temp")
        clickButtons("26")
        selectUnitType("Energy")
        clickButtons("b")
        selectUnitType("Power")
        clickButtons("67")
        clickButtons("C4*5=")
        assertExpression("20")
        clickUnit("MW")
        assertExpression("Convert 20 MW to:")
    }
}
