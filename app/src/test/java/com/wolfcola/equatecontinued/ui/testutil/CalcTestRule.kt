package com.wolfcola.equatecontinued.ui.testutil

import android.content.Context
import android.net.ConnectivityManager
import android.os.Looper
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.wolfcola.equatecontinued.Calculator
import com.wolfcola.equatecontinued.unit.updater.UnitUpdater
import com.wolfcola.equatecontinued.view.CalcActivity
import com.wolfcola.equatecontinued.view.SettingsActivity
import org.junit.rules.ExternalResource
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast
import java.util.concurrent.Executor

/**
 * Launches [CalcActivity] from a clean slate for each test:
 * - fresh [Calculator] singleton, no saved_data.json, empty prefs
 * - What's New dialog already seen (unless [firstLaunch])
 * - no network, and currency updates run on [updates] instead of a thread,
 *   so nothing reaches FloatRates/Coinpaprika and results are deterministic
 *
 * @param beforeLaunch runs after the reset and before the activity starts,
 *   e.g. to seed preferences
 */
class CalcTestRule(
    private val firstLaunch: Boolean = false,
    private val beforeLaunch: (Context) -> Unit = {},
) : ExternalResource() {

    lateinit var scenario: ActivityScenario<CalcActivity>
        private set

    val updates = ControlledExecutor()

    val context: Context get() = ApplicationProvider.getApplicationContext()

    override fun before() {
        resetAppState(context, seedWhatsNewSeen = !firstLaunch)
        UnitUpdater.setExecutorForTest(updates)
        beforeLaunch(context)
        launch()
    }

    override fun after() {
        dismissDialogs()
        if (::scenario.isInitialized) scenario.close()
        UnitUpdater.setExecutorForTest(null)
        Calculator.resetInstanceForTest()
    }

    /**
     * A dialog left showing outlives its activity as a window root, and the
     * next test's Espresso calls would find it, so close them all.
     */
    fun dismissDialogs() {
        ShadowDialog.getShownDialogs().toList().forEach { if (it.isShowing) it.dismiss() }
        idleMain()
        ShadowDialog.reset()
    }

    /** Starts the activity again, e.g. after [closeAndForgetCalculator]. */
    fun launch() {
        // Build the singleton from this test's Application first. Otherwise the
        // first getCalculator() comes from CalcViewModel, whose Application can be
        // a previous test's (AndroidViewModelFactory caches it statically), and
        // the calculator would load that test's saved_data.json.
        Calculator.getCalculator(context)
        scenario = ActivityScenario.launch(CalcActivity::class.java)
        idleMain()
    }

    /**
     * Closes the activity (which saves state in onPause) and drops the
     * in-memory calculator, so the next [launch] reads saved_data.json, as
     * after the process is killed.
     */
    fun closeAndForgetCalculator() {
        scenario.close()
        Calculator.resetInstanceForTest()
    }

    fun <T> onActivity(block: (CalcActivity) -> T): T {
        var result: T? = null
        scenario.onActivity { result = block(it) }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    companion object {
        fun resetAppState(context: Context, seedWhatsNewSeen: Boolean = true) {
            Calculator.resetInstanceForTest()
            context.deleteFile("saved_data.json")
            PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
            val private = context.getSharedPreferences(CalcActivity.PRIVATE_PREF, Context.MODE_PRIVATE)
            private.edit().clear().commit()
            if (seedWhatsNewSeen) private.edit().putInt(CalcActivity.VERSION_KEY, Int.MAX_VALUE).commit()
            disableNetwork(context)
            ShadowToast.reset()
        }

        @Suppress("DEPRECATION")
        fun disableNetwork(context: Context) {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            shadowOf(cm).setActiveNetworkInfo(null)
            shadowOf(cm).setDefaultNetworkActive(false)
        }

        /** Sets the displayed unit types before the activity reads them. */
        fun seedDisplayedUnitTypes(context: Context, keys: Set<String>) {
            PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putStringSet(SettingsActivity.UNIT_TYPE_PREF_KEY, keys).commit()
        }
    }
}

/** Runs every task posted to the main looper that is due now. */
fun idleMain() = shadowOf(Looper.getMainLooper()).idle()

/**
 * Executor for currency updates. Runs tasks inline by default; with
 * [hold] = true it queues them until [release], so a test can look at the
 * "updating" state.
 */
class ControlledExecutor : Executor {
    var hold = false

    /** Number of updates that the app started, also those that are done. */
    var countStarted = 0

    private val pending = ArrayDeque<Runnable>()

    val pendingCount: Int get() = pending.size

    override fun execute(command: Runnable) {
        countStarted++
        if (hold) pending.addLast(command) else command.run()
    }

    fun release() {
        hold = false
        while (pending.isNotEmpty()) pending.removeFirst().run()
        idleMain()
    }
}
