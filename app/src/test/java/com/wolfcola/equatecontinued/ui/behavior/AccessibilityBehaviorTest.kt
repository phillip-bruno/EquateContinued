package com.wolfcola.equatecontinued.ui.behavior

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wolfcola.equatecontinued.R
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.assertExpression
import com.wolfcola.equatecontinued.ui.testutil.CalcRobot.clickButtons
import com.wolfcola.equatecontinued.ui.testutil.CalcTestRule
import com.wolfcola.equatecontinued.ui.testutil.idleMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Uses the calculator through the actions that TalkBack and Switch Access send. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccessibilityBehaviorTest {

    @get:Rule
    val calc = CalcTestRule()

    private fun act(id: Int, action: Int) {
        calc.onActivity { assertTrue(it.findViewById<View>(id).performAccessibilityAction(action, null)) }
        idleMain()
    }

    private fun click(id: Int) = act(id, AccessibilityNodeInfo.ACTION_CLICK)
    private fun longClick(id: Int) = act(id, AccessibilityNodeInfo.ACTION_LONG_CLICK)

    @Test
    fun holdButtons_respondToClickActions() {
        click(R.id.six_button)
        click(R.id.multiply_button)
        click(R.id.seven_button)
        assertExpression("6*7")
        click(R.id.equals_button)
        assertExpression("42")
    }

    @Test
    fun holdButtons_respondToLongClickActions() {
        click(R.id.two_button)
        longClick(R.id.multiply_button)
        click(R.id.three_button)
        assertExpression("2^3")
    }

    @Test
    fun backspace_clickActionDeletesOneCharacter() {
        clickButtons("123")
        click(R.id.backspace_button)
        assertExpression("12")
    }

    @Test
    fun displayAndPreview_giveTheirTextToScreenReaders() {
        clickButtons("6*7")
        calc.onActivity { a ->
            val display = a.findViewById<TextView>(R.id.textDisplay)
            val info = display.createAccessibilityNodeInfo()
            assertNull(info.contentDescription)
            assertEquals("6*7", info.text.toString())
            assertEquals("Calculator expression", info.hintText.toString())

            val preview = a.findViewById<TextView>(R.id.resultPreview).createAccessibilityNodeInfo()
            assertNull(preview.contentDescription)
            assertEquals("= 42", preview.text.toString())
        }
    }

    @Test
    fun historyAndDrawer_haveLabels() = checkLabels()

    @Test
    @Config(qualifiers = "+land")
    fun historyAndDrawer_haveLabelsInLandscape() = checkLabels()

    private fun checkLabels() {
        calc.onActivity { a ->
            assertEquals("Result history",
                a.findViewById<View>(R.id.result_recycler_view).contentDescription)
            assertEquals("Unit type tabs",
                a.findViewById<View>(R.id.unit_type_titles).contentDescription)
            assertEquals("Navigation menu",
                a.findViewById<DrawerLayout>(R.id.drawer_layout).getDrawerTitle(GravityCompat.START))
        }
    }
}
