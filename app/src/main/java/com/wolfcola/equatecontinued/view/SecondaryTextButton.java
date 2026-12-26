package com.wolfcola.equatecontinued.view;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;

import androidx.annotation.VisibleForTesting;
import androidx.core.content.ContextCompat;

import com.google.android.material.color.MaterialColors;
import com.wolfcola.equatecontinued.R;

class SecondaryTextButton extends androidx.appcompat.widget.AppCompatButton {
    protected static final int SECONDARY_FONT_PERCENTAGE = 70;
    //delay between spin indicator frames (~30 fps)
    private static final long SPIN_FRAME_DELAY_MS = 33L;
    //degrees added to the indicator angle at each frame
    private static final float SPIN_DEGREES_PER_FRAME = 12f;

    protected float mTextX;
    protected float mTextY;
    protected float mTextSize = 0f;

    protected Paint mSecondaryPaint;
    protected String mSecondaryText;
    protected int mSecondaryTextColor;
    protected float mSecondaryTextSize;

    //the following are used to determine where to place the secondary text
    protected float mButtonHeight;
    protected float mButtonWidth;
    protected float mSecTextWidth;
    protected float mSecAdditionalXOffset;
    protected float mSecTextHeight;
    protected float mSecAdditionalYOffset;

    //x and y coordinates for the secondary text
    protected float mSecXCord;
    protected float mSecYCord;

    //spin indicator, drawn in a corner while dynamic units are updating so the
    //unit name stays visible and the button remains usable with the old rates
    private boolean mSpinIndicatorEnabled = false;
    private boolean mSpinning = false;
    private float mSpinAngle = 0f;
    private Drawable mSpinDrawable;
    private final Runnable mSpinTick = new Runnable() {
        @Override
        public void run() {
            if (!mSpinning) return;
            mSpinAngle = (mSpinAngle + SPIN_DEGREES_PER_FRAME) % 360f;
            invalidate();
            postDelayed(this, SPIN_FRAME_DELAY_MS);
        }
    };


    public SecondaryTextButton(Context context, AttributeSet attrs) {
        super(context, attrs);

        int secTextPct = SECONDARY_FONT_PERCENTAGE;
        //grab custom resource variable
        TypedArray ta = context.obtainStyledAttributes(attrs, R.styleable.SecondaryTextButton, 0, 0);
        try {
            mSecondaryText = ta.getString(R.styleable.SecondaryTextButton_secondary_text);
            secTextPct = ta.getInteger(R.styleable.SecondaryTextButton_secondary_text_font_size_percentage,
                    SECONDARY_FONT_PERCENTAGE);
            mSecondaryTextColor = ta.getColor(R.styleable.SecondaryTextButton_secondary_text_color,
                    MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurfaceVariant, 0));
        } finally {
            ta.recycle();
        }

        mSecondaryTextSize = getPaint().getTextSize() * secTextPct / 100f;

        mSecondaryPaint = new Paint(getPaint());

        // Disable Material 3's automatic backgroundTint which overrides custom drawables
        setBackgroundTintList(null);
    }


    /**
     * Enable the spin indicator, which is drawn in a corner of the button while
     * dynamic units are updating
     */
    public void setSpinIndicatorEnabled(boolean enabled) {
        mSpinIndicatorEnabled = enabled;
        if (enabled && mSpinDrawable == null) {
            mSpinDrawable = ContextCompat.getDrawable(getContext(),
                    R.drawable.spin_indicator);
            if (mSpinDrawable != null) {
                mSpinDrawable.mutate();
                mSpinDrawable.setTint(mSecondaryTextColor);
            }
        }
        invalidate();
    }


    /**
     * Start/stop the spin indicator animation
     */
    public void setSpinning(boolean spinning) {
        if (mSpinning == spinning) return;
        mSpinning = spinning;
        removeCallbacks(mSpinTick);
        if (spinning)
            postDelayed(mSpinTick, SPIN_FRAME_DELAY_MS);
        invalidate();
    }


    @VisibleForTesting
    boolean isSpinning() {
        return mSpinning;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(mSpinTick);
    }


    /**
     * Set secondary text string
     */
    public void setSecondaryText(String text) {
        mSecondaryText = text;
    }


    @Override
    protected void onTextChanged(CharSequence text, int start, int before, int after) {
        super.onTextChanged(text, start, before, after);
        layoutText();
    }


    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed) layoutText();
    }


    /**
     * Helper method to size text
     */
    protected void layoutText() {
        Paint paint = getPaint();
        if (mTextSize != 0f) paint.setTextSize(mTextSize);
        float textWidth = paint.measureText(getText().toString());
        float boxWidth = getWidth() - getPaddingLeft() - getPaddingRight();
        float textSize = getTextSize();
        if (textWidth > boxWidth) {
            paint.setTextSize(textSize * boxWidth / textWidth);
            mTextX = getPaddingLeft();
            mTextSize = textSize;
        } else {
            mTextX = (getWidth() - textWidth) / 2;
        }
        mTextY = (getHeight() - paint.ascent() - paint.descent()) / 2;

        if (mSecondaryPaint != null)
            mSecondaryPaint.setTextSize(mSecondaryTextSize);
    }


    @Override
    protected void onDraw(Canvas canvas) {
        if (mSecondaryText != null) {
            //draw the text in the upper corner
            mSecondaryPaint.setColor(mSecondaryTextColor);

            mButtonHeight = getHeight(); // - getPaddingTop() - getPaddingBottom();
            mButtonWidth = getWidth(); // - getPaddingLeft() - getPaddingRight();

            mSecTextWidth = mSecondaryPaint.measureText(mSecondaryText);
            mSecAdditionalXOffset = getContext().getResources()
                    .getDimensionPixelSize(R.dimen.button_ellipses_additional_offset_x);

            mSecTextHeight = mSecondaryPaint.getTextSize();
            mSecAdditionalYOffset = getContext().getResources()
                    .getDimensionPixelSize(R.dimen.button_ellipses_additional_offset_y);

            findSecondaryTextCoordinates();

            canvas.drawText(mSecondaryText, 0, mSecondaryText.length(),
                    mSecXCord, mSecYCord, mSecondaryPaint);
        }

        drawSpinIndicator(canvas);

        drawMainText(canvas);
    }


    /**
     * Draw the rotating spin indicator in a corner when spinning is active
     */
    private void drawSpinIndicator(Canvas canvas) {
        if (!mSpinIndicatorEnabled || !mSpinning || mSpinDrawable == null) return;

        int margin = getContext().getResources()
                .getDimensionPixelSize(R.dimen.button_ellipses_additional_offset_x);
        int size = getContext().getResources()
                .getDimensionPixelSize(R.dimen.button_spin_indicator_size);

        //top-left corner, opposite the ellipses in the bottom-right
        int left = getPaddingLeft() + margin;
        int top = getPaddingTop() + margin;

        mSpinDrawable.setBounds(left, top, left + size, top + size);

        canvas.save();
        canvas.rotate(mSpinAngle, left + size / 2f, top + size / 2f);
        mSpinDrawable.draw(canvas);
        canvas.restore();
    }


    /**
     * Helper function to draw secondary text
     */
    protected void drawMainText(Canvas canvas) {
        getPaint().setColor(getCurrentTextColor());
        canvas.drawText(getPrimaryText(), 0, getPrimaryText().length(), mTextX, mTextY,
                getPaint());
    }


    protected String getPrimaryText() {
        return getText().toString();
    }


    /**
     * Calculate where to put secondary text
     * This method should get overridden to change text location
     */
    protected void findSecondaryTextCoordinates() {
        mSecXCord = mButtonWidth - mSecTextWidth - mSecAdditionalXOffset;
        mSecYCord = mButtonHeight - 0 - mSecAdditionalYOffset;
    }
}
