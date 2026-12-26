package com.wolfcola.equatecontinued.view;

import android.content.res.TypedArray;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.widget.TextView;

import com.wolfcola.equatecontinued.R;

/**
 * Scales the text of a view down to the width of the view, but not below the
 * minimumTextSize attribute of the view.
 */
class TextFitter {
    private final TextView mView;
    private final float mOriginalTextSize;
    private final float mMinTextSize;

    TextFitter(TextView view, AttributeSet attrs) {
        mView = view;
        // Remember the size the view started with (from XML) so repeated
        // calls always scale down from the same baseline instead of
        // compounding a previous shrink.
        mOriginalTextSize = view.getTextSize();
        TypedArray ta = view.getContext().obtainStyledAttributes(attrs, R.styleable.DynamicText, 0, 0);
        try {
            mMinTextSize = ta.getDimension(R.styleable.DynamicText_minimumTextSize,
                    mOriginalTextSize);
        } finally {
            ta.recycle();
        }
    }

    void fit() {
        //if min text size is the same as normal size, just leave
        if (mMinTextSize == mOriginalTextSize) return;

        float boxWidth = mView.getWidth() - mView.getPaddingLeft() - mView.getPaddingRight();
        // if the view doesn't exist, the box width will be 0 or negative
        if (boxWidth <= 0f) return;

        // Measure with a throwaway copy of the paint at the original size so
        // we don't disturb the view's own paint/layout while probing.
        Paint measurePaint = new Paint(mView.getPaint());
        measurePaint.setTextSize(mOriginalTextSize);
        float textWidth = measurePaint.measureText(mView.getText().toString());

        float targetSize = mOriginalTextSize;
        if (textWidth > boxWidth)
            targetSize = Math.max(mMinTextSize, mOriginalTextSize * boxWidth / textWidth);

        if (mView.getTextSize() != targetSize) {
            // Use the real setTextSize() API (not paint.setTextSize()) so the
            // view rebuilds its internal layout/line-height for the new size
            // instead of drawing smaller glyphs inside line spacing that was
            // measured for the original (larger) size.
            mView.setTextSize(TypedValue.COMPLEX_UNIT_PX, targetSize);
        }
    }
}
