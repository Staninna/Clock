// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.theme;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.recyclerview.widget.RecyclerView;

import com.best.deskclock.R;
import com.best.deskclock.ringtone.RingtoneAdapter;
import com.google.android.material.color.ColorRoles;
import com.google.android.material.color.MaterialColors;

import java.util.List;

/**
 * Lists outside the main tabs: colored badges behind the icons of the settings, the sounds in
 * connected groups, and the search bar above the cities.
 */
public final class ListLook {

    private static final int BADGE_DP = 40;
    private static final int BADGE_PADDING_DP = 8;

    private static final int INNER_RADIUS_DP = 4;
    private static final int GAP_DP = 2;

    private static final int SEARCH_BAR_DP = 56;
    private static final int SEARCH_BAR_MARGIN_DP = 8;

    /** The colors of the theme that the badges take turns with. */
    private static final int[] BADGE_COLORS = {
        androidx.appcompat.R.attr.colorPrimary,
        com.google.android.material.R.attr.colorTertiary,
        com.google.android.material.R.attr.colorSecondary,
    };

    private ListLook() {
    }

    /**
     * Puts the icon of a settings row on a round badge.
     *
     * @param row the position of the row, neighbors get different colors
     */
    public static void badge(@NonNull View item, int row) {
        final View frame = item.findViewById(R.id.icon_frame);
        final ImageView icon = item.findViewById(android.R.id.icon);
        if (frame == null || icon == null || icon.getDrawable() == null || icon.getVisibility() != View.VISIBLE) {
            return;
        }

        final Context context = item.getContext();
        final ColorRoles roles = MaterialColors.getColorRoles(context,
            MaterialColors.getColor(item, BADGE_COLORS[row % BADGE_COLORS.length]));
        final GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(roles.getAccent());

        final int padding = dp(context, BADGE_PADDING_DP);
        icon.setBackground(circle);
        icon.setPadding(padding, padding, padding, padding);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImageTintList(ColorStateList.valueOf(roles.getOnAccent()));

        final ViewGroup.LayoutParams size = icon.getLayoutParams();
        if (size.width != dp(context, BADGE_DP)) {
            size.width = dp(context, BADGE_DP);
            size.height = size.width;
            icon.setLayoutParams(size);
        }
    }

    /**
     * Connects the sounds below a header to one group of rows. The chosen sound is round and
     * filled, and springs into that shape. Runs after upstream bound the row.
     */
    public static void connectSounds(@NonNull RecyclerView.ViewHolder holder, @NonNull List<RingtoneAdapter.RingtoneItem> items,
                                     int position) {

        final View row = holder.itemView;
        final TextView name = row.findViewById(R.id.ringtone_name);
        if (name == null || !isSound(items, position) || !ForkExpressive.hasCardBackgrounds(row.getContext())) {
            return;
        }

        final Context context = row.getContext();
        final boolean isChosen = row.findViewById(R.id.sound_image_selected).getVisibility() == View.VISIBLE;
        final float outer = dp(context, ForkExpressive.GROUP_RADIUS_DP);
        final float inner = dp(context, INNER_RADIUS_DP);
        final float top = isSound(items, position - 1) ? inner : outer;
        final float bottom = isSound(items, position + 1) ? inner : outer;

        final int color = MaterialColors.getColor(row, isChosen
            ? com.google.android.material.R.attr.colorSecondaryContainer
            : com.google.android.material.R.attr.colorSurface);
        final int content = ForkExpressive.readable(MaterialColors.getColor(row, isChosen
            ? com.google.android.material.R.attr.colorOnSecondaryContainer
            : com.google.android.material.R.attr.colorOnSurface), color);

        final MorphCard card = new MorphCard();
        card.setColor(color);
        row.setBackground(new RippleDrawable(
            ColorStateList.valueOf(ContextCompat.getColor(context, R.color.ripple_color_primary)), card, null));
        name.setTextColor(content);

        if (row.getLayoutParams() instanceof ViewGroup.MarginLayoutParams margins && margins.bottomMargin != dp(context, GAP_DP)) {
            margins.bottomMargin = dp(context, GAP_DP);
            row.setLayoutParams(margins);
        }

        // Only a sound that is chosen or let go right now moves, not one that scrolls into view.
        final RowShape last = row.getTag(R.id.fork_sound_shape) instanceof RowShape shape ? shape : null;
        final boolean moves = last != null && last.item == items.get(position) && last.isChosen != isChosen
            && ForkExpressive.areAnimationsEnabled();
        final RowShape now = new RowShape(items.get(position), isChosen, card, top, bottom, outer);
        if (last != null && last.spring != null) {
            last.spring.cancel();
        }
        row.setTag(R.id.fork_sound_shape, now);
        now.show(isChosen, moves);
    }

    /**
     * @return {@code true} for a row that belongs in a group: a sound, or an action beside sounds
     */
    @VisibleForTesting
    static boolean isSound(@NonNull List<RingtoneAdapter.RingtoneItem> items, int position) {
        if (position < 0 || position >= items.size()) {
            return false;
        }
        final int type = items.get(position).getViewType();
        return type != RingtoneAdapter.VIEW_TYPE_HEADER && type != RingtoneAdapter.VIEW_TYPE_BUTTON_TIP
            && type != RingtoneAdapter.VIEW_TYPE_AUTOPLAY_SWITCH;
    }

    /**
     * Gives the search field in a toolbar the height and margins of a Material search bar.
     */
    public static void searchBar(@NonNull Toolbar toolbar, @NonNull SearchView search) {
        final Context context = toolbar.getContext();
        final int margin = dp(context, SEARCH_BAR_MARGIN_DP);

        final Toolbar.LayoutParams place = (Toolbar.LayoutParams) search.getLayoutParams();
        place.height = dp(context, SEARCH_BAR_DP);
        place.topMargin = margin;
        place.bottomMargin = margin;
        place.setMarginEnd(margin);
        search.setLayoutParams(place);

        final ViewGroup.LayoutParams bar = toolbar.getLayoutParams();
        bar.height = place.height + 2 * margin;
        toolbar.setLayoutParams(bar);

        final TextView text = search.findViewById(androidx.appcompat.R.id.search_src_text);
        if (text != null) {
            text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        }
    }

    private static int dp(@NonNull Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    /** The corners of a sound's row, from its place in the group to round. */
    private static final class RowShape {

        final RingtoneAdapter.RingtoneItem item;
        final boolean isChosen;
        private final MorphCard mCard;
        private final float mTop;
        private final float mBottom;
        private final float mRound;
        @Nullable
        SpringAnimation spring;

        RowShape(@NonNull RingtoneAdapter.RingtoneItem item, boolean isChosen, @NonNull MorphCard card,
                 float top, float bottom, float round) {

            this.item = item;
            this.isChosen = isChosen;
            mCard = card;
            mTop = top;
            mBottom = bottom;
            mRound = round;
        }

        void show(boolean round, boolean moves) {
            final float end = round ? 1f : 0f;
            if (!moves) {
                setRoundness(end);
                return;
            }
            setRoundness(1f - end);
            spring = new SpringAnimation(new FloatValueHolder(1f - end)).setSpring(ForkExpressive.spring());
            spring.setMinimumVisibleChange(0.005f);
            spring.addUpdateListener((animation, value, velocity) -> setRoundness(value));
            spring.animateToFinalPosition(end);
        }

        private void setRoundness(float roundness) {
            final float top = Math.max(0f, mTop + (mRound - mTop) * roundness);
            final float bottom = Math.max(0f, mBottom + (mRound - mBottom) * roundness);
            mCard.setCornerRadii(new float[]{top, top, top, top, bottom, bottom, bottom, bottom});
        }
    }
}
