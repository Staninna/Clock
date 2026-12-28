// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.timer;

import android.content.Context;
import android.icu.text.MeasureFormat;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.best.deskclock.DeskClockApplication;
import com.best.deskclock.R;
import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.timer.TimerSetupView;
import com.best.deskclock.utils.ThemeUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonGroup;

/**
 * Buttons above the timer keypad that start a timer of a recent or common length with one tap.
 */
public final class QuickTimerRow extends HorizontalScrollView {

    private final MaterialButtonGroup mButtons;
    private TimerSetupView mKeypad;
    private Runnable mStartTimer;
    private boolean mIsStarting;

    public QuickTimerRow(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setFillViewport(true);
        setHorizontalScrollBarEnabled(false);
        mButtons = new MaterialButtonGroup(context);
        mButtons.setGravity(Gravity.CENTER);
        addView(mButtons, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
    }

    /**
     * @param startTimer starts a timer of the length the keypad shows
     */
    public static void attach(@NonNull TimerSetupView keypad, @NonNull Runnable startTimer) {
        final QuickTimerRow row = keypad.findViewById(R.id.fork_quick_timers);
        row.mKeypad = keypad;
        row.mStartTimer = startTimer;
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (isVisible) {
            mIsStarting = false;
            showLengths();
        }
    }

    private void showLengths() {
        final var prefs = DeskClockApplication.getDefaultSharedPreferences(getContext());
        final var font = ThemeUtils.loadFont(SettingsDAO.getGeneralFont(prefs));

        mButtons.removeAllViews();
        for (long length : QuickTimers.lengths(prefs)) {
            final MaterialButton button = new MaterialButton(getContext(), null,
                com.google.android.material.R.attr.materialButtonTonalStyle);
            button.setText(QuickTimers.format(getContext(), length, MeasureFormat.FormatWidth.SHORT));
            button.setContentDescription(getContext().getString(R.string.fork_quick_timer_description,
                QuickTimers.format(getContext(), length, MeasureFormat.FormatWidth.WIDE)));
            button.setMaxLines(1);
            if (font != null) {
                button.setTypeface(font);
            }
            button.setOnClickListener(v -> start(length));
            mButtons.addView(button, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        scrollTo(0, 0);
    }

    private void start(long length) {
        // The keypad stays on the screen while it slides away: a second tap would make a second timer.
        if (mIsStarting || mKeypad == null) {
            return;
        }
        mIsStarting = true;
        mKeypad.reset();
        mKeypad.setState(QuickTimers.digits(length));
        mStartTimer.run();
    }
}
