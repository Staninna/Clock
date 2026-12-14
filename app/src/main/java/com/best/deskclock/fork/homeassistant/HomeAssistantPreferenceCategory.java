// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.homeassistant;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceManager;

import com.best.deskclock.R;

/**
 * The "Integrations" section of the main settings screen. Its only row opens the Home Assistant
 * settings.
 */
public class HomeAssistantPreferenceCategory extends PreferenceCategory {

    public static final String KEY_HOME_ASSISTANT_SETTINGS = "key_home_assistant_settings";

    public HomeAssistantPreferenceCategory(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onAttachedToHierarchy(@NonNull PreferenceManager preferenceManager) {
        super.onAttachedToHierarchy(preferenceManager);

        // A preference can only be added once the category is attached.
        if (getPreferenceCount() > 0) {
            return;
        }

        final Preference entry = new Preference(getContext());
        entry.setKey(KEY_HOME_ASSISTANT_SETTINGS);
        entry.setLayoutResource(R.layout.settings_preference_layout);
        entry.setTitle(R.string.fork_ha_settings_title);
        entry.setSummary(R.string.fork_ha_settings_summary);
        entry.setIcon(R.drawable.ic_fork_home_automation);
        entry.setSingleLineTitle(false);
        addPreference(entry);
    }
}
