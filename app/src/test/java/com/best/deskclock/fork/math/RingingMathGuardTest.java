// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentResolver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;

import com.best.deskclock.alarms.AlarmActivity;
import com.best.deskclock.fork.TestApp;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.provider.AlarmInstance;
import com.best.deskclock.provider.ClockContract;
import com.best.deskclock.provider.ClockProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowApplication;

import java.util.Calendar;

/**
 * Only an alarm that rings and needs its math challenge sends the user back to the ringing screen.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class RingingMathGuardTest {

    private final Application mContext = RuntimeEnvironment.getApplication();
    private ContentResolver mResolver;
    private SharedPreferences mPrefs;

    @Before
    public void setUp() {
        Robolectric.setupContentProvider(ClockProvider.class, ClockContract.AUTHORITY);
        mResolver = mContext.getContentResolver();
        mPrefs = TestApp.start();
    }

    @After
    public void tearDown() {
        TestApp.stop();
    }

    private Alarm alarm(String level, int state) {
        final Alarm alarm = new Alarm(2030, 0, 2, 6, 30);
        alarm.enabled = true;
        alarm.mathHardnessLevel = level;
        alarm.addAlarm(mResolver);
        final AlarmInstance instance = alarm.createInstanceAfter(Calendar.getInstance());
        instance.mAlarmState = state;
        instance.addInstance(mResolver);
        return alarm;
    }

    @Test
    public void aRingingMathAlarmIsFound() {
        final Alarm alarm = alarm("easy", AlarmInstance.FIRED_STATE);
        assertNotNull(RingingMathGuard.findRinging(mContext, mPrefs, alarm));
    }

    @Test
    public void switchingTheChallengeOffInTheEditorDoesNotHelp() {
        final Alarm alarm = alarm("easy", AlarmInstance.FIRED_STATE);
        final Alarm edited = new Alarm(alarm);
        edited.mathHardnessLevel = "off";
        assertNotNull(RingingMathGuard.findRinging(mContext, mPrefs, edited));
        assertTrue("a minor update may not switch it off", RingingMathGuard.sendsBackUpdate(mContext, edited, true));
        assertFalse("a new label may be saved", RingingMathGuard.sendsBackUpdate(mContext, alarm, true));
        assertTrue("a new time would stop it", RingingMathGuard.sendsBackUpdate(mContext, alarm, false));
    }

    @Test
    public void anythingElseCanBeChanged() {
        assertNull(RingingMathGuard.findRinging(mContext, mPrefs, null));
        assertNull(RingingMathGuard.findRinging(mContext, mPrefs, new Alarm()));
        assertNull(RingingMathGuard.findRinging(mContext, mPrefs, alarm("off", AlarmInstance.FIRED_STATE)));
        for (int state : new int[]{AlarmInstance.SILENT_STATE, AlarmInstance.NOTIFICATION_STATE, AlarmInstance.SNOOZE_STATE,
            AlarmInstance.MISSED_STATE, AlarmInstance.PREDISMISSED_STATE}) {
            assertNull("state " + state, RingingMathGuard.findRinging(mContext, mPrefs, alarm("easy", state)));
        }
    }

    @Test
    public void theAlarmScreenOpensForTheRingingInstance() {
        assertTrue(RingingMathGuard.sendsBack(mContext, alarm("easy", AlarmInstance.FIRED_STATE)));
        final ShadowApplication shadow = Shadow.extract(mContext);
        final Intent started = shadow.getNextStartedActivity();
        assertEquals(AlarmActivity.class.getName(), started.getComponent().getClassName());
        assertNotNull(AlarmInstance.getInstance(mResolver, AlarmInstance.getId(started.getData())));
    }

    @Test
    public void anAlarmScreenThatDoesNotOpenNeverLocksTheAlarm() {
        final Context broken = new ContextWrapper(mContext) {
            @Override
            public void startActivity(Intent intent) {
                throw new SecurityException("not now");
            }
        };
        assertFalse(RingingMathGuard.sendsBack(broken, alarm("easy", AlarmInstance.FIRED_STATE)));
    }
}
