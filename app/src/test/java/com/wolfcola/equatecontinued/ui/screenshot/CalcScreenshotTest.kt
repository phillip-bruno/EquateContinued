package com.wolfcola.equatecontinued.ui.screenshot

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wolfcola.equatecontinued.R
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickButtons
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickUnit
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.longClickButton
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.selectUnitType
import com.wolfcola.equatecontinued.ui.testutil.CalcTestRule
import com.wolfcola.equatecontinued.ui.testutil.LANDSCAPE
import com.wolfcola.equatecontinued.ui.testutil.NIGHT
import com.wolfcola.equatecontinued.ui.testutil.TABLET
import com.wolfcola.equatecontinued.ui.testutil.snap
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Main calculator screen. Content is limited to things that don't change
 * between runs: no dates, version names or downloaded rates.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalcScreenshotTest {

    @get:Rule
    val calc = CalcTestRule()

    private fun fillHistory() {
        clickButtons("12+30=")       // plain result
        clickButtons("3")
        clickUnit("ft")
        clickUnit("in")               // unit conversion result
        clickButtons("C1/3=")        // long decimal
        clickButtons("C123456789*987654321=")  // large number
        clickButtons("C1+=")         // trailing operator is dropped
    }

    @Test
    fun launch() = snap("calc_launch")

    @Test
    @Config(qualifiers = NIGHT)
    fun launch_dark() = snap("calc_launch_dark")

    @Test
    fun livePreview() {
        clickButtons("(.1)4")
        snap("calc_live_preview")
    }

    @Test
    @Config(qualifiers = NIGHT)
    fun livePreview_dark() {
        clickButtons("(.1)4")
        snap("calc_live_preview_dark")
    }

    @Test
    fun historyFilled() {
        fillHistory()
        snap("calc_history")
    }

    @Test
    fun unitSelected() {
        clickButtons("12")
        selectUnitType("Volume")
        clickUnit("qt")
        snap("calc_unit_selected")
    }

    @Test
    @Config(qualifiers = NIGHT)
    fun unitSelected_dark() {
        clickButtons("12")
        selectUnitType("Volume")
        clickUnit("qt")
        snap("calc_unit_selected_dark")
    }

    @Test
    fun currencyUpdating() {
        calc.updates.hold = true
        selectUnitType("Currency")
        longClickButton(R.id.nine_button)
        snap("calc_currency_updating")
    }

    @Test
    fun unitPaneHidden() {
        clickButtons("42")
        longClickButton(R.id.eight_button)
        snap("calc_unit_pane_hidden")
    }

    @Test
    fun noUnitTypes() {
        CalcTestRule.seedDisplayedUnitTypes(calc.context, emptySet())
        calc.scenario.recreate()
        snap("calc_no_unit_types")
    }

    @Test
    @Config(fontScale = 1.3f)
    fun longExpression_largeFont() {
        clickButtons("123456789+987654321*12345-6789/3")
        snap("calc_long_expression_font130")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun landscape() {
        fillHistory()
        clickButtons("7*6")
        snap("calc_landscape")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun tablet() {
        fillHistory()
        clickButtons("7*6")
        snap("calc_tablet")
    }
}
