// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.widget;

import android.content.Context;
import android.content.res.Resources;

import androidx.annotation.NonNull;

import com.best.deskclock.DeskClockApplication;
import com.best.deskclock.utils.SdkUtils;
import com.best.deskclock.widgets.BaseDigitalAppWidgetProvider;
import com.best.deskclock.widgets.NextAlarmAppWidgetProvider;

/**
 * What the next alarm, digital and vertical widgets share with the widgets of Stepsy and Trekk. The
 * shades are upstream's own, in values-v31/colors.xml. Every size a user picks in the settings wins.
 */
public final class WidgetLook {

    private static final int PADDING_DP = 16;

    /**
     * What the layouts already have: the padding of each text, and the margin around the lines of the next alarm.
     */
    private static final int TEXT_PADDING_DP = 3;
    private static final int NEXT_ALARM_MARGIN_DP = 10;

    /**
     * Upstream's radius, for phones without one of their own.
     */
    private static final int UPSTREAM_CORNER_RADIUS_DP = 24;

    private WidgetLook() {
    }

    /**
     * @return what is still missing in dp on each side of the text to make the shared padding
     */
    public static int horizontalPaddingDp(@NonNull BaseDigitalAppWidgetProvider provider) {
        final int margin = provider instanceof NextAlarmAppWidgetProvider ? NEXT_ALARM_MARGIN_DP : 0;
        return PADDING_DP - TEXT_PADDING_DP - margin;
    }

    /**
     * @return the radius in dp that the phone gives to widgets, for a widget without a radius of its own
     */
    public static int defaultCornerRadiusDp() {
        if (!SdkUtils.isAtLeastAndroid12()) {
            return UPSTREAM_CORNER_RADIUS_DP;
        }

        final Context context = DeskClockApplication.getAppContext();
        final Resources resources = context != null ? context.getResources() : Resources.getSystem();

        return Math.round(resources.getDimension(android.R.dimen.system_app_widget_background_radius)
            / resources.getDisplayMetrics().density);
    }
}
