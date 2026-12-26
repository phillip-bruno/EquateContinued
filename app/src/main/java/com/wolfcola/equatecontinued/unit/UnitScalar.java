package com.wolfcola.equatecontinued.unit;


public class UnitScalar extends Unit {
    //flag used to distinguish if the Unit needs to be inverted before converting
    //eg: min/miles should be inverted to miles/min before conversion to mph
    private boolean mInverted = false;

    public UnitScalar(String name, String longName, double value, boolean inverted) {
        super(name, longName, value);
        mInverted = inverted;
    }

    public UnitScalar(String name, String longName, double value) {
        super(name, longName, value);
    }

    public UnitScalar() {
        super();
    }

    public boolean isInverted() {
        return mInverted;
    }

    /**
     * Perform Unit conversion
     *
     * @param toUnit              is desired unit to convert into
     * @param expressionToConvert is the expression to convert
     * @return returns the expression string to be evaluated, will
     * contain something like 33*fromValue/toValue.  Will possibly
     * also include inversion for inverted units. For example, 33 min/mile
     * to mph would be 1/33*... Two inverted units cancel the inversion, so
     * 8 min/mile to min/km is 8*1/(toValue/fromValue).
     */
    public String convertTo(Unit toUnit, String expressionToConvert) {
        String invertFrom = "";
        String invertTo = "";

        boolean toInverted = ((UnitScalar) toUnit).isInverted();
        if (isInverted() != toInverted)
            invertFrom = "1/";
        if (toInverted)
            invertTo = "1/";
        return invertFrom + expressionToConvert + "*" + invertTo + "("
                + toUnit.getValue() + "/" + getValue() + ")";
    }
}
