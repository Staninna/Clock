// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.stopwatch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.graphics.shapes.Morph;
import androidx.graphics.shapes.Shapes_androidKt;

import com.best.deskclock.data.DataModel;
import com.best.deskclock.data.Lap;
import com.best.deskclock.data.Stopwatch;
import com.best.deskclock.utils.ThemeUtils;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.shape.MaterialShapes;

import java.util.List;

/**
 * The fork's stopwatch dial, in place of upstream's {@code StopwatchCircleView}: a tonal circle
 * at rest that turns into a scalloped "cookie" while the stopwatch runs and slowly turns, once a
 * minute. Once there is a reference lap, a progress ring around it shows how far the current lap
 * is compared to the first one, with a tick where the previous lap ended (same rules as upstream).
 */
public final class ExpressiveStopwatchView extends View {

    /** One full turn of the cookie per minute of stopwatch time. */
    private static final long TURN_MS = 60_000L;
    /** Time the shape takes to change between circle and cookie. */
    private static final float MORPH_MS = 350f;

    private static final float RING_STROKE_DP = 8f;
    private static final float RING_GAP_DP = 8f;
    private static final float MARKER_LENGTH_DP = 16f;

    private final DataModel mDataModel = DataModel.getDataModel();
    private final Morph mMorph = new Morph(
        MaterialShapes.normalize(MaterialShapes.CIRCLE, true),
        MaterialShapes.normalize(MaterialShapes.COOKIE_12, true));

    private final Paint mShapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mMarkerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path mShapePath = new Path();
    private final Matrix mShapeMatrix = new Matrix();
    private final RectF mRingRect = new RectF();

    private final float mRingStroke;
    private final float mRingGap;
    private final float mMarkerLength;
    private final boolean mAnimationsDisabled;

    /** 0 is the circle, 1 the cookie. */
    private float mMorphProgress;
    private long mLastFrameTime;

    public ExpressiveStopwatchView(@NonNull Context context) {
        this(context, null);
    }

    public ExpressiveStopwatchView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        final float density = getResources().getDisplayMetrics().density;
        mRingStroke = RING_STROKE_DP * density;
        mRingGap = RING_GAP_DP * density;
        mMarkerLength = MARKER_LENGTH_DP * density;
        mAnimationsDisabled = ThemeUtils.areSystemAnimationsDisabled(context);

        mShapePaint.setStyle(Paint.Style.FILL);
        mShapePaint.setColor(MaterialColors.getColor(context,
            com.google.android.material.R.attr.colorPrimaryContainer, Color.GRAY));

        mTrackPaint.setStyle(Paint.Style.STROKE);
        mTrackPaint.setStrokeCap(Paint.Cap.ROUND);
        mTrackPaint.setStrokeWidth(mRingStroke);
        mTrackPaint.setColor(MaterialColors.getColor(context,
            com.google.android.material.R.attr.colorSecondaryContainer, Color.LTGRAY));

        mActivePaint.set(mTrackPaint);
        mActivePaint.setColor(MaterialColors.getColor(context,
            androidx.appcompat.R.attr.colorPrimary, Color.BLACK));

        mMarkerPaint.set(mTrackPaint);
        mMarkerPaint.setStrokeWidth(mRingStroke / 2f);
        mMarkerPaint.setColor(MaterialColors.getColor(context,
            com.google.android.material.R.attr.colorTertiary, Color.BLACK));

        // Drawn below the time text, which comes before this view in upstream's layout.
        setTranslationZ(-1f);

        final Stopwatch stopwatch = mDataModel.getStopwatch();
        mMorphProgress = stopwatch.isReset() ? 0f : 1f;
    }

    /**
     * Same contract as upstream's {@code StopwatchCircleView.update()}: redraw, and keep redrawing
     * while the stopwatch runs.
     */
    public void update() {
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        final float cx = getWidth() / 2f;
        final float cy = getHeight() / 2f;
        final float ringRadius = Math.min(cx, cy) - mRingStroke;
        final float shapeRadius = ringRadius - mRingStroke / 2f - mRingGap;
        if (shapeRadius <= 0f) {
            return;
        }

        final Stopwatch stopwatch = mDataModel.getStopwatch();
        final boolean settled = stepMorph(stopwatch.isReset() ? 0f : 1f);

        drawShape(canvas, cx, cy, shapeRadius, stopwatch.getTotalTime());
        drawLapRing(canvas, cx, cy, ringRadius, stopwatch);

        if (stopwatch.isRunning() || !settled) {
            postInvalidateOnAnimation();
        }
    }

    /**
     * Moves the morph toward {@code target} by the time since the last frame.
     *
     * @return true when it has arrived
     */
    private boolean stepMorph(float target) {
        final long now = SystemClock.uptimeMillis();
        final long elapsed = mLastFrameTime == 0L ? 16L : now - mLastFrameTime;
        mLastFrameTime = now;

        if (mAnimationsDisabled) {
            mMorphProgress = target;
        } else {
            final float step = Math.min(1f, elapsed / MORPH_MS);
            mMorphProgress = target > mMorphProgress
                ? Math.min(target, mMorphProgress + step)
                : Math.max(target, mMorphProgress - step);
        }

        final boolean settled = mMorphProgress == target;
        if (settled) {
            mLastFrameTime = 0L;
        }
        return settled;
    }

    private void drawShape(@NonNull Canvas canvas, float cx, float cy, float radius, long totalTime) {
        // Ease in and out so the scallops grow in softly.
        final float t = mMorphProgress;
        final float eased = t * t * (3f - 2f * t);

        mShapePath.rewind();
        Shapes_androidKt.toPath(mMorph, eased, mShapePath);

        final float turn = mAnimationsDisabled ? 0f : (totalTime % TURN_MS) * 360f / TURN_MS;
        mShapeMatrix.reset();
        mShapeMatrix.postTranslate(-0.5f, -0.5f);
        mShapeMatrix.postScale(radius * 2f, radius * 2f);
        mShapeMatrix.postRotate(turn);
        mShapeMatrix.postTranslate(cx, cy);
        mShapePath.transform(mShapeMatrix);

        canvas.drawPath(mShapePath, mShapePaint);
    }

    private void drawLapRing(@NonNull Canvas canvas, float cx, float cy, float radius, @NonNull Stopwatch stopwatch) {
        final List<Lap> laps = mDataModel.getLaps();

        // Like upstream: no ring without a reference lap or once no more laps can be added.
        if (laps.isEmpty() || !mDataModel.canAddMoreLaps()) {
            return;
        }

        final Lap firstLap = laps.get(laps.size() - 1);
        final Lap priorLap = laps.get(0);
        final long firstLapTime = firstLap.getLapTime();
        if (firstLapTime <= 0L) {
            return;
        }

        final long currentLapTime = stopwatch.getTotalTime() - priorLap.getAccumulatedTime();
        final float completed = Math.max(0f, Math.min(1f, (float) currentLapTime / firstLapTime));

        mRingRect.set(cx - radius, cy - radius, cx + radius, cy + radius);

        // Round caps reach half a stroke past each end: leave that much room on both sides of
        // each gap between the active arc and the track.
        final float capDegrees = (float) Math.toDegrees((mRingStroke / 2f + mRingGap / 2f) / radius);
        final float activeSweep = completed * 360f;

        if (completed < 1f) {
            final float trackStart = 270f + activeSweep + capDegrees;
            final float trackSweep = 360f - activeSweep - 2f * capDegrees;
            if (trackSweep > 0f) {
                canvas.drawArc(mRingRect, trackStart, trackSweep, false, mTrackPaint);
            }
        }
        if (completed > 0f) {
            canvas.drawArc(mRingRect, 270f, activeSweep, false, mActivePaint);
        }

        // From the second lap on, a tick shows where the previous lap ended.
        if (laps.size() > 1) {
            final double angle = Math.toRadians(270f + priorLap.getLapTime() * 360f / firstLapTime);
            final float cos = (float) Math.cos(angle);
            final float sin = (float) Math.sin(angle);
            final float inner = radius - mMarkerLength / 2f;
            final float outer = radius + mMarkerLength / 2f;
            canvas.drawLine(cx + inner * cos, cy + inner * sin, cx + outer * cos, cy + outer * sin, mMarkerPaint);
        }
    }
}
