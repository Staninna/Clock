// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.clock;

import static com.best.deskclock.settings.PreferencesDefaultValues.DEFAULT_DIGITAL_CLOCK_FONT_SIZE;

import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.best.deskclock.DeskClockApplication;
import com.best.deskclock.R;
import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.databinding.WorldClockItemBinding;
import com.best.deskclock.fork.theme.MorphCard;
import com.best.deskclock.uicomponents.AutoSizingTextClock;
import com.best.deskclock.utils.ThemeUtils;
import com.google.android.material.color.ColorRoles;
import com.google.android.material.color.MaterialColors;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * The clock tab: a much larger, bold time, and city cards that are light while it is day in the
 * city and dark while it is night there.
 */
public final class ClockTabLook {

    /** The clock shrinks itself to the width of the screen, so this is an upper bound. */
    private static final int CLOCK_SIZE_SP = 132;
    private static final int CLOCK_SIZE_LANDSCAPE_SP = 96;
    private static final int MARGIN_DP = 16;

    private static final int SUNRISE_HOUR = 6;
    private static final int SUNSET_HOUR = 18;

    private ClockTabLook() {
    }

    /**
     * Enlarges the time of the clock tab. A size or a font the user picked in the settings stays.
     */
    public static void enlarge(@NonNull AutoSizingTextClock clock, int sizeInSettings, @Nullable Typeface ownFont) {
        // The time fills the width, so it needs a margin of its own.
        final int margin = Math.round(MARGIN_DP * clock.getResources().getDisplayMetrics().density);
        clock.setPadding(margin, clock.getPaddingTop(), margin, clock.getPaddingBottom());
        if (ownFont == null) {
            clock.setTypeface(Typeface.DEFAULT_BOLD);
        }
        if (sizeInSettings == DEFAULT_DIGITAL_CLOCK_FONT_SIZE) {
            final boolean isLandscape = clock.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
            clock.applyUserPreferredTextSizeSp(isLandscape ? CLOCK_SIZE_LANDSCAPE_SP : CLOCK_SIZE_SP);
        }
    }

    /**
     * Colors the card of a city for the time of day there. The card changes along with its clock.
     */
    public static void showCity(@NonNull WorldClockItemBinding binding, @NonNull TimeZone timeZone) {
        final View card = binding.getRoot();
        if (card.getTag(R.id.fork_city_time_zone) == null) {
            binding.digitalClock.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence text, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable text) {
                    refreshCity(binding);
                }
            });
        }
        card.setTag(R.id.fork_city_time_zone, timeZone);
        refreshCity(binding);
    }

    /**
     * Colors the card again after upstream gave it a new background.
     */
    public static void refreshCity(@NonNull WorldClockItemBinding binding) {
        final View card = binding.getRoot();
        if (!(card.getTag(R.id.fork_city_time_zone) instanceof TimeZone timeZone)
            || !SettingsDAO.isCardBackgroundDisplayed(DeskClockApplication.getDefaultSharedPreferences(card.getContext()))) {
            return;
        }

        final Drawable background = card.getBackground() instanceof RippleDrawable ripple
            ? ripple.getDrawable(0) : card.getBackground();
        if (!(background instanceof MorphCard morphCard)) {
            return;
        }

        final int primary = MaterialColors.getColor(card, androidx.appcompat.R.attr.colorPrimary);
        final ColorRoles roles = MaterialColors.getColorRoles(primary, isDay(timeZone, System.currentTimeMillis()));
        final int cardColor = roles.getAccentContainer();
        final int content = roles.getOnAccentContainer();

        morphCard.setColor(cardColor);
        setTextColor(binding.worldClockCityContainer.cityName, content);
        setTextColor(binding.worldClockCityContainer.hoursAhead, content);
        setTextColor(binding.worldClockCityContainer.cityNote, content);
        binding.digitalClock.setBackground(ThemeUtils.pillBackground(card.getResources().getDisplayMetrics(), content));
        setTextColor(binding.digitalClock, cardColor);
    }

    /** Setting a color draws the text again, and this runs with every change of the time. */
    private static void setTextColor(@NonNull TextView view, int color) {
        if (view.getCurrentTextColor() != color) {
            view.setTextColor(color);
        }
    }

    @VisibleForTesting
    static boolean isDay(@NonNull TimeZone timeZone, long now) {
        final Calendar there = Calendar.getInstance(timeZone);
        there.setTimeInMillis(now);
        final int hour = there.get(Calendar.HOUR_OF_DAY);
        return hour >= SUNRISE_HOUR && hour < SUNSET_HOUR;
    }
}
