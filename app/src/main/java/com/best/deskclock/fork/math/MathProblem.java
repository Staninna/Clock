// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * A problem that must be solved to snooze or dismiss an alarm; see {@link MathChallengeLevels}.
 *
 * @param expression the human readable expression, e.g. {@code "14 × 7 + 38"}
 * @param answer     the expected result of the expression
 */
public record MathProblem(@NonNull String expression, int answer) {

    public boolean matches(@Nullable String input) {
        final String normalizedInput = input == null ? "" : input.trim();

        try {
            return Integer.parseInt(normalizedInput) == answer;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }
}
