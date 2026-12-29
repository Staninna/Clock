// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.widget;

import static com.best.deskclock.settings.PreferencesKeys.KEY_NEXT_ALARM_WIDGET_BACKGROUND_CORNER_RADIUS;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.content.SharedPreferences;
import android.content.res.Resources;

import com.best.deskclock.data.WidgetDAO;
import com.best.deskclock.widgets.DigitalAppWidgetProvider;
import com.best.deskclock.widgets.NextAlarmAppWidgetProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class WidgetLookTest {

    private static int phoneRadius() {
        final Resources system = Resources.getSystem();
        return Math.round(system.getDimension(android.R.dimen.system_app_widget_background_radius) / system.getDisplayMetrics().density);
    }

    @Test
    public void aWidgetWithoutARadiusTakesThePhonesAndAChosenOneStays() {
        final SharedPreferences prefs = RuntimeEnvironment.getApplication().getSharedPreferences("test", 0);
        assertEquals(phoneRadius(), WidgetDAO.getNextAlarmWidgetBackgroundCornerRadius(prefs));

        prefs.edit().putInt(KEY_NEXT_ALARM_WIDGET_BACKGROUND_CORNER_RADIUS, 24).commit();
        assertEquals(24, WidgetDAO.getNextAlarmWidgetBackgroundCornerRadius(prefs));
    }

    @Test
    @Config(sdk = 30)
    public void beforeAndroid12TheRadiusIsUpstreams() {
        assertEquals(24, WidgetLook.defaultCornerRadiusDp());
    }

    @Test
    public void everyWidgetEndsUpWithTheSamePadding() {
        // The next alarm has a margin of 10 dp in its layout.
        assertEquals(WidgetLook.horizontalPaddingDp(new DigitalAppWidgetProvider()),
            WidgetLook.horizontalPaddingDp(new NextAlarmAppWidgetProvider()) + 10);
    }
}
