// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.theme;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.best.deskclock.R;
import com.best.deskclock.data.Timer;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * The card of a timer: filled while the timer runs, calm while it is paused, with its buttons in
 * groups that stretch the pressed one.
 */
public final class TimerCardLook {

    private static final int SPACING_DP = 8;

    private TimerCardLook() {
    }

    /**
     * Fills the card of a running timer. Runs after upstream set the card's background.
     */
    public static void fill(@NonNull View card, @Nullable Timer timer) {
        ForkExpressive.fillCard(card, timer != null && timer.isRunning(), com.google.android.material.R.attr.colorPrimaryContainer);
    }

    /**
     * Puts buttons that upstream's layouts place side by side into a {@link MaterialButtonGroup},
     * in every layout of the card. The buttons keep their ids, so upstream still finds them.
     */
    public static void groupButtons(@NonNull View card) {
        group(card.findViewById(R.id.play_pause_button));
        group(card.findViewById(R.id.timer_add_time_button));
    }

    /**
     * Groups {@code last}, the button at the end of a row, with the buttons before it.
     */
    private static void group(@NonNull MaterialButton last) {
        if (!(last.getParent() instanceof ConstraintLayout parent)) {
            return;
        }

        final List<MaterialButton> row = new ArrayList<>();
        for (MaterialButton button = last; button != null; button = before(parent, button)) {
            row.add(0, button);
        }
        if (row.size() < 2) {
            return;
        }

        final float density = parent.getResources().getDisplayMetrics().density;
        final ConstraintLayout.LayoutParams first = params(row.get(0));
        final ConstraintLayout.LayoutParams place = new ConstraintLayout.LayoutParams(params(last));
        final boolean fillsRow = place.width == ConstraintLayout.LayoutParams.MATCH_CONSTRAINT;
        place.startToStart = first.startToStart;
        place.startToEnd = first.startToEnd;
        place.setMarginStart(first.getMarginStart());
        place.matchConstraintMaxWidth = 0;

        final MaterialButtonGroup group = new MaterialButtonGroup(parent.getContext());
        group.setId(View.generateViewId());
        group.setSpacing(Math.round(SPACING_DP * density));
        // A button with only an icon has no text line to align with its neighbor's.
        group.setBaselineAligned(false);
        group.setGravity(Gravity.CENTER_VERTICAL);

        final int index = parent.indexOfChild(last);
        for (MaterialButton button : row) {
            final ViewGroup.LayoutParams old = button.getLayoutParams();
            parent.removeView(button);
            group.addView(button, fillsRow
                ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                : new LinearLayout.LayoutParams(old.width, old.height));
        }
        for (int i = 0; i < parent.getChildCount(); i++) {
            pointTo(group.getId(), params(parent.getChildAt(i)), row);
        }
        parent.addView(group, Math.min(index, parent.getChildCount()), place);
    }

    @Nullable
    private static MaterialButton before(@NonNull ConstraintLayout parent, @NonNull View button) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            if (parent.getChildAt(i) instanceof MaterialButton other && params(other).endToStart == button.getId()) {
                return other;
            }
        }
        return null;
    }

    /** Whatever was attached to one of the buttons is now attached to the group. */
    private static void pointTo(int group, @NonNull ConstraintLayout.LayoutParams params, @NonNull List<MaterialButton> row) {
        for (MaterialButton button : row) {
            final int id = button.getId();
            if (params.endToStart == id) params.endToStart = group;
            if (params.startToEnd == id) params.startToEnd = group;
            if (params.topToTop == id) params.topToTop = group;
            if (params.topToBottom == id) params.topToBottom = group;
            if (params.bottomToTop == id) params.bottomToTop = group;
            if (params.bottomToBottom == id) params.bottomToBottom = group;
        }
    }

    @NonNull
    private static ConstraintLayout.LayoutParams params(@NonNull View view) {
        return (ConstraintLayout.LayoutParams) view.getLayoutParams();
    }
}
