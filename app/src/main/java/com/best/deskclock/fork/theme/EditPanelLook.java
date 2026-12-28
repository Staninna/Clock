// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.theme;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.AttrRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.best.deskclock.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.floatingtoolbar.FloatingToolbarLayout;

/**
 * The panels in which an alarm or a timer is edited: connected weekdays that turn from a circle
 * into a square when chosen, and the bottom buttons in a floating toolbar. The layouts hold the
 * toolbar and the switches, this class the shapes and colors.
 */
public final class EditPanelLook {

    private static final int DAY_HEIGHT_DP = 46;
    private static final int DAY_SPACING_DP = 2;

    private EditPanelLook() {
    }

    /**
     * Runs once after the panel is inflated, before upstream fills it.
     */
    public static void style(@NonNull View panel) {
        final MaterialButtonToggleGroup days = panel.findViewById(R.id.repeat_days_group);
        if (days != null) {
            styleDays(days);
        }

        color(panel, R.id.delete_button, com.google.android.material.R.attr.colorErrorContainer,
            com.google.android.material.R.attr.colorOnErrorContainer);
        color(panel, R.id.save_button, androidx.appcompat.R.attr.colorPrimary,
            com.google.android.material.R.attr.colorOnPrimary);
        flat(panel.findViewById(R.id.duplicate_button));
        flat(panel.findViewById(R.id.preview_button));

        final View delete = panel.findViewById(R.id.delete_button);
        if (delete != null && delete.getParent() instanceof ViewGroup buttons) {
            ForkExpressive.morphButtonsOnPress(buttons);
            if (buttons.getParent() instanceof FloatingToolbarLayout toolbar) {
                // The accent themes do not define the container color a toolbar has by default.
                toolbar.setBackgroundTintList(dayFill(toolbar.getContext()));
            }
        }
    }

    private static void styleDays(@NonNull MaterialButtonToggleGroup days) {
        final float density = days.getResources().getDisplayMetrics().density;
        // The group would round only its two ends. Here every day has its own shape.
        days.setInnerCornerSizeStateList(null);
        days.setStateListShapeAppearance(null);
        days.setSpacing(Math.round(DAY_SPACING_DP * density));

        for (int i = 0; i < days.getChildCount(); i++) {
            final View day = days.getChildAt(i);
            final ViewGroup.LayoutParams params = day.getLayoutParams();
            params.height = Math.round(DAY_HEIGHT_DP * density);
            day.setLayoutParams(params);
        }
        ForkExpressive.morphDaysOnCheck(days);
    }

    /** The background of a day that is not chosen, and of the toolbar. */
    @NonNull
    public static ColorStateList dayFill(@NonNull Context context) {
        return ColorStateList.valueOf(MaterialColors.getColor(context, com.google.android.material.R.attr.colorSecondaryContainer, Color.GRAY));
    }

    private static void color(@NonNull View panel, @IdRes int id, @AttrRes int container, @AttrRes int content) {
        final MaterialButton button = panel.findViewById(id);
        if (button != null) {
            final int background = MaterialColors.getColor(button, container);
            button.setBackgroundTintList(ColorStateList.valueOf(background));
            button.setIconTint(ColorStateList.valueOf(
                ForkExpressive.readable(MaterialColors.getColor(button, content), background)));
        }
    }

    private static void flat(@Nullable MaterialButton button) {
        if (button != null) {
            button.setStrokeColor(ColorStateList.valueOf(Color.TRANSPARENT));
            button.setIconTint(ColorStateList.valueOf(ForkExpressive.readable(
                MaterialColors.getColor(button, com.google.android.material.R.attr.colorOnSecondaryContainer),
                dayFill(button.getContext()).getDefaultColor())));
        }
    }
}
