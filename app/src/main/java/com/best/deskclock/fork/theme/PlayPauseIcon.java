// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.theme;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;

/**
 * Play that turns into pause in one movement, and back. The two halves of the triangle are the two
 * bars, and a spring moves the corners between them.
 */
public final class PlayPauseIcon extends Drawable {

    private static final int SIZE_DP = 24;
    /** Rounds the corners: every shape is drawn this much smaller, with a stroke this wide. */
    private static final float ROUNDING = 2f;

    /** Corners of the two halves on a 24 by 24 grid, inside the stroke: x and y, clockwise. */
    private static final float[] PLAY = {
        9f, 6.8f, 13f, 9.4f, 13f, 14.6f, 9f, 17.2f,
        12.5f, 9.05f, 17f, 12f, 17f, 12f, 12.5f, 14.95f};
    private static final float[] PAUSE = {
        7f, 6f, 9f, 6f, 9f, 18f, 7f, 18f,
        15f, 6f, 17f, 6f, 17f, 18f, 15f, 18f};

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPath = new Path();
    private final int mSize = Math.round(SIZE_DP * Resources.getSystem().getDisplayMetrics().density);
    private final SpringAnimation mSpring = new SpringAnimation(new FloatValueHolder()).setSpring(ForkExpressive.spring());
    private ColorStateList mTint;
    private int mColor = Color.WHITE;
    /** 0 is play, 1 is pause. */
    private float mProgress;

    private PlayPauseIcon(boolean isPause) {
        mProgress = isPause ? 1f : 0f;
        mPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        mPaint.setStrokeJoin(Paint.Join.ROUND);
        mPaint.setColor(mColor);
        mSpring.setMinimumVisibleChange(0.005f);
        mSpring.addUpdateListener((animation, value, velocity) -> {
            mProgress = value;
            invalidateSelf();
        });
    }

    /**
     * Shows play or pause in {@code view}. It moves there when the view already shows the other
     * one, and is there at once when the view showed something else.
     */
    public static void show(@NonNull ImageView view, boolean isPause) {
        if (view.getDrawable() instanceof PlayPauseIcon icon) {
            icon.moveTo(isPause);
        } else {
            view.setImageDrawable(new PlayPauseIcon(isPause));
        }
    }

    private void moveTo(boolean isPause) {
        final float target = isPause ? 1f : 0f;
        if (ForkExpressive.areAnimationsEnabled()) {
            mSpring.setStartValue(mProgress);
            mSpring.animateToFinalPosition(target);
        } else {
            mSpring.cancel();
            mProgress = target;
            invalidateSelf();
        }
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final float scale = Math.min(getBounds().width(), getBounds().height()) / (float) SIZE_DP;
        final int save = canvas.save();
        canvas.translate(getBounds().left, getBounds().top);
        canvas.scale(scale, scale);
        mPaint.setStrokeWidth(ROUNDING);
        addHalf(0);
        canvas.drawPath(mPath, mPaint);
        addHalf(8);
        canvas.drawPath(mPath, mPaint);
        canvas.restoreToCount(save);
    }

    private void addHalf(int start) {
        mPath.rewind();
        for (int i = start; i < start + 8; i += 2) {
            final float x = PLAY[i] + (PAUSE[i] - PLAY[i]) * mProgress;
            final float y = PLAY[i + 1] + (PAUSE[i + 1] - PLAY[i + 1]) * mProgress;
            if (i == start) {
                mPath.moveTo(x, y);
            } else {
                mPath.lineTo(x, y);
            }
        }
        mPath.close();
    }

    @Override
    public void setTintList(@Nullable ColorStateList tint) {
        mTint = tint;
        onStateChange(getState());
    }

    @Override
    protected boolean onStateChange(@NonNull int[] state) {
        final int color = mTint == null ? Color.WHITE : mTint.getColorForState(state, mTint.getDefaultColor());
        if (color == mColor) {
            return false;
        }
        mColor = color;
        mPaint.setColor(color);
        invalidateSelf();
        return true;
    }

    @Override
    public boolean isStateful() {
        return mTint != null && mTint.isStateful();
    }

    @Override
    public int getIntrinsicWidth() {
        return mSize;
    }

    @Override
    public int getIntrinsicHeight() {
        return mSize;
    }

    @Override
    public void setAlpha(int alpha) {
        mPaint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        mPaint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
