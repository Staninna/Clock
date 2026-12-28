// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.holiday;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentResolver;
import android.content.SharedPreferences;

import com.best.deskclock.data.Weekdays;
import com.best.deskclock.fork.TestApp;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.provider.AlarmInstance;
import com.best.deskclock.provider.ClockContract;
import com.best.deskclock.provider.ClockProvider;
import com.best.deskclock.utils.AlarmUtils;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

/**
 * Repeating alarms are silent on every day of the holiday, ring on the first day after it, and are
 * back at once when it ends early.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class HolidayPauseTest {

    private static final int HOUR = 7;

    private final Application mContext = RuntimeEnvironment.getApplication();
    private SharedPreferences mPrefs;
    private ContentResolver mResolver;

    @Before
    public void setUp() {
        mPrefs = TestApp.start();
        Robolectric.setupContentProvider(ClockProvider.class, ClockContract.AUTHORITY);
        mResolver = mContext.getContentResolver();
    }

    @After
    public void tearDown() {
        TestApp.stop();
    }

    private static Calendar day(int daysFromToday) {
        final Calendar day = Calendar.getInstance();
        day.add(Calendar.DAY_OF_YEAR, daysFromToday);
        day.set(Calendar.HOUR_OF_DAY, HOUR);
        day.set(Calendar.MINUTE, 0);
        day.set(Calendar.SECOND, 0);
        day.set(Calendar.MILLISECOND, 0);
        return day;
    }

    private static HolidayPause.Dates holiday(int firstDay, int lastDay) {
        return new HolidayPause.Dates(AlarmUtils.toUtcMidnightMillis(day(firstDay)),
            AlarmUtils.toUtcMidnightMillis(day(lastDay)));
    }

    private void setHoliday(int firstDay, int lastDay) {
        final HolidayPause.Dates dates = holiday(firstDay, lastDay);
        mPrefs.edit().putLong(HolidayPause.KEY_START, dates.start())
            .putLong(HolidayPause.KEY_END, dates.end()).commit();
    }

    private static Alarm daily() {
        final Alarm alarm = new Alarm();
        alarm.enabled = true;
        alarm.hour = HOUR;
        alarm.minutes = 0;
        alarm.daysOfWeek = Weekdays.fromBits(0x7f);
        return alarm;
    }

    private Alarm storedDaily() {
        final Alarm alarm = daily();
        alarm.addAlarm(mResolver);
        return alarm;
    }

    private void addInstance(Alarm alarm, Calendar time, int state) {
        final AlarmInstance instance = new AlarmInstance(time, alarm.id);
        instance.mAlarmState = state;
        instance.addInstance(mResolver);
    }

    private List<AlarmInstance> instances(Alarm alarm) {
        return AlarmInstance.getInstancesByAlarmId(mResolver, alarm.id);
    }

    /** Tomorrow at the time of the alarm: a moment after which every next day is known. */
    private static Calendar afterTomorrowsAlarm() {
        final Calendar after = day(1);
        after.add(Calendar.MINUTE, 1);
        return after;
    }

    @Test
    public void ringsOnTheFirstDayAfterTheHoliday() {
        setHoliday(2, 9);
        assertEquals(day(10).getTime(), daily().getNextAlarmTime(afterTomorrowsAlarm()).getTime());
    }

    @Test
    public void ringsUntilTheDayBeforeTheHoliday() {
        setHoliday(3, 9);
        assertEquals(day(2).getTime(), daily().getNextAlarmTime(afterTomorrowsAlarm()).getTime());
    }

    @Test
    public void aHolidayOfOneDaySkipsOneDay() {
        setHoliday(2, 2);
        assertEquals(day(3).getTime(), daily().getNextAlarmTime(afterTomorrowsAlarm()).getTime());
    }

    @Test
    public void weekdaysStillCountAfterTheHoliday() {
        setHoliday(2, 9);
        final Alarm weekly = daily();
        weekly.daysOfWeek = Weekdays.fromCalendarDays(day(9).get(Calendar.DAY_OF_WEEK));
        assertEquals(day(16).getTime(), weekly.getNextAlarmTime(afterTomorrowsAlarm()).getTime());
    }

    @Test
    public void aPauseOfTheAlarmItselfAddsUp() {
        setHoliday(2, 5);
        final Alarm alarm = daily();
        alarm.pauseStartDate = holiday(6, 8).start();
        alarm.pauseEndDate = holiday(6, 8).end();
        assertEquals(day(9).getTime(), alarm.getNextAlarmTime(afterTomorrowsAlarm()).getTime());
    }

    @Test
    public void aOneTimeAlarmStillRings() {
        setHoliday(0, 9);
        final Alarm alarm = daily();
        alarm.daysOfWeek = Weekdays.NONE;
        final Calendar when = day(4);
        alarm.year = when.get(Calendar.YEAR);
        alarm.month = when.get(Calendar.MONTH);
        alarm.day = when.get(Calendar.DAY_OF_MONTH);
        assertEquals(when.getTime(), alarm.getNextAlarmTime(Calendar.getInstance()).getTime());
    }

    @Test
    public void aHolidayThatIsOverIsGone() {
        setHoliday(-9, -1);
        assertNull(HolidayPause.current(mPrefs));
        setHoliday(-9, 0);
        assertEquals(holiday(-9, 0), HolidayPause.current(mPrefs));
    }

    @Test
    public void onlyAnAlarmThatWouldRingInTheHolidayIsMarked() {
        final Calendar now = afterTomorrowsAlarm();
        final Alarm alarm = daily();
        assertTrue(HolidayPause.silences(holiday(2, 9), alarm, now));
        assertFalse("rings once more before it", HolidayPause.silences(holiday(3, 9), alarm, now));
        alarm.enabled = false;
        assertFalse(HolidayPause.silences(holiday(2, 9), alarm, now));
    }

    @Test
    public void startingAndEndingMovesThePlannedAlarm() {
        final Alarm alarm = storedDaily();
        addInstance(alarm, day(1), AlarmInstance.SILENT_STATE);

        setHoliday(0, 9);
        HolidayPause.reschedule(mContext, mPrefs);
        assertEquals(1, instances(alarm).size());
        assertEquals(day(10).getTime(), instances(alarm).get(0).getAlarmTime().getTime());

        mPrefs.edit().remove(HolidayPause.KEY_START).remove(HolidayPause.KEY_END).commit();
        HolidayPause.reschedule(mContext, mPrefs);
        assertEquals(1, instances(alarm).size());
        assertEquals(daily().getNextAlarmTime(Calendar.getInstance()).getTime(),
            instances(alarm).get(0).getAlarmTime().getTime());
    }

    @Test
    public void aRingingOrSnoozedAlarmIsLeftAlone() {
        for (int state : new int[]{AlarmInstance.FIRED_STATE, AlarmInstance.SNOOZE_STATE}) {
            final Alarm alarm = storedDaily();
            addInstance(alarm, day(1), state);

            setHoliday(0, 9);
            HolidayPause.reschedule(mContext, mPrefs);
            assertEquals(1, instances(alarm).size());
            assertEquals(state, instances(alarm).get(0).mAlarmState);
            assertEquals(day(1).getTime(), instances(alarm).get(0).getAlarmTime().getTime());
        }
    }

    @Test
    public void aDayDismissedAheadStaysDismissed() {
        final Alarm alarm = storedDaily();
        addInstance(alarm, day(1), AlarmInstance.PREDISMISSED_STATE);
        addInstance(alarm, day(10), AlarmInstance.SILENT_STATE);

        HolidayPause.reschedule(mContext, mPrefs);
        final List<AlarmInstance> instances = instances(alarm);
        assertEquals(2, instances.size());
        assertTrue(instances.stream().anyMatch(i -> i.getAlarmTime().getTime().equals(day(2).getTime())));
    }

    @Test
    public void anAlarmThatIsOffStaysOff() {
        final Alarm alarm = daily();
        alarm.enabled = false;
        alarm.addAlarm(mResolver);
        setHoliday(0, 9);
        HolidayPause.reschedule(mContext, mPrefs);
        assertTrue(instances(alarm).isEmpty());
    }
}
