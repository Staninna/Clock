// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Parcel;

import androidx.loader.content.CursorLoader;

import com.best.deskclock.data.Weekdays;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.provider.AlarmInstance;
import com.best.deskclock.provider.ClockContract;
import com.best.deskclock.provider.ClockProvider;
import com.best.deskclock.utils.CategoryUtils;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * The math settings of an alarm survive every way the app stores and passes on an alarm.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class AlarmMathStorageTest {

    @Before
    public void setUp() {
        Robolectric.setupContentProvider(ClockProvider.class, ClockContract.AUTHORITY);
    }

    private static Alarm createAlarm() {
        Alarm alarm = new Alarm(Alarm.INVALID_ID, true, 2030, 0, 2, 6, 30, true, "default", false, Weekdays.NONE, "Test", false,
            "content://settings/system/alarm_alert", false, 600, 10, -1, 0, 5, 0, 0, 0, "", 0, "tricky", false, "",
            new long[]{CategoryUtils.DEFAULT_CATEGORY_ID}, "", "", true);
        alarm.math.problemCount = 4;
        alarm.math.challengeEnabled = false;
        return alarm;
    }

    private static void assertMath(Alarm alarm) {
        assertEquals("tricky", alarm.mathHardnessLevel);
        assertTrue(alarm.disableDND);
        assertEquals(4, alarm.math.problemCount);
        assertFalse(alarm.math.challengeEnabled);
    }

    @Test
    public void survivesTheDatabase() {
        ContentResolver resolver = RuntimeEnvironment.getApplication().getContentResolver();
        Alarm alarm = createAlarm();
        alarm.addAlarm(resolver);

        assertMath(Alarm.getAlarm(resolver, alarm.id));
    }

    @Test
    public void survivesTheQueryWithInstances() {
        Context context = RuntimeEnvironment.getApplication();
        ContentResolver resolver = context.getContentResolver();
        Alarm alarm = createAlarm();
        alarm.addAlarm(resolver);
        AlarmInstance instance = alarm.createInstanceAfter(Calendar.getInstance());
        instance.mAlarmState = AlarmInstance.SNOOZE_STATE;
        instance.addInstance(resolver);

        CursorLoader loader = Alarm.getAlarmsCursorLoader(context, "0", false, false, false, 0);
        try (Cursor cursor = resolver.query(loader.getUri(), loader.getProjection(), loader.getSelection(),
            loader.getSelectionArgs(), loader.getSortOrder())) {

            assertTrue(cursor.moveToFirst());
            Alarm loaded = null;
            do {
                Alarm candidate = new Alarm(cursor);
                if (candidate.id == alarm.id) {
                    loaded = candidate;
                }
            } while (cursor.moveToNext());

            assertMath(loaded);
            // Only read from the instance columns, when the number of columns is right.
            assertEquals(AlarmInstance.SNOOZE_STATE, loaded.instanceState);
        }
    }

    @Test
    public void survivesCopiesAndParcels() {
        Alarm alarm = createAlarm();
        assertMath(new Alarm(alarm));

        Parcel parcel = Parcel.obtain();
        alarm.writeToParcel(parcel, 0);
        parcel.setDataPosition(0);
        Alarm read = Alarm.CREATOR.createFromParcel(parcel);
        assertMath(read);
        assertEquals("every field is read", parcel.dataSize(), parcel.dataPosition());
        parcel.recycle();
    }

    @Test
    public void survivesABackupWithTheSameKeysAsEarlierReleases() throws Exception {
        JSONObject backup = new JSONObject();
        createAlarm().math.writeTo(backup);
        assertEquals(4, backup.getInt("mathProblemCount"));
        assertFalse(backup.getBoolean("mathChallengeEnabled"));

        AlarmMath restored = new AlarmMath();
        restored.readFrom(backup);
        assertEquals(4, restored.problemCount);
        assertFalse(restored.challengeEnabled);
    }

    @Test
    public void aBackupWithoutMathSettingsGetsTheDefaults() throws Exception {
        AlarmMath math = createAlarm().math;
        math.readFrom(new JSONObject());
        assertEquals(0, math.problemCount);
        assertTrue(math.challengeEnabled);

        math.readFrom(new JSONObject("{\"mathProblemCount\": 99}"));
        assertEquals(10, math.problemCount);
    }

    @Test
    public void thePreviewKnowsTheSettings() {
        Intent preview = new Intent();
        assertEquals(null, AlarmMath.fromPreview(preview));
        assertFalse(AlarmMath.isOffInPreview(preview));

        createAlarm().math.writeTo(preview);
        assertEquals(4, AlarmMath.fromPreview(preview).problemCount);
        assertTrue(AlarmMath.isOffInPreview(preview));
    }

    @Test
    public void aChangeIsNoticed() {
        Alarm alarm = createAlarm();
        Alarm changed = new Alarm(alarm);
        assertFalse(alarm.math.differsFrom(changed.math));
        changed.math.problemCount = 5;
        assertTrue(alarm.math.differsFrom(changed.math));
    }
}
