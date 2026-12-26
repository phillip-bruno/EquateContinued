package com.wolfcola.equatecontinued.unit;

import static org.junit.Assert.assertEquals;

import com.wolfcola.equatecontinued.Calculator;
import com.wolfcola.equatecontinued.CalculatorJUnitTest;

import org.junit.Test;

/** Converts known pairs of units through the calculator. */
public class UnitConversionTest {
    private static final double RELATIVE_ERROR = 1e-4;

    private static void assertConverts(String typeKey, double value, String from, String to, double expected) {
        Calculator calc = CalculatorJUnitTest.getTestCalc();
        calc.setCurrentUnitTypePos(calc.getUnitTypeIndex(typeKey));
        UnitType type = calc.getCurrUnitType();
        calc.pasteIntoExpression(String.valueOf(value));
        calc.convertFromTo(type.getUnit(from), type.getUnit(to));
        assertEquals(from + " to " + to, expected, Double.parseDouble(calc.toString()),
                Math.abs(expected) * RELATIVE_ERROR);
    }

    @Test
    public void energyInchPounds() {
        assertConverts("key_energy", 1, "ft-lb", "in-lb", 12);
        assertConverts("key_energy", 1, "J", "in-lb", 8.85075);
        assertConverts("key_energy", 24, "in-lb", "ft-lb", 2);
    }

    @Test
    public void torqueDyneCentimeters() {
        assertConverts("key_torque", 1, "Nm", "dyn cm", 1E7);
        assertConverts("key_torque", 1, "dyn m", "dyn cm", 100);
        assertConverts("key_torque", 1, "lbf ft", "lbf in", 12);
    }

    @Test
    public void speedBetweenTwoInvertedUnits() {
        assertConverts("key_speed", 8, "min/mi", "min/km", 4.97097);
        assertConverts("key_speed", 5, "min/km", "min/mi", 8.04672);
        assertConverts("key_speed", 8, "min/mi", "min/mi", 8);
    }

    @Test
    public void speedBetweenInvertedAndNormalUnits() {
        assertConverts("key_speed", 8, "min/mi", "mph", 7.5);
        assertConverts("key_speed", 7.5, "mph", "min/mi", 8);
        assertConverts("key_fuel", 5, "L/100km", "km/L", 20);
        assertConverts("key_fuel", 20, "km/L", "L/100km", 5);
    }
}
