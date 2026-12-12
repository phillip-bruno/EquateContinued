package com.wolfcola.equatecontinued.ui.behavior

import android.view.View
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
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
import org.hamcrest.Matchers.allOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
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
    fun tappingUnitHistory_reenablesHiddenUnitType() {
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
        assertExpression("12")
    }

    @Ignore("likely bug (seen under Robolectric, not yet on a device): re-enabling the unit type " +
        "rebuilds the pager adapter, so onPageSelected can't find the new fragment and the unit isn't selected")
    @Test
    fun knownBug_tappingUnitHistory_selectsUnitAfterReenabling() {
        clickButtons("1")
        clickUnit("ft")
        clickUnit("in")
        CalcTestRule.seedDisplayedUnitTypes(calc.context,
            ResourceArrayParser.getUnitTypeKeyArrayList(calc.context.resources).toSet() - "key_len")
        calc.scenario.recreate()
        idleMain()
        clickButtons("C")
        clickHistoryAnswer(0)
        settle()
        assertExpression("12 in")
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

    // ---- unit search (ported testUnitSearch, offline-safe parts) ------------

    @Test
    fun longPressCurrencyUnit_swapsInSatoshi() {
        selectUnitType("Currency")
        longClickUnit("CHF")
        typeInSearch("sato")
        clickSearchResult("Satoshi")

        // Satoshi took CHF's button (shown with an arrow: the long press also
        // selected CHF, see knownBug_longPressUnitDoesNotSelectIt)
        assertUnitVisibleWithArrow("SAT")
        onView(allOf(withText("CHF"), isDescendantOfA(withId(R.id.unit_pager)), isDisplayed()))
            .check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist())

        // the release of the long press also selects the unit (see knownBug test), so clear first
        clickButtons("CC")
        clickUnit("BTC")
        clickUnit("SAT")
        // fixed ratio, independent of downloaded rates
        assertExpression("100,000,000 SAT")
    }

    @Ignore("known bug: ConvKeysFragment's long-click listener returns false, so releasing a long press also clicks (selects) the unit")
    @Test
    fun knownBug_longPressUnitDoesNotSelectIt() {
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

    // ---- known bugs carried over from the old suite's TODOs -----------------

    @Ignore("known bug: selecting a unit after a solve on another tab doesn't show the convert prompt")
    @Test
    fun knownBug_unitAfterTabSwitchAndSolve() {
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

    @Ignore("known bug: picking Pints from Find Unit while a conversion is pending")
    @Test
    fun knownBug_findUnitWhileConverting() {
        openDrawerItem("Find Unit")
        typeInSearch("mil")
        clickSearchResult("Thousandths of an inch")
        clickUnit("in")
        openDrawerItem("Find Unit")
        typeInSearch("pt")
        clickSearchResult("Pints (US)")
        assertExpression("Convert 0.0001 pt to:")
    }
}
