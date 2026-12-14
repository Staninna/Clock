// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import android.view.LayoutInflater;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import androidx.annotation.NonNull;

import com.best.deskclock.R;

/**
 * The fork's extra levels in the dialog to choose a math hardness level.
 */
public final class MathLevelButtons {

    /** The buttons in the order of {@link MathChallengeLevels#getKeys()}. */
    private static final int[] BUTTON_IDS = {
        R.id.math_hardness_level_off,
        R.id.math_hardness_level_easy,
        R.id.fork_math_hardness_level_fair,
        R.id.fork_math_hardness_level_moderate,
        R.id.math_hardness_level_normal,
        R.id.fork_math_hardness_level_tricky,
        R.id.fork_math_hardness_level_tough,
        R.id.math_hardness_level_hard
    };

    private MathLevelButtons() {
    }

    /**
     * Adds the fork's levels to the dialog, easiest first.
     *
     * @return all buttons, in the order of {@link MathChallengeLevels#getKeys()}
     */
    @NonNull
    public static RadioButton[] addTo(@NonNull RadioGroup group) {
        LayoutInflater.from(group.getContext()).inflate(R.layout.fork_math_level_buttons, group);

        final RadioButton[] buttons = new RadioButton[BUTTON_IDS.length];
        for (int i = 0; i < buttons.length; i++) {
            buttons[i] = group.findViewById(BUTTON_IDS[i]);
        }

        group.removeAllViews();
        for (RadioButton button : buttons) {
            group.addView(button);
        }
        return buttons;
    }
}
