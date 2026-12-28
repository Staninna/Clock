// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.snooze;

import static com.best.deskclock.settings.PreferencesDefaultValues.ALARM_SNOOZE_DURATION_DISABLED;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.best.deskclock.R;
import com.best.deskclock.controller.Controller;
import com.best.deskclock.provider.AlarmInstance;
import com.best.deskclock.utils.LogUtils;

/**
 * One limit for all alarms on how often a ringing alarm may be snoozed. After the last snooze only
 * dismissing is left.
 *
 * <p>Only a snooze the user asks for counts. An alarm nobody reacts to snoozes itself through
 * {@code AlarmStateManager.setMissedState}, which never asks this class, so a slept-through alarm
 * always rings again. For the same reason the last ring leaves the snooze duration of the instance
 * alone: without one, {@code setMissedState} would give up.</p>
 */
public final class SnoozeLimit {

    /** Also in {@code settings_alarm.xml}. */
    static final String KEY_LIMIT = "fork_snooze_limit";
    /** Followed by the ID of the alarm instance. Belongs to this device, see {@code DeviceOnlySettings}. */
    public static final String KEY_USED_PREFIX = "fork_snoozes_used_";

    /** Returned by {@link #left} for an alarm that can be snoozed forever. */
    public static final int UNLIMITED = -1;

    private SnoozeLimit() {
    }

    /**
     * @return how many snoozes the given alarm still has, or {@link #UNLIMITED}
     */
    public static int left(@NonNull SharedPreferences prefs, @NonNull AlarmInstance instance) {
        final int limit = getLimit(prefs);
        return limit == 0 || instance.mSnoozeDuration == ALARM_SNOOZE_DURATION_DISABLED
            ? UNLIMITED
            : Math.max(0, limit - prefs.getInt(KEY_USED_PREFIX + instance.mId, 0));
    }

    /**
     * @return {@code true} if the given alarm can only be dismissed, because all snoozes are used
     */
    public static boolean isUsedUp(@NonNull SharedPreferences prefs, @NonNull AlarmInstance instance) {
        return left(prefs, instance) == 0;
    }

    /**
     * Counts a snooze the user asked for.
     */
    public static void count(@NonNull SharedPreferences prefs, @NonNull AlarmInstance instance) {
        if (left(prefs, instance) != UNLIMITED) {
            final String key = KEY_USED_PREFIX + instance.mId;
            prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply();
        }
    }

    /**
     * Counts a snooze that does not come from the alarm screen: a notification button, a shake, a
     * voice assistant.
     *
     * @return {@code false} if no snooze is left, and the alarm has to keep ringing
     */
    public static boolean take(@NonNull Context context, @NonNull SharedPreferences prefs, @NonNull AlarmInstance instance) {
        if (isUsedUp(prefs, instance)) {
            if (context instanceof Activity activity) {
                Controller.getController().notifyVoiceFailure(activity, context.getString(R.string.fork_snooze_none_left));
            }
            LogUtils.i("No snoozes left, ignoring snooze request for alarm: " + instance);
            return false;
        }
        count(prefs, instance);
        return true;
    }

    /**
     * Forgets the snoozes of an alarm instance that is over.
     */
    public static void forget(@NonNull SharedPreferences prefs, @NonNull AlarmInstance instance) {
        final String key = KEY_USED_PREFIX + instance.mId;
        if (prefs.contains(key)) {
            prefs.edit().remove(key).apply();
        }
    }

    private static int getLimit(@NonNull SharedPreferences prefs) {
        try {
            return Math.max(0, Integer.parseInt(prefs.getString(KEY_LIMIT, "0")));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
