package com.wolfcola.equatecontinued;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.wolfcola.equatecontinued.unit.UnitType;

import org.junit.Test;

import java.util.Random;

/**
 * Tests for engine bugs that froze the app, crashed it or gave a wrong result.
 * The preview solves the expression after each key, so a key press is
 * sufficient to cause most of them.
 */
public class CalculatorRegressionTest {
    private static final int TIMEOUT_MS = 20_000;
    private static final int WEIGHT_POS = 2;

    private static void press(Calculator calc, String keys) {
        for (char key : keys.toCharArray())
            calc.parseKeyPressed(String.valueOf(key));
    }

    private static String solve(String keys) {
        Calculator calc = CalculatorJUnitTest.getTestCalc();
        press(calc, keys + "=");
        return calc.toString();
    }

    private static String solveWithCursorAt(String keys, int cursor) {
        Calculator calc = CalculatorJUnitTest.getTestCalc();
        press(calc, keys);
        calc.setSelection(cursor, cursor);
        press(calc, "=");
        return calc.toString();
    }

    @Test(timeout = TIMEOUT_MS)
    public void powerWithUnmatchedParenthesisIsSyntaxError() {
        assertEquals(Solver.strSyntaxError, solve("3)^("));
        assertEquals(Solver.strSyntaxError, solve(")^("));
        assertEquals(Solver.strSyntaxError, solve("1)^(5"));
        assertEquals(Solver.strSyntaxError, solve("3)*2^("));
        assertEquals(Solver.strSyntaxError, solve("3)^2"));
    }

    @Test(timeout = TIMEOUT_MS)
    public void powerWithMatchedParenthesesStillSolves() {
        assertEquals("8", solve("2^(3"));
        assertEquals("25", solve("(2+3)^2"));
        assertEquals("125", solve("(2+3)^(1+2)"));
        assertEquals("81", solve("((1+2)^2)^(4/2)"));
        assertEquals("-4", solve("-(2)^(2)"));
    }

    @Test
    public void missingParenthesisIsAddedForAllCursorPositions() {
        for (int cursor = 0; cursor <= "(30+3%".length(); cursor++)
            assertEquals("cursor at " + cursor, "30.03", solveWithCursorAt("(30+3%", cursor));
    }

    @Test
    public void balancedParenthesesStayBalancedForAllCursorPositions() {
        for (int cursor = 0; cursor <= "(200)+5%".length(); cursor++)
            assertEquals("cursor at " + cursor, "210", solveWithCursorAt("(200)+5%", cursor));
    }

    @Test
    public void keyBeforeOpenPowerParenthesisDoesNotCrash() {
        Calculator calc = CalculatorJUnitTest.getTestCalc();
        press(calc, "2^(5%");
        calc.setSelection(0, 0);
        press(calc, "3");
        assertEquals("32^(5%", calc.toString());
    }

    @Test
    public void exponentOverflowIsNumberTooLarge() {
        assertEquals(Solver.strInfinityError, solve("1E2000000000*1E2000000000"));
        assertEquals(Solver.strInfinityError, solve("1E2000000000/1E-2000000000"));
    }

    @Test
    public void exponentUnderflowIsZero() {
        assertEquals("0", solve("1E-2000000000*1E-2000000000"));
        assertEquals("0", solve("1E-2000000000/1E2000000000"));
    }

    @Test
    public void exponentOverflowAfterRoundingIsNumberTooLarge() {
        assertEquals(Solver.strInfinityError, solve("1E2147483647*15"));
        assertEquals(Solver.strInfinityError, solve("9E2147483647/0.5"));
    }

    @Test
    public void addAndSubtractIgnoreTheExponentOfZero() {
        assertEquals("1000000000", solve("1E9+0E-2147483640"));
        assertEquals("-5000000000", solve("0E-2147483640-5E9"));
        assertEquals("1", solve("0E99999+1"));
    }

    @Test
    public void divideByZeroKeepsItsMessage() {
        assertEquals(Solver.strDivideZeroError, solve("1/0"));
        assertEquals(Solver.strDivideZeroError, solve("0/0"));
    }

    @Test
    public void solvedResultStoresUnitArrayPositionAfterSwap() {
        Calculator calc = CalculatorJUnitTest.getTestCalc();
        calc.setCurrentUnitTypePos(WEIGHT_POS);
        UnitType weight = calc.getCurrUnitType();
        weight.swapUnits(0, 12);
        weight.selectUnit(0);
        String unitName = weight.getCurrUnit().getAbbreviation();
        assertNotEquals(unitName, weight.getUnitPosInUnitArray(0).getAbbreviation());

        press(calc, "3+4=");

        Result result = calc.getResultList().get(0);
        assertEquals(unitName, weight.getUnitPosInUnitArray(result.getAnswerUnitPos()).getAbbreviation());
        assertEquals(unitName, weight.getUnitPosInUnitArray(result.getQueryUnitPos()).getAbbreviation());
    }

    /** Presses random keys at random cursor positions. No sequence must crash or hang. */
    @Test(timeout = 60_000)
    public void randomKeysDoNotCrash() {
        String keys = "0123456789.+-*/^%E()[]nibc=";
        Random random = new Random(42);
        for (int run = 0; run < 3000; run++) {
            Calculator calc = CalculatorJUnitTest.getTestCalc();
            StringBuilder log = new StringBuilder();
            for (int i = 0; i < 20; i++) {
                String key = String.valueOf(keys.charAt(random.nextInt(keys.length())));
                if (random.nextInt(5) == 0) {
                    int cursor = random.nextInt(calc.toString().length() + 1);
                    calc.setSelection(cursor, cursor);
                    log.append('{').append(cursor).append('}');
                }
                log.append(key);
                try {
                    calc.parseKeyPressed(key);
                } catch (RuntimeException e) {
                    throw new AssertionError("Keys: " + log, e);
                }
            }
        }
    }
}
