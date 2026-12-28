// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.theme;

import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Lets the icon and highlight of a tab bounce into place when the tab is chosen.
 */
public final class TabMotion {

    /** The size at which the bounce starts. */
    private static final float START_WIDTH = 0.6f;
    private static final float START_HEIGHT = 0.85f;

    private TabMotion() {
    }

    public static void bounce(@NonNull BottomNavigationView tabs, @IdRes int chosen) {
        if (chosen == tabs.getSelectedItemId() || !ForkExpressive.areAnimationsEnabled() || !tabs.isLaidOut()) {
            return;
        }

        final View tab = tabs.findViewById(chosen);
        final View icon = tab == null ? null
            : tab.findViewById(com.google.android.material.R.id.navigation_bar_item_icon_container);
        if (icon != null) {
            spring(icon, DynamicAnimation.SCALE_X, START_WIDTH);
            spring(icon, DynamicAnimation.SCALE_Y, START_HEIGHT);
        }
    }

    private static void spring(@NonNull View view, @NonNull DynamicAnimation.ViewProperty property, float start) {
        final SpringAnimation animation = new SpringAnimation(view, property).setSpring(ForkExpressive.spring());
        animation.getSpring().setFinalPosition(1f);
        animation.setStartValue(start).start();
    }
}
