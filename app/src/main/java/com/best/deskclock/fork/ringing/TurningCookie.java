// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.ringing;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.graphics.shapes.Shapes_androidKt;

import com.best.deskclock.fork.theme.ForkExpressive;
import com.google.android.material.shape.MaterialShapes;

/**
 * A round scalloped shape that turns once a minute. It stands still when animations are off.
 */
@SuppressLint("ViewConstructor")
final class TurningCookie extends View {

    private static final long TURN_MS = 60_000L;

    private final Path mUnitPath = new Path();
    private final Path mPath = new Path();
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ObjectAnimator mTurn;

    TurningCookie(@NonNull Context context, @ColorInt int color) {
        super(context);
        Shapes_androidKt.toPath(MaterialShapes.normalize(MaterialShapes.COOKIE_9, true), mUnitPath);
        mPaint.setColor(color);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        final float size = Math.min(width, height);
        final Matrix matrix = new Matrix();
        matrix.setScale(size, size);
        matrix.postTranslate((width - size) / 2f, (height - size) / 2f);
        mUnitPath.transform(matrix, mPath);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        canvas.drawPath(mPath, mPaint);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (ForkExpressive.areAnimationsEnabled()) {
            mTurn = ObjectAnimator.ofFloat(this, ROTATION, 0f, 360f).setDuration(TURN_MS);
            mTurn.setInterpolator(new LinearInterpolator());
            mTurn.setRepeatCount(ObjectAnimator.INFINITE);
            mTurn.start();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mTurn != null) {
            mTurn.cancel();
            mTurn = null;
        }
        super.onDetachedFromWindow();
    }
}
