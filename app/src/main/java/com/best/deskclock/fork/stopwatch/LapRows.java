// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.stopwatch;

import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.best.deskclock.R;
import com.best.deskclock.uidata.UiConfig;
import com.best.deskclock.utils.ThemeUtils;

/**
 * Draws every lap as a row of its own, in the card style of the settings, instead of one card
 * behind all laps.
 */
public final class LapRows extends RecyclerView.ItemDecoration {

    private static final int GAP_DP = 2;

    private final UiConfig.CardStyle mCardStyle;
    private final int mGap;

    private LapRows(@NonNull UiConfig.CardStyle cardStyle, int gap) {
        mCardStyle = cardStyle;
        mGap = gap;
    }

    /**
     * Runs after upstream set the card behind the laps.
     */
    public static void attach(@NonNull RecyclerView laps, @NonNull View card, @NonNull UiConfig.CardStyle cardStyle) {
        card.setBackground(null);
        if (laps.getTag(R.id.fork_lap_rows) instanceof LapRows old) {
            laps.removeItemDecoration(old);
        }
        final LapRows rows = new LapRows(cardStyle, Math.round(GAP_DP * laps.getResources().getDisplayMetrics().density));
        laps.setTag(R.id.fork_lap_rows, rows);
        laps.addItemDecoration(rows);
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        outRect.bottom = mGap;
    }

    @Override
    public void onDraw(@NonNull Canvas canvas, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            final View row = parent.getChildAt(i);
            final int position = parent.getChildAdapterPosition(row);
            if (position == RecyclerView.NO_POSITION) {
                continue;
            }
            final Drawable card = ThemeUtils.expressiveCardBackground(
                parent.getContext(), mCardStyle, position, state.getItemCount());
            card.setBounds(row.getLeft(), Math.round(row.getTop() + row.getTranslationY()),
                row.getRight(), Math.round(row.getBottom() + row.getTranslationY()));
            card.draw(canvas);
        }
    }
}
