package com.wolfcola.equatecontinued

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wolfcola.equatecontinued.unit.UnitHistCurrency
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowToast

/**
 * Loads saved files, also from the released version 2.3.0 and with damaged
 * sections. The file saved_data_v2.3.0.json was written by that version: it has
 * a swapped Length button ("mil" on the first button), the year 1990 for the
 * historical dollar, a changed EUR rate and a swapped percent button.
 */
@RunWith(AndroidJUnit4::class)
class SavedStateTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val fixture = javaClass.getResource("/saved_data_v2.3.0.json")!!.readText()

    @Before
    @After
    fun reset() {
        Calculator.resetInstanceForTest()
        context.deleteFile(FILE)
        ShadowToast.reset()
    }

    private fun load(json: String): Calculator {
        Calculator.resetInstanceForTest()
        context.openFileOutput(FILE, Context.MODE_PRIVATE).use { it.write(json.toByteArray()) }
        return Calculator.getCalculator(context)
    }

    private fun load(change: JSONObject.() -> Unit) = load(JSONObject(fixture).apply(change).toString())

    private fun saveAndLoad(calc: Calculator): Calculator {
        calc.saveState()
        Calculator.resetInstanceForTest()
        return Calculator.getCalculator(context)
    }

    private fun JSONObject.unitType(name: String): JSONObject {
        val types = getJSONObject("unit_type_array").getJSONArray("unit_type_map")
        return (0 until types.length()).map { types.getJSONObject(it) }.first { it.getString("name") == name }
    }

    private fun Calculator.length() = unitTypeList.get("key_len")
    private fun Calculator.currency() = unitTypeList.get("key_currency")
    private fun Calculator.histUnit() = currency().getUnitPosInUnitArray(5) as UnitHistCurrency

    private fun assertFixtureUnits(calc: Calculator) {
        assertEquals("mil", calc.length().getUnit(0).toString())
        assertEquals("in", calc.length().getUnit(12).toString())
        assertEquals(0.5, calc.currency().getUnit("EUR").value, 0.0)
        assertEquals("USD [1990]", calc.histUnit().toString())
    }

    @Test
    fun releasedFile_loadsAllSections() {
        val calc = load(fixture)

        assertEquals("7*8", calc.toString())
        assertEquals("EE", calc.mPreferences.percentButMain)
        assertEquals("%", calc.mPreferences.percentButSec)
        assertEquals(2, calc.resultList.size)
        assertFixtureUnits(calc)
        assertNull(ShadowToast.getLatestToast())
    }

    @Test
    fun releasedFile_repairsButtonPositionsInHistory() {
        val result = load(fixture).resultList[1]

        assertEquals("mil", result.textAnswer.substringAfter(" "))
        assertEquals(12, result.answerUnitPos)
        assertEquals(12, result.queryUnitPos)
    }

    /** Old button positions, with names that are different from the current names. */
    private fun assertRepairedPosition(savedName: String, expectedName: String) {
        val calc = load {
            getJSONArray("result_list").getJSONObject(1).apply {
                put("unit_type_key", "key_currency")
                put("query_unit", 1).put("answer_unit", 1)
                put("query_unit_text", savedName).put("answer_unit_text", savedName)
            }
        }
        val result = calc.resultList[1]
        for (pos in listOf(result.queryUnitPos, result.answerUnitPos))
            assertEquals(expectedName, calc.currency().getUnitPosInUnitArray(pos).toString())
    }

    @Test
    fun releasedFile_repairsPositionOfHistoricalDollarWithOtherYear() =
        assertRepairedPosition("USD [1975]", "USD [1990]")

    @Test
    fun releasedFile_repairsPositionsOfRenamedCurrencies() {
        assertRepairedPosition("ANS", "NEO")
        assertRepairedPosition("MIOTA", "IOTA")
        assertRepairedPosition("GNT", "GLM")
        assertRepairedPosition("ANG", "XCG")
    }

    @Test
    fun saveAndLoad_keepsAllSections() {
        val calc = saveAndLoad(load(fixture))

        assertEquals("7*8", calc.toString())
        assertEquals("EE", calc.mPreferences.percentButMain)
        assertEquals(2, calc.resultList.size)
        assertEquals(12, calc.resultList[1].answerUnitPos)
        assertFixtureUnits(calc)
    }

    @Test
    fun damagedExpression_keepsTheOtherSections() {
        val calc = load { getJSONObject("expression").remove("expression") }

        assertEquals("", calc.toString())
        assertEquals(2, calc.resultList.size)
        assertFixtureUnits(calc)
        assertEquals("Some saved data could not be read", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun damagedHistoryEntry_keepsTheOtherEntries() {
        val calc = load { getJSONArray("result_list").getJSONObject(0).remove("answer") }

        assertEquals(1, calc.resultList.size)
        assertEquals("7*8", calc.toString())
        assertFixtureUnits(calc)
    }

    @Test
    fun damagedUnits_keepTheHistory() {
        val calc = load { put("unit_type_array", "damaged") }

        assertEquals(2, calc.resultList.size)
        assertEquals("in", calc.length().getUnit(0).toString())
    }

    @Test
    fun damagedUnitType_keepsTheOtherUnitTypes() {
        val calc = load { unitType("Currency").remove("unit_array") }

        assertEquals("mil", calc.length().getUnit(0).toString())
        assertEquals(2, calc.resultList.size)
    }

    @Test
    fun missingPercentLabel_usesTheDefault() {
        val calc = load { getJSONObject("hints").remove("percent_main") }

        assertEquals("%", calc.mPreferences.percentButMain)
        assertEquals("EE", calc.mPreferences.percentButSec)
        assertEquals(2, calc.resultList.size)
    }

    @Test
    fun fileThatIsNotJson_startsWithDefaults() {
        val calc = load(fixture.take(1000))

        assertEquals("", calc.toString())
        assertEquals(0, calc.resultList.size)
        assertEquals("Some saved data could not be read", ShadowToast.getTextOfLatestToast())
        // the calculator can save again
        calc.parseKeyPressed("3")
        assertEquals("3", saveAndLoad(calc).toString())
    }

    @Test
    fun moreSavedUnitsThanInTheApp_keepsUnitsAndOrder() {
        val calc = load {
            unitType("Currency").apply {
                val units = getJSONArray("unit_array")
                units.put(JSONObject("""{"name":"XYZ","value":2,"updated":0}"""))
                put("unit_disp_order", JSONArray(listOf(units.length() - 1, 1, 0, 1)))
                put("pos", units.length() - 1)
                put("selected", true)
            }
        }

        assertFixtureUnits(calc)
        assertEquals("EUR", calc.currency().getUnit(0).toString())
        assertEquals("USD", calc.currency().getUnit(1).toString())
        assertEquals("CAD", calc.currency().getUnit(2).toString())
        assertFalse(calc.currency().isUnitSelected)
    }

    @Test
    fun differentNumberOfUnitTypes_keepsTheKnownOnes() {
        val calc = load {
            val types = getJSONObject("unit_type_array").getJSONArray("unit_type_map")
            types.put(JSONObject("""{"name":"Unknown"}"""))
        }

        assertFixtureUnits(calc)
        assertEquals(15, calc.unitTypeSize)
    }

    @Test
    fun historicalDollar_ignoresYearOutsideTheTable() {
        val calc = load {
            unitType("Currency").getJSONArray("unit_array").getJSONObject(5).put("name", "USD [1800]")
        }

        assertEquals("USD [1975]", calc.histUnit().toString())
        assertEquals(2, calc.resultList.size)
    }

    @Test
    fun historicalDollar_takesTheValueFromTheTable() {
        val expected = load(fixture).histUnit().value
        val calc = load {
            unitType("Currency").getJSONArray("unit_array").getJSONObject(5).put("value", 99.0)
        }

        assertEquals("USD [1990]", calc.histUnit().toString())
        assertEquals(expected, calc.histUnit().value, 0.0)
    }

    private companion object {
        const val FILE = "saved_data.json"
    }
}
