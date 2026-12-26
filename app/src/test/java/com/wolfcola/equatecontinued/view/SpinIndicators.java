package com.wolfcola.equatecontinued.view;

import android.view.View;

/** Gives tests in other packages access to the state of the update indicator. */
public final class SpinIndicators {
    private SpinIndicators() {
    }

    public static boolean isSpinning(View view) {
        return view instanceof SecondaryTextButton button && button.isSpinning();
    }
}
