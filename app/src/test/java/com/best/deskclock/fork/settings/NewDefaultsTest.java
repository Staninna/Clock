// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.settings;

import static com.best.deskclock.settings.PreferencesKeys.KEY_DISPLAY_TIME_REMAINING_UNTIL_NEXT_ALARM;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Upstream writes its defaults down when the settings open, so an old "off" may never have been a
 * choice. It goes once. An "off" the user picks after that stays.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class NewDefaultsTest {

    @Test
    public void storedDefaultGoesOnceAndALaterChoiceStays() {
        final SharedPreferences prefs = RuntimeEnvironment.getApplication().getSharedPreferences("test", 0);
        prefs.edit().putBoolean(KEY_DISPLAY_TIME_REMAINING_UNTIL_NEXT_ALARM, false).commit();

        NewDefaults.apply(prefs);
        assertFalse(prefs.contains(KEY_DISPLAY_TIME_REMAINING_UNTIL_NEXT_ALARM));

        prefs.edit().putBoolean(KEY_DISPLAY_TIME_REMAINING_UNTIL_NEXT_ALARM, false).commit();
        NewDefaults.apply(prefs);
        assertTrue(prefs.contains(KEY_DISPLAY_TIME_REMAINING_UNTIL_NEXT_ALARM));
    }
}
