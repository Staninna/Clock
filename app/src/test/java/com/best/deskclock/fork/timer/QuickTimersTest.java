// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.timer;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class QuickTimersTest {

    private SharedPreferences mPrefs;

    @Before
    public void setUp() {
        mPrefs = RuntimeEnvironment.getApplication().getSharedPreferences("test", 0);
    }

    @Test
    public void startsWithTheCommonLengths() {
        assertEquals(List.of(300L, 600L, 900L, 1800L), QuickTimers.lengths(mPrefs));
    }

    @Test
    public void theLengthsUsedLastComeFirstAndOnlyOnce() {
        for (long seconds : new long[]{60, 90, 600, 240, 90}) {
            QuickTimers.record(mPrefs, seconds * 1000);
        }
        assertEquals(List.of(90L, 240L, 600L, 300L, 900L, 1800L), QuickTimers.lengths(mPrefs));
    }

    @Test
    public void aLengthTheKeypadCannotShowIsNotKept() {
        QuickTimers.record(mPrefs, 0);
        QuickTimers.record(mPrefs, 100 * 3_600_000L);
        assertEquals(List.of(300L, 600L, 900L, 1800L), QuickTimers.lengths(mPrefs));
    }

    @Test
    public void theDigitsReadBackAsTheLength() {
        assertArrayEquals(new int[]{0, 0, 5, 0, 0, 0}, QuickTimers.digits(300));
        assertArrayEquals(new int[]{5, 4, 3, 2, 1, 0}, QuickTimers.digits(3600 + 23 * 60 + 45));
        assertArrayEquals(new int[]{9, 5, 9, 5, 9, 9}, QuickTimers.digits(100 * 3600 - 1));
    }
}
