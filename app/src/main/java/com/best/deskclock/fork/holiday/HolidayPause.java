// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.holiday;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.best.deskclock.DeskClockApplication;
import com.best.deskclock.R;
import com.best.deskclock.alarms.AlarmStateManager;
import com.best.deskclock.alarms.AlarmVisualCache;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.provider.AlarmInstance;
import com.best.deskclock.provider.ClockContract;
import com.best.deskclock.utils.AlarmUtils;
import com.best.deskclock.utils.LogUtils;
import com.best.deskclock.utils.Utils;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * One pause for all repeating alarms: they skip the days of the holiday and ring again on the first
 * day after it. One-time alarms still ring.
 *
 * <p>The dates live in the settings, not in every alarm. An alarm made during the holiday is paused
 * too, and the pause an alarm has of its own stays as it was. Nothing has to run at the end of the
 * holiday: {@code Alarm.getNextAlarmTime} asks {@link #skip}, so each alarm is already scheduled for
 * its first day after it.</p>
 */
public final class HolidayPause {

    static final String KEY_START = "fork_holiday_start";
    static final String KEY_END = "fork_holiday_end";

    private HolidayPause() {
    }

    /**
     * The first and the last silent day, as midnight UTC: the format of the date picker and of the
     * pause upstream stores for a single alarm.
     */
    public record Dates(long start, long end) {

        boolean contains(@NonNull Calendar day) {
            final long date = AlarmUtils.toUtcMidnightMillis(day);
            return date >= start && date <= end;
        }

        boolean hasStarted() {
            return AlarmUtils.toUtcMidnightMillis(Calendar.getInstance()) >= start;
        }

        @NonNull
        String format(@NonNull Context context) {
            return AlarmUtils.formatPauseDateRange(context, start, end);
        }
    }

    /**
     * @return the holiday that is planned or going on, or {@code null}
     */
    @Nullable
    public static Dates current(@NonNull SharedPreferences prefs) {
        final Dates dates = stored(prefs);
        return dates == null || AlarmUtils.isPauseExpired(dates.end, TimeZone.getDefault()) ? null : dates;
    }

    @Nullable
    private static Dates stored(@NonNull SharedPreferences prefs) {
        final long start = prefs.getLong(KEY_START, 0);
        final long end = prefs.getLong(KEY_END, 0);
        return start > 0 && end >= start ? new Dates(start, end) : null;
    }

    /**
     * @param next when a repeating alarm would ring next
     * @return {@code null} if it does, or the time after which to look for the next day when the
     * holiday is in the way
     */
    @Nullable
    public static Calendar skip(@NonNull Calendar next) {
        final Context context = DeskClockApplication.getAppContext();
        return context == null ? null : skip(next, stored(DeskClockApplication.getDefaultSharedPreferences(context)));
    }

    @Nullable
    static Calendar skip(@NonNull Calendar next, @Nullable Dates holiday) {
        if (holiday == null || !holiday.contains(next)) {
            return null;
        }
        final Calendar lastDay = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        lastDay.setTimeInMillis(holiday.end);

        final Calendar ringOnLastDay = (Calendar) next.clone();
        ringOnLastDay.set(lastDay.get(Calendar.YEAR), lastDay.get(Calendar.MONTH), lastDay.get(Calendar.DAY_OF_MONTH));
        return ringOnLastDay;
    }

    /**
     * @return what the alarm list says instead of the days of a repeating alarm whose next day falls
     * in the holiday, or {@code null}
     */
    @Nullable
    public static String rowText(@NonNull Context context, @NonNull Alarm alarm) {
        final Dates holiday = current(DeskClockApplication.getDefaultSharedPreferences(context));
        return holiday != null && silences(holiday, alarm, Calendar.getInstance(alarm.getTimeZone()))
            ? context.getString(R.string.fork_holiday_row, holiday.format(context))
            : null;
    }

    static boolean silences(@NonNull Dates holiday, @NonNull Alarm alarm, @NonNull Calendar now) {
        if (!alarm.enabled || !alarm.daysOfWeek.isRepeating()) {
            return false;
        }
        final Calendar next = (Calendar) now.clone();
        if (alarm.isTimeBeforeOrEqual(now)) {
            next.add(Calendar.DAY_OF_YEAR, 1);
        }
        next.add(Calendar.DAY_OF_YEAR, Math.max(0, alarm.daysOfWeek.getDistanceToNextDay(next)));
        return holiday.contains(next);
    }

    /**
     * Starts, changes or ends ({@code null}) the holiday. Not on the main thread.
     */
    public static void set(@NonNull Context context, @Nullable Dates holiday) {
        Utils.enforceNotMainLooper();

        final SharedPreferences prefs = DeskClockApplication.getDefaultSharedPreferences(context);
        if (holiday == null) {
            prefs.edit().remove(KEY_START).remove(KEY_END).commit();
        } else {
            prefs.edit().putLong(KEY_START, holiday.start).putLong(KEY_END, holiday.end).commit();
        }
        LogUtils.i("Holiday pause: " + holiday);
        reschedule(context, prefs);

        // The alarm list also shows the dates of alarms that did not move.
        context.getContentResolver().notifyChange(ClockContract.AlarmsColumns.CONTENT_URI, null);
    }

    /**
     * Moves every repeating alarm to its next day. Only a planned instance moves. One that rings, is
     * snoozed, was missed or was dismissed ahead of time stays as it is.
     */
    static void reschedule(@NonNull Context context, @NonNull SharedPreferences prefs) {
        final ContentResolver resolver = context.getContentResolver();

        for (Alarm alarm : Alarm.getAlarms(resolver, null)) {
            if (!alarm.enabled || !alarm.daysOfWeek.isRepeating()) {
                continue;
            }

            AlarmInstance planned = null;
            Calendar after = Calendar.getInstance(alarm.getTimeZone());
            boolean isBusy = false;

            for (AlarmInstance instance : AlarmInstance.getInstancesByAlarmId(resolver, alarm.id)) {
                switch (instance.mAlarmState) {
                    case AlarmInstance.SILENT_STATE, AlarmInstance.NOTIFICATION_STATE -> planned = instance;
                    // Its next instance is made, for the right day, when it is dismissed.
                    case AlarmInstance.FIRED_STATE, AlarmInstance.SNOOZE_STATE -> isBusy = true;
                    // The user already dismissed this day.
                    case AlarmInstance.PREDISMISSED_STATE -> {
                        if (instance.getAlarmTime().after(after)) {
                            after = instance.getAlarmTime();
                        }
                    }
                }
            }

            if (isBusy || planned != null && !planned.getAlarmTime().after(Calendar.getInstance())) {
                continue;
            }

            final AlarmInstance next = alarm.createInstanceAfter(after);
            if (planned != null) {
                if (planned.getAlarmTime().getTimeInMillis() == next.getAlarmTime().getTimeInMillis()) {
                    continue;
                }
                AlarmStateManager.unregisterInstance(context, prefs, planned);
                AlarmInstance.deleteInstance(resolver, planned.mId);
            }

            next.addInstance(resolver);
            AlarmStateManager.registerInstance(context, prefs, next, true);
            AlarmVisualCache.invalidate(alarm.id);
        }
    }
}
