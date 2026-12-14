// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.NonNull;

import com.best.deskclock.utils.LogUtils;

/**
 * The fork's columns in the alarms table, and how the fork's database versions relate to upstream's.
 *
 * <p>The fork added its two columns in versions 31 and 32, before upstream used those numbers for
 * columns of its own. So from version 33 on, the fork's version is upstream's plus 2:</p>
 * <pre>
 * fork 31  mathProblemCount
 * fork 32  mathChallengeEnabled
 * fork 33  taskName, taskUrl     = upstream 31
 * fork 34  disableDND            = upstream 32
 * </pre>
 */
public final class MathDatabase {

    static final String ALARMS_TABLE_NAME = "alarm_templates";

    /** How far the fork's database version is ahead of upstream's. */
    public static final int VERSION_OFFSET = 2;

    /** The last version that upstream and the fork share. */
    private static final int LAST_SHARED_VERSION = 30;

    private static final String PROBLEM_COUNT_COLUMN = AlarmMath.PROBLEM_COUNT + " INTEGER NOT NULL DEFAULT 0";
    private static final String CHALLENGE_ENABLED_COLUMN = AlarmMath.CHALLENGE_ENABLED + " INTEGER NOT NULL DEFAULT 1";

    /** The columns in the statement that creates the alarms table. */
    public static final String COLUMNS = PROBLEM_COUNT_COLUMN + ", " + CHALLENGE_ENABLED_COLUMN + ", ";

    private MathDatabase() {
    }

    /**
     * Adds the fork's columns if they are missing.
     *
     * @param oldVersion the version of the database being upgraded
     * @return the upstream version with the same upstream columns, so upstream's own steps can run next
     */
    public static int upgrade(@NonNull SQLiteDatabase db, int oldVersion) {
        // The columns may already exist if an earlier step recreated the table with the current schema.
        addColumnIfMissing(db, AlarmMath.PROBLEM_COUNT, PROBLEM_COUNT_COLUMN);
        addColumnIfMissing(db, AlarmMath.CHALLENGE_ENABLED, CHALLENGE_ENABLED_COLUMN);

        if (oldVersion <= LAST_SHARED_VERSION) {
            return oldVersion;
        }
        return Math.max(LAST_SHARED_VERSION, oldVersion - VERSION_OFFSET);
    }

    private static void addColumnIfMissing(@NonNull SQLiteDatabase db, @NonNull String name, @NonNull String definition) {
        if (hasColumn(db, name)) {
            return;
        }

        db.execSQL("ALTER TABLE " + ALARMS_TABLE_NAME + " ADD COLUMN " + definition + ";");
        LogUtils.i(name + " column added.");
    }

    private static boolean hasColumn(@NonNull SQLiteDatabase db, @NonNull String name) {
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + ALARMS_TABLE_NAME + ")", null)) {
            final int nameIndex = cursor.getColumnIndex("name");
            while (cursor.moveToNext()) {
                if (name.equals(cursor.getString(nameIndex))) {
                    return true;
                }
            }
        }
        return false;
    }
}
