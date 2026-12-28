// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Notification;

import androidx.core.app.NotificationCompat;

import com.best.deskclock.R;
import com.best.deskclock.fork.TestApp;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.provider.AlarmInstance;
import com.best.deskclock.settings.PreferencesDefaultValues;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.util.Calendar;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class MathNotificationsTest {

    private final Application mContext = RuntimeEnvironment.getApplication();

    @Before
    public void setUp() {
        TestApp.start();
    }

    @After
    public void tearDown() {
        TestApp.stop();
    }

    @Test
    public void ringingScreenOpensAtOnceWithoutButtons() {
        final Alarm alarm = new Alarm(2030, 0, 2, 6, 30);
        alarm.mathHardnessLevel = PreferencesDefaultValues.MATH_HARDNESS_LEVEL_EASY;
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(mContext, "firing")
            .setSmallIcon(R.drawable.ic_alarm_off)
            .addAction(R.drawable.ic_alarm_off, "Dismiss", null);

        MathNotifications.requireMath(mContext, builder, alarm, new AlarmInstance(Calendar.getInstance(), 1L));

        final Notification notification = builder.build();
        assertNull(notification.actions);
        // Android's own rule for the ten second delay.
        assertTrue(ReflectionHelpers.<Boolean>callInstanceMethod(notification, "shouldShowForegroundImmediately"));
    }
}
