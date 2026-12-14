// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import static com.best.deskclock.settings.PreferencesDefaultValues.VISIBLE_MATH_HARDNESS_LEVEL;

import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.utils.AlarmUtils;

/**
 * Which math challenge applies to an alarm.
 */
public final class MathSettings {

    /** Also in {@code settings_alarm.xml}. */
    private static final String KEY_ALARM_MATH_PROBLEM_COUNT = "key_alarm_math_problem_count";

    private static final String DEFAULT_PROBLEM_COUNT = "0";
    static final int MAX_PROBLEM_COUNT = 10;

    private MathSettings() {
    }

    /**
     * @return the number of math problems to solve in a row (1-10), or 0 for automatic (by hardness level).
     */
    static int getProblemCount(@NonNull SharedPreferences prefs) {
        try {
            final int count = Integer.parseInt(prefs.getString(KEY_ALARM_MATH_PROBLEM_COUNT, DEFAULT_PROBLEM_COUNT));
            return Math.max(0, Math.min(MAX_PROBLEM_COUNT, count));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * @return {@code true} if every alarm uses the global math settings. The settings of an alarm
     * apply only while they are shown in the alarm editing panel.
     */
    static boolean isPerAlarmDisabled(@NonNull SharedPreferences prefs) {
        return !SettingsDAO.getAlarmFeaturesToDisplay(prefs).contains(VISIBLE_MATH_HARDNESS_LEVEL);
    }

    /**
     * @return {@code true} if a math challenge must be solved to snooze or dismiss the given alarm.
     */
    public static boolean isRequired(@Nullable Alarm alarm, @NonNull SharedPreferences prefs) {
        return AlarmUtils.hasMathMission(alarm, SettingsDAO.getAlarmMathHardnessLevel(prefs), isPerAlarmDisabled(prefs));
    }

    /**
     * @return how many math problems must be solved in a row for the given alarm and hardness level:
     * the alarm's own count when per-alarm settings are enabled, otherwise the global count; when
     * that is "automatic" (0), the default of the hardness level.
     */
    static int getRequiredProblemCount(@Nullable AlarmMath alarmMath, int globalProblemCount,
                                       boolean isPerAlarmDisabled, @NonNull String hardnessLevel) {

        final int count = isPerAlarmDisabled || alarmMath == null ? globalProblemCount : alarmMath.problemCount;

        return count <= 0
            ? MathChallengeLevels.requiredProblemCount(hardnessLevel)
            : Math.min(count, MAX_PROBLEM_COUNT);
    }
}
