// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.snooze;

import static com.best.deskclock.settings.PreferencesDefaultValues.ALARM_SNOOZE_DURATION_DISABLED;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentResolver;
import android.content.SharedPreferences;

import com.best.deskclock.alarms.AlarmStateManager;
import com.best.deskclock.fork.TestApp;
import com.best.deskclock.fork.settings.DeviceOnlySettings;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.provider.AlarmInstance;
import com.best.deskclock.provider.ClockContract;
import com.best.deskclock.provider.ClockProvider;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * A limit on the snoozes the user asks for, never on the alarm ringing again by itself.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class SnoozeLimitTest {

    private final Application mContext = RuntimeEnvironment.getApplication();
    private SharedPreferences mPrefs;
    private AlarmInstance mInstance;

    @Before
    public void setUp() {
        mPrefs = mContext.getSharedPreferences("test", 0);
        TestApp.start();
        mInstance = new AlarmInstance(Calendar.getInstance(), 1L);
        mInstance.mId = 7;
        mInstance.mSnoozeDuration = 10;
    }

    @After
    public void tearDown() {
        TestApp.stop();
    }

    private void setLimit(String limit) {
        mPrefs.edit().putString(SnoozeLimit.KEY_LIMIT, limit).commit();
    }

    @Test
    public void withoutALimitNothingIsCounted() {
        for (int i = 0; i < 20; i++) {
            assertTrue(SnoozeLimit.take(mContext, mPrefs, mInstance));
        }
        assertEquals(SnoozeLimit.UNLIMITED, SnoozeLimit.left(mPrefs, mInstance));
        assertTrue(mPrefs.getAll().isEmpty());
    }

    @Test
    public void theLastSnoozeIsTheLast() {
        setLimit("2");
        assertEquals(2, SnoozeLimit.left(mPrefs, mInstance));
        assertTrue(SnoozeLimit.take(mContext, mPrefs, mInstance));
        assertEquals(1, SnoozeLimit.left(mPrefs, mInstance));
        assertTrue(SnoozeLimit.take(mContext, mPrefs, mInstance));
        assertTrue(SnoozeLimit.isUsedUp(mPrefs, mInstance));
        assertFalse(SnoozeLimit.take(mContext, mPrefs, mInstance));
        assertEquals("a refused snooze is not counted", 2, mPrefs.getInt(SnoozeLimit.KEY_USED_PREFIX + 7, 0));
    }

    @Test
    public void aLowerLimitNeverGoesBelowZero() {
        setLimit("5");
        for (int i = 0; i < 4; i++) {
            SnoozeLimit.count(mPrefs, mInstance);
        }
        setLimit("1");
        assertEquals(0, SnoozeLimit.left(mPrefs, mInstance));
    }

    @Test
    public void everyAlarmCountsForItself() {
        setLimit("1");
        SnoozeLimit.count(mPrefs, mInstance);
        final AlarmInstance other = new AlarmInstance(mInstance);
        other.mId = 8;
        assertTrue(SnoozeLimit.isUsedUp(mPrefs, mInstance));
        assertFalse(SnoozeLimit.isUsedUp(mPrefs, other));

        SnoozeLimit.forget(mPrefs, mInstance);
        assertFalse(SnoozeLimit.isUsedUp(mPrefs, mInstance));
    }

    @Test
    public void anAlarmWithoutSnoozeKeepsItsOwnBehavior() {
        setLimit("1");
        SnoozeLimit.count(mPrefs, mInstance);
        mInstance.mSnoozeDuration = ALARM_SNOOZE_DURATION_DISABLED;
        assertFalse(SnoozeLimit.isUsedUp(mPrefs, mInstance));
        assertEquals(SnoozeLimit.UNLIMITED, SnoozeLimit.left(mPrefs, mInstance));
    }

    @Test
    public void aBrokenSettingIsNoLimit() {
        setLimit("many");
        assertEquals(SnoozeLimit.UNLIMITED, SnoozeLimit.left(mPrefs, mInstance));
    }

    @Test
    public void aSleptThroughAlarmRingsAgainAndCountsNothing() {
        Robolectric.setupContentProvider(ClockProvider.class, ClockContract.AUTHORITY);
        final ContentResolver resolver = mContext.getContentResolver();
        final Alarm alarm = new Alarm(2030, 0, 2, 6, 30);
        alarm.enabled = true;
        alarm.addAlarm(resolver);
        final AlarmInstance instance = alarm.createInstanceAfter(Calendar.getInstance());
        instance.mSnoozeDuration = 10;
        instance.mAlarmState = AlarmInstance.FIRED_STATE;
        instance.addInstance(resolver);
        setLimit("1");
        SnoozeLimit.count(mPrefs, instance);

        for (int i = 0; i < 3; i++) {
            AlarmStateManager.setMissedState(mContext, mPrefs, instance);
            assertEquals(AlarmInstance.SNOOZE_STATE, AlarmInstance.getInstance(resolver, instance.mId).mAlarmState);
            assertEquals(1, mPrefs.getInt(SnoozeLimit.KEY_USED_PREFIX + instance.mId, 0));
        }
    }

    @Test
    public void countersStayOutOfASettingsBackup() throws Exception {
        assertTrue(DeviceOnlySettings.contains(SnoozeLimit.KEY_USED_PREFIX + 7));
        assertFalse(DeviceOnlySettings.contains(SnoozeLimit.KEY_LIMIT));

        final JSONObject section = new JSONObject().put(SnoozeLimit.KEY_USED_PREFIX + 7, 1).put(SnoozeLimit.KEY_LIMIT, "2");
        DeviceOnlySettings.removeFrom(new JSONObject().put("ints", section));
        assertFalse(section.has(SnoozeLimit.KEY_USED_PREFIX + 7));
        assertTrue(section.has(SnoozeLimit.KEY_LIMIT));
    }
}
