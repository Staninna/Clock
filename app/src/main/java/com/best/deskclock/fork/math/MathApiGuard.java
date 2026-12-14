// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.best.deskclock.R;
import com.best.deskclock.controller.Controller;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.provider.AlarmInstance;
import com.best.deskclock.utils.LogUtils;

/**
 * Keeps voice assistants and other apps from stopping an alarm that requires a math challenge.
 */
public final class MathApiGuard {

    private MathApiGuard() {
    }

    /**
     * @return {@code true} if the given ringing alarm can only be snoozed or dismissed from the alarm
     * screen. The app that asked is told why.
     */
    public static boolean blocks(@NonNull Context context, @NonNull SharedPreferences prefs, @NonNull AlarmInstance instance) {
        final Alarm alarm = instance.mAlarmId == null
            ? null
            : Alarm.getAlarm(context.getContentResolver(), instance.mAlarmId);

        if (!MathSettings.isRequired(alarm, prefs)) {
            return false;
        }

        if (context instanceof Activity activity) {
            Controller.getController().notifyVoiceFailure(activity, context.getString(R.string.fork_math_challenge_required));
        }
        LogUtils.i("Math challenge required, ignoring API request for alarm: " + instance);
        return true;
    }
}
