// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

/**
 * Upgrades the alarms database from every version a fork release may have left behind.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class MathDatabaseTest {

    private static final int FORK_VERSION = 34;

    private static final String PROBLEM_COUNT = "mathProblemCount INTEGER NOT NULL 0";
    private static final String CHALLENGE_ENABLED = "mathChallengeEnabled INTEGER NOT NULL 1";
    private static final String TASK_NAME = "taskName TEXT ''";
    private static final String TASK_URL = "taskURL TEXT ''";
    private static final String DISABLE_DND = "disableDND INTEGER NOT NULL 0";

    private final Context mContext = RuntimeEnvironment.getApplication();

    @Test
    public void aNewInstallHasTheForksVersionAndColumns() throws Exception {
        try (SQLiteOpenHelper helper = createHelper()) {
            SQLiteDatabase db = helper.getWritableDatabase();
            assertEquals(FORK_VERSION, db.getVersion());
            List<String> columns = columns(db);
            assertEquals(List.of(PROBLEM_COUNT, CHALLENGE_ENABLED, "taskName TEXT NOT NULL ''", "taskURL TEXT NOT NULL ''", DISABLE_DND),
                columns.subList(columns.size() - 5, columns.size()));
        }
    }

    @Test
    public void upgradesFromVersion30() throws Exception {
        assertUpgrades(30);
    }

    @Test
    public void upgradesFromVersion31() throws Exception {
        assertUpgrades(31, "mathProblemCount INTEGER NOT NULL DEFAULT 0");
    }

    @Test
    public void upgradesFromVersion32() throws Exception {
        assertUpgrades(32, "mathProblemCount INTEGER NOT NULL DEFAULT 0", "mathChallengeEnabled INTEGER NOT NULL DEFAULT 1");
    }

    @Test
    public void upgradesFromVersion33() throws Exception {
        assertUpgrades(33, "mathProblemCount INTEGER NOT NULL DEFAULT 0", "mathChallengeEnabled INTEGER NOT NULL DEFAULT 1",
            "taskName TEXT DEFAULT ''", "taskURL TEXT DEFAULT ''");
    }

    /**
     * @param addedColumns the columns that fork releases up to {@code version} added after version 30
     */
    private void assertUpgrades(int version, String... addedColumns) throws Exception {
        try (SQLiteOpenHelper helper = createHelper()) {
            SQLiteDatabase db = helper.getWritableDatabase();
            createAlarmsTableOfVersion30(db);
            for (String column : addedColumns) {
                db.execSQL("ALTER TABLE alarm_templates ADD COLUMN " + column);
            }
            db.execSQL("INSERT INTO alarm_templates (_id, year, month, day, hour, minutes, daysofweek, enabled, vibrate, flash, label,"
                + " syncByLabel, backgroundImage) VALUES (1, 2026, 1, 2, 6, 30, 0, 1, 1, 0, 'Wake up', 0, '')");
            if (addedColumns.length > 1) {
                db.execSQL("UPDATE alarm_templates SET mathProblemCount = 5, mathChallengeEnabled = 0");
            }
            db.setVersion(version);
        }

        try (SQLiteOpenHelper helper = createHelper()) {
            SQLiteDatabase db = helper.getWritableDatabase();
            assertEquals(FORK_VERSION, db.getVersion());

            List<String> columns = columns(db);
            assertEquals(List.of(PROBLEM_COUNT, CHALLENGE_ENABLED, TASK_NAME, TASK_URL, DISABLE_DND),
                columns.subList(columns.size() - 5, columns.size()));

            try (Cursor cursor = db.rawQuery("SELECT label, mathProblemCount, mathChallengeEnabled, disableDND FROM alarm_templates", null)) {
                assertEquals(1, cursor.getCount());
                cursor.moveToFirst();
                assertEquals("Wake up", cursor.getString(0));
                assertEquals(addedColumns.length > 1 ? 5 : 0, cursor.getInt(1));
                assertEquals(addedColumns.length > 1 ? 0 : 1, cursor.getInt(2));
                assertEquals(0, cursor.getInt(3));
            }
        }
    }

    /** The current table without the columns added after version 30. */
    private static void createAlarmsTableOfVersion30(SQLiteDatabase db) {
        final String sql;
        try (Cursor cursor = db.rawQuery("SELECT sql FROM sqlite_master WHERE name = 'alarm_templates'", null)) {
            cursor.moveToFirst();
            sql = cursor.getString(0);
        }
        db.execSQL("DROP TABLE alarm_templates");
        db.execSQL(sql.substring(0, sql.indexOf(", mathProblemCount")) + ")");
        assertFalse(String.join(",", columns(db)).contains("disableDND"));
    }

    /** The class is only visible in upstream's package. */
    private SQLiteOpenHelper createHelper() throws Exception {
        Constructor<?> constructor = Class.forName("com.best.deskclock.provider.ClockDatabaseHelper").getDeclaredConstructor(Context.class);
        constructor.setAccessible(true);
        return (SQLiteOpenHelper) constructor.newInstance(mContext);
    }

    private static List<String> columns(SQLiteDatabase db) {
        List<String> columns = new ArrayList<>();
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(alarm_templates)", null)) {
            while (cursor.moveToNext()) {
                columns.add(cursor.getString(1) + " " + cursor.getString(2) + (cursor.getInt(3) == 1 ? " NOT NULL " : " ") + cursor.getString(4));
            }
        }
        return columns;
    }
}
