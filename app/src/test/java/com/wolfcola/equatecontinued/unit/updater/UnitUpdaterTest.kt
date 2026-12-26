package com.wolfcola.equatecontinued.unit.updater

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wolfcola.equatecontinued.ui.testutil.ControlledExecutor
import com.wolfcola.equatecontinued.ui.testutil.idleMain
import com.wolfcola.equatecontinued.unit.UnitTypeList
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UnitUpdaterTest {

    /** Throws in the background part of the update. */
    private class BrokenNetworkContext(base: Context) : ContextWrapper(base) {
        override fun getApplicationContext(): Context = this
        override fun getSystemService(name: String): Any? =
            if (name == CONNECTIVITY_SERVICE) throw IllegalStateException("test")
            else super.getSystemService(name)
    }

    @After
    fun restoreExecutor() = UnitUpdater.setExecutorForTest(null)

    @Test
    fun updateWithException_endsAndAllowsTheNextUpdate() {
        val updates = ControlledExecutor()
        UnitUpdater.setExecutorForTest(updates)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val currency = UnitTypeList(context.resources).get("key_currency")
        val updater = UnitUpdater(BrokenNetworkContext(context))

        repeat(2) {
            updater.update(currency, true)
            idleMain()
            assertFalse(currency.isUpdating)
        }
        assertEquals(2, updates.countStarted)
    }
}
