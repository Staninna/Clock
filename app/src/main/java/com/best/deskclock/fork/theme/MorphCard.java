// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.theme;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;

import java.util.Arrays;

/**
 * The card background of upstream, with corners that spring to one round size while the card is
 * pressed. Upstream builds all its cards in {@code ThemeUtils}, so replacing the drawable there
 * gives every row in the app the same press.
 */
public final class MorphCard extends GradientDrawable {

    private float[] mCorners = new float[8];
    private int mColor;
    private int mStrokeWidth;
    private int mStrokeColor;

    private boolean mIsPressed;
    /** 0 at rest, 1 while pressed. */
    private float mProgress;
    private SpringAnimation mSpring;

    @Override
    public void setCornerRadius(float radius) {
        final float[] corners = new float[8];
        Arrays.fill(corners, radius);
        setCornerRadii(corners);
    }

    @Override
    public void setCornerRadii(@Nullable float[] radii) {
        mCorners = radii == null ? new float[8] : radii.clone();
        applyCorners();
    }

    @Override
    public void setColor(@ColorInt int argb) {
        mColor = argb;
        super.setColor(argb);
    }

    @Override
    public void setStroke(int width, @ColorInt int color) {
        mStrokeWidth = width;
        mStrokeColor = color;
        super.setStroke(width, color);
    }

    private void applyCorners() {
        final float pressed = ForkExpressive.PRESSED_RADIUS_DP * Resources.getSystem().getDisplayMetrics().density;
        final float[] corners = new float[8];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = Math.max(0f, mCorners[i] + (pressed - mCorners[i]) * mProgress);
        }
        super.setCornerRadii(corners);
    }

    private void setProgress(float progress) {
        mProgress = progress;
        applyCorners();
        invalidateSelf();
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(@NonNull int[] stateSet) {
        final boolean isPressed = Arrays.stream(stateSet).anyMatch(state -> state == android.R.attr.state_pressed);
        if (isPressed == mIsPressed) {
            return super.onStateChange(stateSet);
        }

        mIsPressed = isPressed;
        super.onStateChange(stateSet);
        if (ForkExpressive.areAnimationsEnabled()) {
            if (mSpring == null) {
                mSpring = new SpringAnimation(new FloatValueHolder()).setSpring(ForkExpressive.spring());
                mSpring.setMinimumVisibleChange(0.005f);
                mSpring.addUpdateListener((animation, value, velocity) -> setProgress(value));
            }
            mSpring.setStartValue(mProgress);
            mSpring.animateToFinalPosition(isPressed ? 1f : 0f);
        } else {
            setProgress(isPressed ? 1f : 0f);
        }
        return true;
    }

    @Override
    public void jumpToCurrentState() {
        super.jumpToCurrentState();
        if (mSpring != null) {
            mSpring.cancel();
        }
        setProgress(mIsPressed ? 1f : 0f);
    }

    /**
     * Upstream keeps one card per position and copies it for every row through its constant state.
     * Every copy is a card of its own, so one row can round off or change color without the others.
     */
    @NonNull
    @Override
    public ConstantState getConstantState() {
        final float[] corners = mCorners.clone();
        final int color = mColor;
        final int strokeWidth = mStrokeWidth;
        final int strokeColor = mStrokeColor;

        return new ConstantState() {
            @NonNull
            @Override
            public Drawable newDrawable() {
                final MorphCard card = new MorphCard();
                card.setCornerRadii(corners);
                card.setColor(color);
                if (strokeWidth > 0) {
                    card.setStroke(strokeWidth, strokeColor);
                }
                return card;
            }

            @Override
            public int getChangingConfigurations() {
                return 0;
            }
        };
    }

    @Override
    public void setColor(@Nullable ColorStateList colorStateList) {
        setColor(colorStateList == null ? 0 : colorStateList.getDefaultColor());
    }
}
