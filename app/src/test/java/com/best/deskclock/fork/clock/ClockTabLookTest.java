// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.clock;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.Instant;
import java.util.TimeZone;

public class ClockTabLookTest {

    private static final TimeZone TOKYO = TimeZone.getTimeZone("Asia/Tokyo");

    @Test
    public void cardIsLightFromSixToSix() {
        // Tokyo is nine hours ahead of UTC.
        assertDay(false, "2026-01-01T20:59:59Z");
        assertDay(true, "2026-01-01T21:00:00Z");
        assertDay(true, "2026-01-02T08:59:59Z");
        assertDay(false, "2026-01-02T09:00:00Z");
    }

    private static void assertDay(boolean isDay, String time) {
        assertEquals(time, isDay, ClockTabLook.isDay(TOKYO, Instant.parse(time).toEpochMilli()));
    }
}
