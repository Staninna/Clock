// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.settings;

import static com.best.deskclock.settings.PreferencesKeys.KEY_DISPLAY_TIME_REMAINING_UNTIL_NEXT_ALARM;

import android.content.SharedPreferences;

import androidx.annotation.NonNull;

/**
 * Defaults this fork changed after its first release. A settings screen stores the default of every
 * switch it shows, so on a phone that once opened it the old default looks like a choice. It is
 * dropped one time; switching it off again after that stays.
 */
public final class NewDefaults {

    private static final String KEY_NEXT_ALARM_CARD = "fork_default_next_alarm_card";

    private NewDefaults() {
    }

    public static void apply(@NonNull SharedPreferences prefs) {
        if (prefs.getBoolean(KEY_NEXT_ALARM_CARD, false)) {
            return;
        }
        prefs.edit()
            .remove(KEY_DISPLAY_TIME_REMAINING_UNTIL_NEXT_ALARM)
            .putBoolean(KEY_NEXT_ALARM_CARD, true)
            .apply();
    }
}
