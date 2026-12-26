package com.wolfcola.equatecontinued.ui.behavior

import android.content.ClipboardManager
import android.view.Gravity
import androidx.lifecycle.Lifecycle
import androidx.preference.PreferenceManager
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.DrawerMatchers.isClosed
import androidx.test.espresso.contrib.DrawerMatchers.isOpen
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withSubstring
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wolfcola.equatecontinued.Calculator
import com.wolfcola.equatecontinued.R
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.ANIMATED_EXTRA_LONG_HOLD_MS
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.ANIMATED_LONG_HOLD_MS
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickDialogText
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.historyCount
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.holdButton
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.lastToast
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.longClickButton
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.longClickHistoryAnswer
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.selectUnitType
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.settle
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.unitTypeTabs
import com.wolfcola.equatecontinued.ui.testutil.idleMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.assertExpression
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.assertPreview
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.assertPreviewGone
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickButtons
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickHistoryAnswer
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickHistoryQuery
import com.wolfcola.equatecontinued.ui.testutil.CalcTestRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

// NATIVE: views really draw, so draw-driven animations (drawer slide) run
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalcInputBehaviorTest {

    @get:Rule
    val calc = CalcTestRule()

    // ---- ported from TestEspressoCalcActivity -----------------------------

    @Test
    fun calcActivity_basicFlow() {
        clickButtons("C")
        assertExpression("")
        assertPreviewGone()

        clickButtons("(")
        assertExpression("(")
        clickButtons(".")
        assertExpression("(.")
        clickButtons("1")
        assertExpression("(.1")
        assertPreview("= 0.1")

        clickButtons("+b")
        assertExpression("(.1")

        clickButtons(")4")
        assertExpression("(.1)*4")
        assertPreview("= 0.4")

        clickButtons("=")
        assertExpression("0.4")
        assertPreviewGone()

        clickButtons("C2E2+5%=")
        assertExpression("210")

        clickHistoryQuery()
        assertExpression("2E2+5%")

        clickButtons("bb56=")
        assertExpression("256")

        clickButtons("+")
        clickHistoryAnswer()
        clickButtons("=")
        assertExpression("512")

        clickButtons("Ca1+a0=")
        assertExpression("768")
    }

    @Test
    fun oldSequence() {
        clickButtons("C(.1+b)4")
        assertExpression("(.1)*4")
        clickButtons("=")
        assertExpression("0.4")

        // 0.4 divided by the last answer
        clickButtons("/a0=")
        assertExpression("1")

        clickButtons("q1bbb-6.1E0)^(a0+q0=")
        assertExpression("36")

        clickButtons("1/2=")
        assertExpression("0.5")

        clickButtons("a0+ba0=")
        assertExpression("Syntax Error")

        // clearing the error and clicking it again does nothing
        clickButtons("ba0")
        assertExpression("")
        clickButtons("=")
        assertExpression("")
        clickButtons("-=")
        assertExpression("")

        clickButtons("54+46=")
        assertExpression("100")
    }

    @Test
    fun equalsTogglesScientificNotation() {
        clickButtons("C.00001=")
        assertExpression("1E-5")
        clickButtons("=")
        assertExpression("0.00001")

        clickButtons("C100*74=")
        assertExpression("7,400")
        clickButtons("=")
        assertExpression("7.4E3")
    }

    // ---- display interactions ---------------------------------------------

    @Test
    fun tappingPreview_solvesLikeEquals() {
        clickButtons("12*3")
        assertPreview("= 36")
        onView(withId(R.id.resultPreview)).perform(click())
        idleMain()
        assertExpression("36")
        assertPreviewGone()
        assertEquals(1, historyCount())
    }

    @Test
    fun longPressPreview_copiesToClipboard() {
        clickButtons("12*3")
        CalcRobot.longClickButton(R.id.resultPreview)

        val clipboard = calc.context.getSystemService(ClipboardManager::class.java)
        assertEquals("= 36", clipboard.primaryClip!!.getItemAt(0).text.toString())
        assertEquals("Copied: \"= 36\"", lastToast())
        // copying does not solve
        assertExpression("12*3")
    }

    @Test
    fun holdingBackspace_keepsDeleting() {
        clickButtons("123456789")
        holdButton(R.id.backspace_button, 3000)
        assertExpression("")
    }

    @Test
    fun tappingBackspace_deletesOneChar() {
        clickButtons("123b")
        assertExpression("12")
    }

    // ---- long-press secondary functions -------------------------------------

    @Test
    fun longPressMultiply_insertsPower() {
        clickButtons("2")
        holdButton(R.id.multiply_button, ANIMATED_LONG_HOLD_MS)
        clickButtons("10")
        assertExpression("2^10")
        assertPreview("= 1,024")
    }

    @Test
    fun longPressMinus_negates() {
        clickButtons("5")
        holdButton(R.id.minus_button, ANIMATED_LONG_HOLD_MS)
        assertExpression("-5")
        clickButtons("+8=")
        assertExpression("3")
    }

    /** Equals on a number without an operator changes the notation, also for a negative number. */
    @Test
    fun negateThenEquals_togglesScientificNotation() {
        clickButtons("5=")
        assertExpression("5E0")
        clickButtons("C5")
        holdButton(R.id.minus_button, ANIMATED_LONG_HOLD_MS)
        clickButtons("=")
        assertExpression("-5E0")
        clickButtons("=")
        assertExpression("-5")
    }

    @Test
    fun longPressDivide_inverts() {
        clickButtons("4")
        holdButton(R.id.divide_button, ANIMATED_LONG_HOLD_MS)
        clickButtons("=")
        assertExpression("0.25")
    }

    @Test
    fun longPressPercent_insertsEE() {
        clickButtons("3E2=")
        assertExpression("300")
    }

    @Test
    fun extraLongPressPercent_swapsPercentAndEE() {
        holdButton(R.id.percent_button, ANIMATED_EXTRA_LONG_HOLD_MS)

        assertEquals("Button changed to EE", lastToast())
        val prefs = Calculator.getCalculator(calc.context).mPreferences
        assertEquals("EE", prefs.percentButMain)
        assertEquals("%", prefs.percentButSec)

        // a tap now gives E, a long press gives %
        clickButtons("3")
        onView(withId(R.id.percent_button)).perform(click())
        clickButtons("2=")
        assertExpression("300")
        clickButtons("C50")
        holdButton(R.id.percent_button, ANIMATED_LONG_HOLD_MS)
        clickButtons("=")
        assertExpression("0.5")
    }

    // ---- history -------------------------------------------------------------

    @Test
    fun history_addsOneEntryPerSolve() {
        assertEquals(0, historyCount())
        clickButtons("1+1=2+2=")
        assertEquals(2, historyCount())
    }

    @Test
    fun history_longPressDeletesEntry() {
        clickButtons("1+1=2+2=")
        longClickHistoryAnswer(0)
        assertEquals(1, historyCount())
        assertEquals("Result Deleted", lastToast())

        // the remaining entry is the older one
        clickButtons("C")
        CalcRobot.clickHistoryAnswer(0)
        assertExpression("2")
    }

    // ---- reset dialog (long-press C) -----------------------------------------

    @Test
    fun resetDialog_clearHistory() {
        clickButtons("1+1=2+2=")
        longClickButton(R.id.clear_button)
        clickDialogText("Clear all history")

        assertEquals(0, historyCount())
        assertEquals("History cleared", lastToast())
    }

    @Test
    fun resetDialog_factoryReset_clearsEverything() {
        PreferenceManager.getDefaultSharedPreferences(calc.context).edit()
            .putString("canary", "x").commit()
        clickButtons("1+1=7")

        longClickButton(R.id.clear_button)
        clickDialogText("Calculator factory reset")
        clickDialogText("OK")

        assertEquals(0, historyCount())
        assertExpression("")
        assertEquals("Calculator reset", lastToast())
        assertFalse(PreferenceManager.getDefaultSharedPreferences(calc.context).contains("canary"))
    }

    @Test
    fun factoryReset_restoresPercentButtonLabel() {
        holdButton(R.id.percent_button, ANIMATED_EXTRA_LONG_HOLD_MS)
        onView(withId(R.id.percent_button)).check(matches(withText("EE")))

        calc.onActivity { it.resetCalculator() }

        onView(withId(R.id.percent_button)).check(matches(withText("%")))
    }

    @Test
    fun contextMenu_selectAllSelectsTheExpression() {
        clickButtons("123")
        calc.onActivity { a ->
            val display = a.findViewById<android.widget.EditText>(R.id.textDisplay)
            display.onTextContextMenuItem(android.R.id.selectAll)
            assertEquals(0, display.selectionStart)
            assertEquals(3, display.selectionEnd)
        }
        clickButtons("7")
        assertExpression("7")
    }

    @Test
    fun contextMenu_pasteAsPlainTextGoesToTheCalculator() {
        calc.context.getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(android.content.ClipData.newPlainText(null, "4*5"))
        calc.onActivity { a ->
            a.findViewById<android.widget.EditText>(R.id.textDisplay)
                .onTextContextMenuItem(android.R.id.pasteAsPlainText)
        }
        assertExpression("4*5")
    }

    @Test
    fun resetDialog_factoryResetCancel_keepsState() {
        clickButtons("1+1=")
        longClickButton(R.id.clear_button)
        clickDialogText("Calculator factory reset")
        clickDialogText("Cancel")

        assertEquals(1, historyCount())
        assertExpression("2")
    }

    // ---- lifecycle -------------------------------------------------------------

    @Test
    fun recreate_keepsExpressionHistoryAndTab() {
        clickButtons("1+1=3*")
        selectUnitType("Volume")

        calc.scenario.recreate()
        idleMain()

        assertExpression("3*")
        assertEquals(1, historyCount())
        calc.onActivity { a ->
            val pager = a.findViewById<androidx.viewpager2.widget.ViewPager2>(R.id.unit_pager)
            assertEquals(unitTypeTabs().indexOf("Volume"), pager.currentItem)
        }
    }

    @Test
    fun relaunchAfterProcessDeath_restoresSavedState() {
        clickButtons("1+1=3*4")
        calc.closeAndForgetCalculator()

        calc.launch()
        assertExpression("3*4")
        assertEquals(1, historyCount())
    }

    @Test
    fun freshLaunch_showsAppNamePlaceholder() {
        assertExpression(calc.context.getString(R.string.app_name))
    }

    // ---- drawer -----------------------------------------------------------------

    @Test
    fun longPressEquals_opensDrawer_backClosesIt() {
        holdButton(R.id.equals_button, ANIMATED_LONG_HOLD_MS)
        settle()
        onView(withId(R.id.drawer_layout)).check(matches(isOpen(Gravity.START)))

        pressBack()
        settle()
        onView(withId(R.id.drawer_layout)).check(matches(isClosed(Gravity.START)))
        assertEquals(Lifecycle.State.RESUMED, calc.scenario.state)
    }

    @Test
    fun drawerAbout_showsVersion() {
        val version = calc.context.packageManager
            .getPackageInfo(calc.context.packageName, 0).versionName
        CalcRobot.openDrawerItem("About")
        onView(withSubstring("Version:")).inRoot(isDialog()).check(matches(withText("Version: $version")))
    }
}
