package com.wolfcola.equatecontinued.ui.testutil

import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.BoundedMatcher
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import com.google.android.material.tabs.TabLayout
import com.wolfcola.equatecontinued.R
import org.hamcrest.Description
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.anyOf
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast
import java.time.Duration

/**
 * Port of the old instrumented EspressoTestUtils to the current widgets
 * (ViewPager2 + TabLayout for unit types, RecyclerView for history).
 *
 * [clickButtons] keeps the old string DSL: each char is a key, "b" is
 * backspace, "C" clear, "E" the EE long-press, "^" the power long-press,
 * "a<n>" clicks the answer n results back and "q<n>" the query n back.
 */
object CalcRobot {

    // Espresso is on the classpath, so the app uses long_click_timeout_test
    // (1000 ms) for its custom hold buttons.
    const val APP_HOLD_MS = 1000L

    /** Holds long enough for an AnimatedHoldButton long-click (10 color steps + flash). */
    const val ANIMATED_LONG_HOLD_MS = APP_HOLD_MS + 300

    /** Holds long enough for the AnimatedHoldButton extra-long click. */
    const val ANIMATED_EXTRA_LONG_HOLD_MS = APP_HOLD_MS + 2600

    /** Prefix on convert buttons while a unit is selected (R.string.convert_arrow, NBSP). */
    const val ARROW = "➜\u00a0"

    private val numButtonIds = intArrayOf(
        R.id.zero_button, R.id.one_button, R.id.two_button, R.id.three_button,
        R.id.four_button, R.id.five_button, R.id.six_button, R.id.seven_button,
        R.id.eight_button, R.id.nine_button,
    )

    fun clickButtons(keys: String) {
        var i = 0
        while (i < keys.length) {
            when (val c = keys[i]) {
                'a' -> clickHistoryAnswer(keys[++i].digitToInt())
                'q' -> clickHistoryQuery(keys[++i].digitToInt())
                '^' -> holdButton(R.id.multiply_button, ANIMATED_LONG_HOLD_MS)
                'E' -> holdButton(R.id.percent_button, ANIMATED_LONG_HOLD_MS)
                else -> onView(withId(buttonId(c))).perform(click())
            }
            i++
        }
        idleMain()
    }

    fun buttonId(c: Char): Int = when (c) {
        '+' -> R.id.plus_button
        '-' -> R.id.minus_button
        '*' -> R.id.multiply_button
        '/' -> R.id.divide_button
        '.' -> R.id.decimal_button
        '=' -> R.id.equals_button
        '%' -> R.id.percent_button
        '(' -> R.id.open_para_button
        ')' -> R.id.close_para_button
        'b' -> R.id.backspace_button
        'C' -> R.id.clear_button
        in '0'..'9' -> numButtonIds[c.digitToInt()]
        else -> throw IllegalArgumentException("No button for \"$c\"")
    }

    /** Presses a calculator button for [ms], then releases it. */
    fun holdButton(id: Int, ms: Long) {
        onView(withId(id)).perform(hold(ms))
        idleMain()
    }

    /** Standard Android long-press (plain Buttons: C, 8, 9; preview; units; history). */
    val LONG_PRESS_MS: Long get() = ViewConfiguration.getLongPressTimeout() + 300L

    /**
     * Long-press by holding the view itself. Espresso's longClick() under
     * Robolectric sends the UP to the topmost window, so when the long press
     * opens a dialog the UP lands outside it and cancels it.
     */
    fun longClickButton(id: Int) {
        onView(withId(id)).perform(hold(LONG_PRESS_MS))
        idleMain()
    }

    // ---- assertions on the display ---------------------------------------

    fun assertExpression(expected: String) {
        onView(withId(R.id.textDisplay)).check(matches(editTextEquals(expected)))
    }

    /** Reads the expression from the activity, e.g. while a dialog has focus. */
    fun expressionText(scenario: androidx.test.core.app.ActivityScenario<*>): String {
        var text = ""
        scenario.onActivity { text = it.findViewById<EditText>(R.id.textDisplay).text.toString() }
        return text
    }

    fun assertPreview(expected: String) {
        onView(withId(R.id.resultPreview)).check(matches(allOf(isDisplayed(), withText(expected))))
    }

    fun assertPreviewGone() {
        onView(withId(R.id.resultPreview)).check { view, _ ->
            check(view.visibility == View.GONE) { "resultPreview visible: ${(view as TextView).text}" }
        }
    }

    private fun editTextEquals(expected: String): Matcher<View> =
        object : BoundedMatcher<View, EditText>(EditText::class.java) {
            override fun describeTo(description: Description) {
                description.appendText("expression text \"$expected\"")
            }

            override fun matchesSafely(item: EditText) = item.text.toString() == expected
        }

    // ---- unit types and units --------------------------------------------

    /**
     * Switches to the unit type tab named [tabName]. Jumps the pager without
     * the smooth scroll: the app logic under test (onPageSelected) runs the
     * same, and the animation doesn't depend on Robolectric's frame clock.
     */
    fun selectUnitType(tabName: String) {
        val index = unitTypeTabs().indexOf(tabName)
        if (index < 0) throw AssertionError("No unit type tab \"$tabName\" in ${unitTypeTabs()}")
        onView(withId(R.id.unit_pager)).perform(object : ViewAction {
            override fun getConstraints(): Matcher<View> = isAssignableFrom(ViewPager2::class.java)
            override fun getDescription() = "jump to unit type $tabName"
            override fun perform(uiController: UiController, view: View) {
                (view as ViewPager2).setCurrentItem(index, false)
                uiController.loopMainThreadUntilIdle()
            }
        })
        settle()
    }

    /** Visible unit type tab names, in order. */
    fun unitTypeTabs(): List<String> {
        var names = emptyList<String>()
        onView(withId(R.id.unit_type_titles)).check { view, _ ->
            val tabs = view as TabLayout
            names = (0 until tabs.tabCount).map { tabs.getTabAt(it)!!.text.toString().trim() }
        }
        return names
    }

    private fun unitButton(unitName: String): Matcher<View> = allOf(
        anyOf(withText(unitName), withText(ARROW + unitName)),
        isDescendantOfA(withId(R.id.unit_pager)),
        isDisplayed(),
    )

    fun clickUnit(unitName: String) {
        onView(unitButton(unitName)).perform(click())
        idleMain()
    }

    fun longClickUnit(unitName: String) {
        onView(unitButton(unitName)).perform(hold(LONG_PRESS_MS))
        idleMain()
    }

    fun assertUnitVisible(text: String) {
        onView(allOf(withText(text), isDescendantOfA(withId(R.id.unit_pager)), isDisplayed()))
            .check(matches(isDisplayed()))
    }

    fun assertUnitVisibleWithArrow(unitName: String) = assertUnitVisible(ARROW + unitName)

    // ---- history ----------------------------------------------------------

    fun historyCount(): Int {
        var count = 0
        onView(withId(R.id.result_recycler_view)).check { view, _ ->
            count = (view as RecyclerView).adapter?.itemCount ?: 0
        }
        return count
    }

    fun clickHistoryAnswer(back: Int = 0) =
        actOnHistoryChild(back, R.id.list_item_result_textPrevAnswer, click())

    fun clickHistoryQuery(back: Int = 0) =
        actOnHistoryChild(back, R.id.list_item_result_textPrevQuery, click())

    fun longClickHistoryAnswer(back: Int = 0) =
        actOnHistoryChild(back, R.id.list_item_result_textPrevAnswer, hold(LONG_PRESS_MS))

    private fun actOnHistoryChild(back: Int, childId: Int, action: ViewAction) {
        val pos = historyCount() - 1 - back
        onView(withId(R.id.result_recycler_view)).perform(
            RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                pos, onChild(childId, action)
            )
        )
        idleMain()
    }

    // ---- drawer, dialogs and search ---------------------------------------

    /**
     * Opens the nav drawer through DrawerLayout itself. espresso-contrib's
     * DrawerActions registers a global idling resource that never goes idle
     * under Robolectric's paused clock, which stalls every later test.
     */
    fun openDrawer() {
        onView(withId(R.id.drawer_layout)).perform(object : ViewAction {
            override fun getConstraints(): Matcher<View> = isAssignableFrom(DrawerLayout::class.java)
            override fun getDescription() = "open nav drawer"
            override fun perform(uiController: UiController, view: View) {
                // no animation: ViewDragHelper's settle doesn't finish under the paused clock
                (view as DrawerLayout).openDrawer(GravityCompat.START, false)
                uiController.loopMainThreadUntilIdle()
            }
        })
        settle()
    }

    /** Opens a nav drawer item by its title (e.g. "Find Unit", "Settings"). */
    fun openDrawerItem(title: String) {
        openDrawer()
        onView(allOf(withText(title), isDisplayed())).perform(click())
        settle()
    }

    /** Types into the search box of the open unit search dialog and waits for the filter. */
    fun typeInSearch(text: String) {
        onView(allOf(isAssignableFrom(EditText::class.java), isDisplayed()))
            .inRoot(isDialog())
            .perform(typeText(text))
        waitForFilter()
    }

    fun clickSearchResult(name: String) {
        onView(allOf(withId(R.id.search_dialog_name_textView), withText(name)))
            .inRoot(isDialog())
            .perform(click())
        settle()
    }

    /** android.widget.Filter publishes from a worker thread; wait for it to land. */
    fun waitForFilter() {
        repeat(50) {
            Thread.sleep(20)
            idleMain()
        }
    }

    fun clickDialogText(text: String) {
        onView(withText(text)).inRoot(isDialog())
            .perform(click())
        idleMain()
    }

    // ---- toasts -----------------------------------------------------------

    fun lastToast(): String? = ShadowToast.getTextOfLatestToast()?.toString()

    fun toastShown(text: String): Boolean = ShadowToast.showedToast(text)

    // ---- timing ------------------------------------------------------------

    /** Lets animations (ripples, pager scrolls, dialog fades) finish. */
    fun settle(ms: Long = 1500) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    }

    // ---- view actions ------------------------------------------------------

    /** Presses down, keeps the main loop running for [ms], then releases. */
    fun hold(ms: Long): ViewAction = object : ViewAction {
        override fun getConstraints(): Matcher<View> = isDisplayed()
        override fun getDescription() = "hold for $ms ms"
        override fun perform(uiController: UiController, view: View) {
            val xy = IntArray(2).also { view.getLocationOnScreen(it) }
            val x = xy[0] + view.width / 2f
            val y = xy[1] + view.height / 2f
            val downTime = SystemClock.uptimeMillis()
            val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
            view.dispatchTouchEvent(down)
            uiController.loopMainThreadForAtLeast(ms)
            val upTime = SystemClock.uptimeMillis()
            val up = MotionEvent.obtain(downTime, upTime, MotionEvent.ACTION_UP, x, y, 0)
            view.dispatchTouchEvent(up)
            uiController.loopMainThreadUntilIdle()
            down.recycle()
            up.recycle()
        }
    }

    private fun onChild(childId: Int, action: ViewAction): ViewAction = object : ViewAction {
        override fun getConstraints(): Matcher<View> = isDisplayed()
        override fun getDescription() = "perform ${action.description} on child $childId"
        override fun perform(uiController: UiController, view: View) {
            action.perform(uiController, view.findViewById(childId))
        }
    }
}
