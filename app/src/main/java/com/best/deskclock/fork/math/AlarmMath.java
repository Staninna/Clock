// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Parcel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.best.deskclock.provider.Alarm;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;

/**
 * The math settings the fork adds to each alarm. {@link Alarm} holds them in one field and calls
 * this class wherever it copies, stores or restores its own fields.
 */
public final class AlarmMath {

    // Columns of the alarms table. The same names are the keys in a settings backup.
    public static final String PROBLEM_COUNT = "mathProblemCount";
    public static final String CHALLENGE_ENABLED = "mathChallengeEnabled";

    // The same columns in a query that joins the alarms with their instances.
    public static final String JOINED_PROBLEM_COUNT = MathDatabase.ALARMS_TABLE_NAME + "." + PROBLEM_COUNT;
    public static final String JOINED_CHALLENGE_ENABLED = MathDatabase.ALARMS_TABLE_NAME + "." + CHALLENGE_ENABLED;

    /** Entries for the projection map of the joined query. */
    public static final Map<String, String> JOINED_PROJECTION = Map.of(
        JOINED_PROBLEM_COUNT, JOINED_PROBLEM_COUNT, JOINED_CHALLENGE_ENABLED, JOINED_CHALLENGE_ENABLED);

    public static final int COLUMN_COUNT = 2;

    // Keys to pass the settings being edited to the alarm preview screen.
    private static final String EXTRA_PREVIEW_PROBLEM_COUNT = "extra_preview_math_problem_count";
    private static final String EXTRA_PREVIEW_CHALLENGE_ENABLED = "extra_preview_math_challenge_enabled";

    /** Number of math problems to solve in a row (1-10); 0 means automatic (by hardness level). */
    public int problemCount;

    /**
     * Whether this alarm uses the math challenge (if one is configured). Off for alarms that are
     * not meant to wake the user up, e.g. kitchen timers or bedtime reminders.
     */
    public boolean challengeEnabled = true;

    /** @return the math settings of the given alarm, or {@code null} without an alarm. */
    @Nullable
    public static AlarmMath of(@Nullable Alarm alarm) {
        return alarm == null ? null : alarm.math;
    }

    /**
     * Uses the number of problems chosen in the settings, e.g. for a new alarm.
     *
     * @return {@code true} if this changed the alarm
     */
    public boolean resetToGlobal(@NonNull SharedPreferences prefs) {
        final int previous = problemCount;
        problemCount = MathSettings.getProblemCount(prefs);
        return problemCount != previous;
    }

    public void copyFrom(@NonNull AlarmMath original) {
        problemCount = original.problemCount;
        challengeEnabled = original.challengeEnabled;
    }

    public boolean differsFrom(@NonNull AlarmMath other) {
        return problemCount != other.problemCount || challengeEnabled != other.challengeEnabled;
    }

    /**
     * Reads the columns by name. Keeps the defaults if they are missing: the oldest database
     * migrations read alarms before the columns exist.
     */
    public void readFrom(@NonNull Cursor cursor) {
        final int problemCountIndex = cursor.getColumnIndex(PROBLEM_COUNT);
        if (problemCountIndex != -1) {
            problemCount = cursor.getInt(problemCountIndex);
        }

        final int challengeEnabledIndex = cursor.getColumnIndex(CHALLENGE_ENABLED);
        if (challengeEnabledIndex != -1) {
            challengeEnabled = cursor.getInt(challengeEnabledIndex) == 1;
        }
    }

    public void writeTo(@NonNull ContentValues values) {
        values.put(PROBLEM_COUNT, problemCount);
        values.put(CHALLENGE_ENABLED, challengeEnabled ? 1 : 0);
    }

    public void readFrom(@NonNull Parcel parcel) {
        problemCount = parcel.readInt();
        challengeEnabled = parcel.readInt() == 1;
    }

    public void writeTo(@NonNull Parcel parcel) {
        parcel.writeInt(problemCount);
        parcel.writeInt(challengeEnabled ? 1 : 0);
    }

    /**
     * Reads the settings from an alarm in a settings backup. Older backups don't have them.
     */
    public void readFrom(@NonNull JSONObject backup) {
        problemCount = Math.max(0, Math.min(MathSettings.MAX_PROBLEM_COUNT, backup.optInt(PROBLEM_COUNT, 0)));
        challengeEnabled = backup.optBoolean(CHALLENGE_ENABLED, true);
    }

    public void writeTo(@NonNull JSONObject backup) throws JSONException {
        backup.put(PROBLEM_COUNT, problemCount);
        backup.put(CHALLENGE_ENABLED, challengeEnabled);
    }

    /** Passes the settings to the alarm preview screen. */
    public void writeTo(@NonNull Intent previewIntent) {
        previewIntent.putExtra(EXTRA_PREVIEW_PROBLEM_COUNT, problemCount);
        previewIntent.putExtra(EXTRA_PREVIEW_CHALLENGE_ENABLED, challengeEnabled);
    }

    /** @return the settings of the previewed alarm, or {@code null} if the preview is not for an alarm. */
    @Nullable
    public static AlarmMath fromPreview(@NonNull Intent previewIntent) {
        if (!previewIntent.hasExtra(EXTRA_PREVIEW_PROBLEM_COUNT)) {
            return null;
        }

        final AlarmMath math = new AlarmMath();
        math.problemCount = previewIntent.getIntExtra(EXTRA_PREVIEW_PROBLEM_COUNT, 0);
        math.challengeEnabled = previewIntent.getBooleanExtra(EXTRA_PREVIEW_CHALLENGE_ENABLED, true);
        return math;
    }

    /** @return {@code true} if the math challenge is switched off for the previewed alarm. */
    public static boolean isOffInPreview(@NonNull Intent previewIntent) {
        final AlarmMath math = fromPreview(previewIntent);
        return math != null && !math.challengeEnabled;
    }

    /** Part of {@link Alarm#toString()}. */
    @NonNull
    @Override
    public String toString() {
        return ", mathProblemCount=" + problemCount + ", mathChallengeEnabled=" + challengeEnabled;
    }
}
