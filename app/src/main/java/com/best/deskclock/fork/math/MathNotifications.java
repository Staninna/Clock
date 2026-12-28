// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import static com.best.deskclock.DeskClockApplication.getDefaultSharedPreferences;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.best.deskclock.alarms.AlarmNotifications;
import com.best.deskclock.alarms.AlarmService;
import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.provider.AlarmInstance;

/**
 * The notification of a ringing alarm that requires a math challenge.
 */
public final class MathNotifications {

    /**
     * Action used to show the firing notification again when the user swipes it away while a
     * math challenge is required, so the alarm can't be dismissed by clearing the notification.
     */
    public static final String ACTION_REPOST = "com.best.deskclock.ALARM_REPOST_NOTIFICATION";

    /** Same request code as the other intents of the firing notification. */
    private static final int REPOST_REQUEST_CODE = Integer.MAX_VALUE - 7;

    private MathNotifications() {
    }

    /**
     * When a math challenge is required, the alarm can only be snoozed or dismissed from the alarm
     * screen: removes the snooze and dismiss actions from the notification, and shows it again when
     * it is swiped away (possible for ongoing notifications since Android 14).
     *
     * <p>Android shows the notification of a service without buttons ten seconds late, and the
     * alarm screen opens with it. Until then the alarm would sound with nothing to stop it.</p>
     */
    public static void requireMath(@NonNull Context context, @NonNull NotificationCompat.Builder notification,
                                   @NonNull Alarm alarm, @NonNull AlarmInstance instance) {

        if (!MathSettings.isRequired(alarm, getDefaultSharedPreferences(context))) {
            return;
        }

        final Intent repostIntent = AlarmInstance.createIntent(context, AlarmService.class, instance.mId)
            .setAction(ACTION_REPOST);

        notification
            .clearActions()
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setDeleteIntent(PendingIntent.getService(context, REPOST_REQUEST_CODE, repostIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }

    /**
     * Shows the notification again, if the alarm it belongs to still rings.
     */
    public static void repost(@NonNull AlarmService service, @Nullable AlarmInstance currentAlarm, long instanceId) {
        if (currentAlarm != null && currentAlarm.mId == instanceId && currentAlarm.mAlarmState == AlarmInstance.FIRED_STATE) {
            final SharedPreferences prefs = getDefaultSharedPreferences(service);
            AlarmNotifications.updateNotification(
                service, currentAlarm, SettingsDAO.getLanguageCode(prefs), SettingsDAO.getGlobalIntentId(prefs));
        }
    }
}
