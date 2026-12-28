// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.snooze;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import com.best.deskclock.R;
import com.best.deskclock.databinding.AlarmActivityBinding;
import com.best.deskclock.provider.AlarmInstance;

/**
 * Shows on the ringing screen how many snoozes are left.
 */
public final class SnoozeLimitViews {

    private static final int USED_UP_TEXT_ALPHA = 0x99;

    private SnoozeLimitViews() {
    }

    /**
     * Runs after the ringing screen has set up its slider or buttons and the snooze selector.
     */
    public static void bind(@NonNull AlarmActivityBinding binding, @NonNull SharedPreferences prefs,
                            @NonNull AlarmInstance instance) {

        final Context context = binding.getRoot().getContext();
        final int left = SnoozeLimit.left(prefs, instance);

        if (left == SnoozeLimit.UNLIMITED) {
            return;
        }

        if (left > 0) {
            final String text = context.getString(R.string.fork_snooze_left, left);
            binding.snoozeText.setText(text);
            binding.snoozeButton.setText(text);
            return;
        }

        // The last ring: the snooze side of the slider says why it does nothing.
        binding.snoozeText.setText(R.string.fork_snooze_none_left);
        binding.snoozeText.setTextColor(ColorUtils.setAlphaComponent(binding.snoozeText.getCurrentTextColor(), USED_UP_TEXT_ALPHA));
        binding.alarmButton.setContentDescription(context.getString(R.string.fork_snooze_none_left_description));
        binding.dismissOnlyButton.setText(context.getString(R.string.fork_snooze_none_left_button, binding.dismissOnlyButton.getText()));
        binding.snoozeSelectorLayout.setVisibility(View.GONE);
    }
}
