// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.best.deskclock.DeskClockApplication;
import com.best.deskclock.R;
import com.best.deskclock.alarms.AlarmActivity;
import com.best.deskclock.alarms.AlarmVisualCache;
import com.best.deskclock.controller.Controller;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.provider.AlarmInstance;
import com.best.deskclock.utils.LogUtils;

/**
 * Closes the way around the math challenge through the alarm list. A change to an alarm throws away
 * its ringing instance, so switching off, editing or deleting a ringing math alarm would stop it
 * without a single sum.
 */
public final class RingingMathGuard {

    private RingingMathGuard() {
    }

    /**
     * Call this before anything that would stop the given alarm.
     *
     * @return {@code true} if the alarm rings right now and needs its math challenge. The ringing
     * screen is open again, and the caller has to leave the alarm as it is. When that screen cannot
     * open, this returns {@code false}: an alarm that cannot be stopped is worse than one that is
     * stopped without sums.
     */
    public static boolean sendsBack(@NonNull Context context, @Nullable Alarm alarm) {
        final AlarmInstance ringing = findRinging(context, DeskClockApplication.getDefaultSharedPreferences(context), alarm);
        if (ringing == null) {
            return false;
        }

        try {
            context.startActivity(AlarmInstance.createIntent(context, AlarmActivity.class, ringing.mId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            LogUtils.e("The alarm screen does not open, so the math challenge cannot be asked", e);
            return false;
        }

        LogUtils.i("Math challenge required, back to the alarm screen for alarm: " + ringing);
        AlarmVisualCache.invalidate(ringing.mAlarmId);
        return true;
    }

    /**
     * The same for saving an edited alarm. A minor update leaves the ringing instance alone, so it
     * is only stopped when it would switch the math challenge off.
     */
    public static boolean sendsBackUpdate(@NonNull Context context, @NonNull Alarm edited, boolean minorUpdate) {
        final boolean keepsRinging = minorUpdate
            && MathSettings.isRequired(edited, DeskClockApplication.getDefaultSharedPreferences(context));
        return !keepsRinging && sendsBack(context, edited);
    }

    /**
     * The same for a voice assistant or another app, which is told why.
     */
    public static boolean sendsBackCaller(@NonNull Activity activity, @NonNull Alarm alarm) {
        if (!sendsBack(activity, alarm)) {
            return false;
        }
        Controller.getController().notifyVoiceFailure(activity, activity.getString(R.string.fork_math_challenge_required));
        return true;
    }

    /**
     * @return the instance of the alarm that rings and needs its math challenge, or {@code null}. A
     * snoozed alarm does not ring: it can be changed.
     */
    @Nullable
    static AlarmInstance findRinging(@NonNull Context context, @NonNull SharedPreferences prefs, @Nullable Alarm alarm) {
        if (alarm == null || alarm.id == Alarm.INVALID_ID) {
            return null;
        }

        for (AlarmInstance instance : AlarmInstance.getInstancesByAlarmId(context.getContentResolver(), alarm.id)) {
            if (instance.mAlarmState == AlarmInstance.FIRED_STATE) {
                // The stored alarm decides, not the caller's copy: an edit may just have switched the challenge off.
                return MathSettings.isRequired(Alarm.getAlarm(context.getContentResolver(), alarm.id), prefs) ? instance : null;
            }
        }
        return null;
    }
}
