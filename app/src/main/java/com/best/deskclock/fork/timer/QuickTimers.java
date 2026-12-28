// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.timer;

import android.content.Context;
import android.content.SharedPreferences;
import android.icu.text.MeasureFormat;
import android.icu.util.Measure;
import android.icu.util.MeasureUnit;
import android.text.format.DateUtils;

import androidx.annotation.NonNull;

import com.best.deskclock.utils.Utils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The lengths on the buttons above the timer keypad: the ones used last, then a few common ones.
 */
public final class QuickTimers {

    static final String KEY_RECENT = "fork_recent_timer_lengths";

    static final int MAX_RECENT = 3;
    private static final int[] COMMON_MINUTES = {5, 10, 15, 30};

    /** The longest time that fits the six digits of the keypad. */
    private static final long MAX_SECONDS = 100 * 60 * 60 - 1;

    private QuickTimers() {
    }

    /**
     * Remembers the length of a timer the user just made.
     */
    public static void record(@NonNull SharedPreferences prefs, long lengthInMillis) {
        final long length = lengthInMillis / DateUtils.SECOND_IN_MILLIS;
        if (length <= 0 || length > MAX_SECONDS) {
            return;
        }

        final Set<Long> recent = new LinkedHashSet<>();
        recent.add(length);
        recent.addAll(recent(prefs));
        prefs.edit().putString(KEY_RECENT,
            recent.stream().limit(MAX_RECENT).map(String::valueOf).collect(Collectors.joining(","))).apply();
    }

    @NonNull
    private static List<Long> recent(@NonNull SharedPreferences prefs) {
        final List<Long> lengths = new ArrayList<>();
        for (String length : prefs.getString(KEY_RECENT, "").split(",")) {
            if (!length.isEmpty()) {
                lengths.add(Long.parseLong(length));
            }
        }
        return lengths;
    }

    /**
     * @return the lengths to offer, in seconds
     */
    @NonNull
    static List<Long> lengths(@NonNull SharedPreferences prefs) {
        final Set<Long> lengths = new LinkedHashSet<>(recent(prefs));
        for (int minutes : COMMON_MINUTES) {
            lengths.add(minutes * 60L);
        }
        return new ArrayList<>(lengths);
    }

    /**
     * @return the digits of the keypad for a length, the last one first
     */
    @NonNull
    static int[] digits(long lengthInSeconds) {
        final int hours = (int) (lengthInSeconds / 3600);
        final int minutes = (int) (lengthInSeconds / 60 % 60);
        final int seconds = (int) (lengthInSeconds % 60);
        return new int[]{seconds % 10, seconds / 10, minutes % 10, minutes / 10, hours % 10, hours / 10};
    }

    @NonNull
    static String format(@NonNull Context context, long lengthInSeconds, @NonNull MeasureFormat.FormatWidth width) {
        final List<Measure> parts = new ArrayList<>();
        addPart(parts, lengthInSeconds / 3600, MeasureUnit.HOUR);
        addPart(parts, lengthInSeconds / 60 % 60, MeasureUnit.MINUTE);
        addPart(parts, lengthInSeconds % 60, MeasureUnit.SECOND);
        return MeasureFormat.getInstance(Utils.getLocaleFromContext(context), width)
            .formatMeasures(parts.toArray(new Measure[0]));
    }

    private static void addPart(@NonNull List<Measure> parts, long amount, @NonNull MeasureUnit unit) {
        if (amount > 0) {
            parts.add(new Measure(amount, unit));
        }
    }
}
