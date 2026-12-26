package com.wolfcola.equatecontinued.view;

import android.content.Context;
import android.util.AttributeSet;

/**
 * Acts as a regular text view, but will dynamically scale the font size down to
 * a certain size before going to two lines.  Min size will be specified in the
 * XML.  Created by Evan on 12/10/2016.
 */
public class DynamicTextView extends androidx.appcompat.widget.AppCompatTextView {
    //null while the super constructor sets the text
    private final TextFitter mTextFitter;

    public DynamicTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mTextFitter = new TextFitter(this, attrs);
    }

    @Override
    protected void onTextChanged(CharSequence text, int start, int before, int after) {
        super.onTextChanged(text, start, before, after);
        if (mTextFitter != null) mTextFitter.fit();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed) mTextFitter.fit();
    }
}
