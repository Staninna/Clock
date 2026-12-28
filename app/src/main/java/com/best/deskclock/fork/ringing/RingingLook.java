// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.ringing;

import static com.best.deskclock.settings.PreferencesDefaultValues.DEFAULT_ALARM_CLOCK_COLOR;
import static com.best.deskclock.settings.PreferencesDefaultValues.DEFAULT_DIGITAL_CLOCK_FONT_SIZE;
import static com.best.deskclock.settings.PreferencesDefaultValues.DEFAULT_DISMISS_TITLE_COLOR;
import static com.best.deskclock.settings.PreferencesDefaultValues.DEFAULT_SLIDE_ZONE_COLOR;
import static com.best.deskclock.settings.PreferencesDefaultValues.DEFAULT_SNOOZE_TITLE_COLOR;
import static com.best.deskclock.settings.PreferencesDefaultValues.getDefaultAlarmInversePrimaryColor;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.graphics.ColorUtils;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;

import com.best.deskclock.R;
import com.best.deskclock.data.DataModel;
import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.databinding.AlarmActivityBinding;
import com.best.deskclock.databinding.ExpiredTimersActivityBinding;
import com.best.deskclock.fork.theme.ForkExpressive;
import com.best.deskclock.settings.PreferencesKeys;
import com.best.deskclock.utils.LogUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;

/**
 * The look of the ringing alarm, the expired timers and their previews: a big clock on a turning
 * shape in wallpaper colors, and a slide button that stretches and springs back.
 *
 * <p>Everything here is drawing. Whatever goes wrong is logged and leaves upstream's screen as it
 * was, because an alarm must always be able to ring and stop. A color, photo or size the user
 * picked in the settings stays. A settings screen stores the defaults it shows, so a stored value
 * only counts as picked when it differs from the default.</p>
 */
public final class RingingLook {

    /** How much the slide button grows and thins at the end of the slide. */
    private static final float STRETCH = 0.2f;
    private static final float THIN = 0.08f;

    /** Room for the time inside the scallops, as a share of the shape. */
    private static final float CLOCK_SHARE = 0.76f;
    private static final int BIG_CLOCK_SP = 200;

    private RingingLook() {
    }

    /**
     * Runs after upstream has set up the clock and the slider or buttons.
     *
     * @param alarmImage the background photo of this alarm, if it may have its own
     */
    public static void apply(@NonNull AlarmActivityBinding binding, @NonNull SharedPreferences prefs,
                             @Nullable String alarmImage) {
        try {
            if (TextUtils.isEmpty(alarmImage) && TextUtils.isEmpty(SettingsDAO.getAlarmBackgroundImage(prefs))) {
                addShape(binding, prefs);
            }
            colorSlider(binding, prefs);
            colorButtons(binding, prefs);
        } catch (RuntimeException e) {
            LogUtils.e("Could not style the ringing screen", e);
        }
    }

    private static void addShape(@NonNull AlarmActivityBinding binding, @NonNull SharedPreferences prefs) {
        if (SettingsDAO.getAlarmClockStyle(prefs) != DataModel.ClockStyle.DIGITAL
            || SettingsDAO.getAlarmClockColor(prefs) != DEFAULT_ALARM_CLOCK_COLOR) {
            return;
        }

        final Context context = binding.getRoot().getContext();
        final DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        final boolean isPortrait = metrics.heightPixels > metrics.widthPixels;
        final int side = Math.round(isPortrait
            ? Math.min(metrics.widthPixels * 0.86f, metrics.heightPixels * 0.36f)
            : Math.min(metrics.widthPixels * 0.4f, metrics.heightPixels * 0.72f));

        binding.clockLayout.addView(
            new TurningCookie(context, color(binding.clockLayout, com.google.android.material.R.attr.colorPrimaryContainer)),
            0, new FrameLayout.LayoutParams(side, side, Gravity.CENTER));

        final FrameLayout.LayoutParams clockParams = (FrameLayout.LayoutParams) binding.digitalClock.getLayoutParams();
        clockParams.width = Math.round(side * CLOCK_SHARE);
        clockParams.gravity = Gravity.CENTER;
        binding.digitalClock.setLayoutParams(clockParams);
        binding.digitalClock.setTextColor(color(binding.clockLayout, com.google.android.material.R.attr.colorOnPrimaryContainer));
        if (SettingsDAO.getAlarmDigitalClockFontSize(prefs) == DEFAULT_DIGITAL_CLOCK_FONT_SIZE) {
            // The clock shrinks its text to the width it gets.
            binding.digitalClock.applyUserPreferredTextSizeSp(BIG_CLOCK_SP);
        }
        if (SettingsDAO.getAlarmFont(prefs) == null) {
            binding.digitalClock.setTypeface(Typeface.create(binding.digitalClock.getTypeface(), Typeface.BOLD));
        }
    }

    private static void colorSlider(@NonNull AlarmActivityBinding binding, @NonNull SharedPreferences prefs) {
        final View zone = binding.slideZoneLayout;
        if (areTitlesDefault(prefs) && SettingsDAO.getSlideZoneColor(prefs) == DEFAULT_SLIDE_ZONE_COLOR
            && zone.getBackground() != null) {
            zone.getBackground().mutate().setTint(color(zone, com.google.android.material.R.attr.colorSecondaryContainer));
            final int text = onSecondaryContainer(zone);
            binding.snoozeText.setTextColor(text);
            binding.dismissText.setTextColor(text);
        }

        if (isInversePrimary(prefs, PreferencesKeys.KEY_ALARM_BUTTON_COLOR, zone.getContext())) {
            final int primary = color(zone, androidx.appcompat.R.attr.colorPrimary);
            binding.alarmButton.setBackgroundColor(primary);
            binding.alarmButton.setIconTint(ColorStateList.valueOf(color(zone, com.google.android.material.R.attr.colorOnPrimary)));
            binding.pill.setFillColor(ColorUtils.setAlphaComponent(primary, 128));
        }
    }

    private static void colorButtons(@NonNull AlarmActivityBinding binding, @NonNull SharedPreferences prefs) {
        final Context context = binding.getRoot().getContext();
        if (!areTitlesDefault(prefs)
            || !isInversePrimary(prefs, PreferencesKeys.KEY_SNOOZE_BUTTON_COLOR, context)
            || !isInversePrimary(prefs, PreferencesKeys.KEY_DISMISS_BUTTON_COLOR, context)) {
            return;
        }

        final int primary = color(binding.snoozeButton, androidx.appcompat.R.attr.colorPrimary);
        final int onPrimary = color(binding.snoozeButton, com.google.android.material.R.attr.colorOnPrimary);
        binding.snoozeButton.setBackgroundColor(color(binding.snoozeButton, com.google.android.material.R.attr.colorSecondaryContainer));
        binding.snoozeButton.setTextColor(onSecondaryContainer(binding.snoozeButton));
        for (MaterialButton button : new MaterialButton[]{binding.dismissButton, binding.dismissOnlyButton}) {
            button.setBackgroundColor(primary);
            button.setTextColor(onPrimary);
        }
    }

    private static boolean areTitlesDefault(@NonNull SharedPreferences prefs) {
        return SettingsDAO.getSnoozeTitleColor(prefs) == DEFAULT_SNOOZE_TITLE_COLOR
            && SettingsDAO.getDismissTitleColor(prefs) == DEFAULT_DISMISS_TITLE_COLOR;
    }

    private static boolean isInversePrimary(@NonNull SharedPreferences prefs, @NonNull String key, @NonNull Context context) {
        final int standard = getDefaultAlarmInversePrimaryColor(context);
        return prefs.getInt(key, standard) == standard;
    }

    @ColorInt
    private static int color(@NonNull View view, @AttrRes int attribute) {
        return MaterialColors.getColor(view, attribute);
    }

    /** The accent themes do not define this color, so it has to be readable on their container. */
    @ColorInt
    private static int onSecondaryContainer(@NonNull View view) {
        return ForkExpressive.readable(color(view, com.google.android.material.R.attr.colorOnSecondaryContainer),
            color(view, com.google.android.material.R.attr.colorSecondaryContainer));
    }

    /**
     * Stretches the slide button towards the side it was pulled to.
     *
     * @param pulled how far it was pulled, negative to the left
     * @param room   how far it can go
     */
    public static void stretch(@NonNull View button, float pulled, float room) {
        if (button.getTag(R.id.fork_slide_springs) instanceof SpringAnimation[] springs) {
            for (SpringAnimation spring : springs) {
                spring.cancel();
            }
            button.setTranslationX(pulled);
        }
        if (room <= 0f || !ForkExpressive.areAnimationsEnabled()) {
            return;
        }

        final float share = Math.min(1f, Math.abs(pulled) / room);
        button.setPivotX(pulled > 0 ? button.getWidth() : 0f);
        button.setPivotY(button.getHeight() / 2f);
        button.setScaleX(1f + STRETCH * share);
        button.setScaleY(1f - THIN * share);
    }

    /**
     * Lets the slide button snap back to the middle, instead of upstream's glide.
     */
    public static void springBack(@NonNull View button) {
        button.animate().cancel();
        if (!ForkExpressive.areAnimationsEnabled()) {
            button.setTranslationX(0f);
            button.setScaleX(1f);
            button.setScaleY(1f);
            return;
        }

        SpringAnimation[] springs;
        if (button.getTag(R.id.fork_slide_springs) instanceof SpringAnimation[] existing) {
            springs = existing;
        } else {
            springs = new SpringAnimation[]{
                new SpringAnimation(button, DynamicAnimation.TRANSLATION_X).setSpring(ForkExpressive.spring()),
                new SpringAnimation(button, DynamicAnimation.SCALE_X).setSpring(ForkExpressive.spring()),
                new SpringAnimation(button, DynamicAnimation.SCALE_Y).setSpring(ForkExpressive.spring())
            };
            button.setTag(R.id.fork_slide_springs, springs);
        }
        springs[0].animateToFinalPosition(0f);
        springs[1].animateToFinalPosition(1f);
        springs[2].animateToFinalPosition(1f);
    }

    /**
     * The expired timers screen: the same shape behind the timers, unless there is a photo or the
     * screen is see-through.
     */
    public static void apply(@NonNull ExpiredTimersActivityBinding binding, @NonNull SharedPreferences prefs) {
        try {
            if (SettingsDAO.isTimerBackgroundTransparent(prefs) || !TextUtils.isEmpty(SettingsDAO.getTimerBackgroundImage(prefs))) {
                return;
            }

            final ViewGroup root = binding.getRoot();
            final DisplayMetrics metrics = root.getResources().getDisplayMetrics();
            final int side = Math.round(Math.min(
                Math.max(metrics.widthPixels, metrics.heightPixels) * 0.62f,
                Math.min(metrics.widthPixels, metrics.heightPixels) * 1.2f));

            final ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(side, side);
            params.startToStart = params.endToEnd = params.topToTop = params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
            root.addView(new TurningCookie(root.getContext(), color(root, com.google.android.material.R.attr.colorPrimaryContainer)),
                root.indexOfChild(binding.timerBackgroundImage) + 1, params);
        } catch (RuntimeException e) {
            LogUtils.e("Could not style the expired timers", e);
        }
    }
}
