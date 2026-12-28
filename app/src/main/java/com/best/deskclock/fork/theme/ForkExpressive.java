// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.theme;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StyleRes;
import androidx.core.graphics.ColorUtils;
import androidx.core.widget.TextViewCompat;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.best.deskclock.DeskClockApplication;
import com.best.deskclock.R;
import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.utils.ThemeUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.BaseProgressIndicator;
import com.google.android.material.shape.RelativeCornerSize;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.shape.StateListShapeAppearanceModel;

/**
 * The fork's Material 3 Expressive look for upstream's View screens. Upstream code calls in here
 * through one-line hooks; everything that decides how things look lives in this class and in
 * {@code res/values/fork_styles_expressive.xml}.
 */
public final class ForkExpressive {

    /** Outside corners of a group of rows. Inside the group upstream uses 4 dp, 2 dp apart. */
    public static final int GROUP_RADIUS_DP = 24;
    /** Corners of the one card on a screen that matters most. */
    public static final int HERO_RADIUS_DP = 28;
    /** Largest size of the next alarm on top of the alarm tab. */
    private static final int NEXT_ALARM_SP = 30;
    /** All corners of a row while it is pressed, see {@link MorphCard}. */
    static final int PRESSED_RADIUS_DP = 16;

    /** Corner size of the central FAB, as a share of its size: a rounded square. */
    private static final float MAIN_FAB_CORNER = 0.3f;
    /** Corner size of the side buttons: a circle. */
    private static final float SIDE_FAB_CORNER = 0.5f;
    /** How much of its roundness a FAB keeps while it is pressed. */
    private static final float PRESSED_CORNER_FACTOR = 0.55f;

    /** Expressive "fast spatial" spring: quick, with a small bounce. */
    private static final float SPRING_STIFFNESS = 800f;
    private static final float SPRING_DAMPING = 0.6f;

    /** Wave of a running timer's progress ring, in dp. */
    private static final int TIMER_WAVE_AMPLITUDE_DP = 3;
    private static final int TIMER_WAVELENGTH_DP = 24;
    private static final int TIMER_WAVE_SPEED_DP = 20;
    private static final int TIMER_TRACK_GAP_DP = 4;

    private ForkExpressive() {
    }

    /**
     * The one spring of the app, for everything that changes shape or place.
     */
    @NonNull
    public static SpringForce spring() {
        return new SpringForce().setStiffness(SPRING_STIFFNESS).setDampingRatio(SPRING_DAMPING);
    }

    /**
     * @return {@code false} if the user switched animations off in Android
     */
    public static boolean areAnimationsEnabled() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }

    /**
     * @return {@code color}, or black or white when it cannot be read on {@code background}. The
     * accent themes of upstream define some container colors without the color that goes on them.
     */
    @ColorInt
    public static int readable(@ColorInt int color, @ColorInt int background) {
        final int solid = ColorUtils.setAlphaComponent(background, 255);
        if (ColorUtils.calculateContrast(color, solid) >= 4.5) {
            return color;
        }
        return ColorUtils.calculateLuminance(solid) > 0.4 ? Color.BLACK : Color.WHITE;
    }

    /**
     * Fills the card of a row that is on. Without card backgrounds, which the user picks in the
     * settings, the row stays as it is.
     */
    public static void fillCard(@NonNull View row, boolean isOn) {
        fillCard(row, isOn, com.google.android.material.R.attr.colorSecondaryContainer);
    }

    static void fillCard(@NonNull View row, boolean isOn, @AttrRes int color) {
        if (isOn && hasCardBackgrounds(row.getContext()) && row.getBackground() instanceof RippleDrawable ripple
            && ripple.getDrawable(0) instanceof MorphCard card) {
            card.setColor(MaterialColors.getColor(row, color));
        }
    }

    /**
     * A spring as the course of an animation that upstream times itself: it goes a little past the
     * end and comes back.
     */
    @NonNull
    public static TimeInterpolator springInterpolator() {
        final double stiffness = 380, damping = 0.75, seconds = 0.5;
        final double decay = damping * Math.sqrt(stiffness);
        final double swing = Math.sqrt(stiffness) * Math.sqrt(1 - damping * damping);
        return share -> share >= 1f ? 1f : (float) (1 - Math.exp(-decay * share * seconds)
            * (Math.cos(swing * share * seconds) + decay / swing * Math.sin(swing * share * seconds)));
    }

    static boolean hasCardBackgrounds(@NonNull Context context) {
        return SettingsDAO.isCardBackgroundDisplayed(DeskClockApplication.getDefaultSharedPreferences(context));
    }

    /**
     * The next alarm on top of the alarm tab: large bold type on a card in the primary container
     * color. The card follows the background and border the user picked for cards.
     */
    public static void styleNextAlarm(@NonNull View card, @NonNull TextView time, @NonNull TextView timeLeft) {
        final Context context = card.getContext();
        final boolean isFilled = hasCardBackgrounds(context);
        final int content = MaterialColors.getColor(card, isFilled
            ? com.google.android.material.R.attr.colorOnPrimaryContainer
            : com.google.android.material.R.attr.colorOnSurface);
        final float density = context.getResources().getDisplayMetrics().density;

        final MorphCard background = new MorphCard();
        background.setCornerRadius(HERO_RADIUS_DP * density);
        background.setColor(isFilled
            ? MaterialColors.getColor(card, com.google.android.material.R.attr.colorPrimaryContainer)
            : Color.TRANSPARENT);
        final boolean hasBorder = SettingsDAO.isCardBorderDisplayed(DeskClockApplication.getDefaultSharedPreferences(context));
        if (hasBorder) {
            background.setStroke(Math.round(2 * density),
                MaterialColors.getColor(card, androidx.appcompat.R.attr.colorPrimary));
        }
        card.setBackground(background);

        final boolean isCard = isFilled || hasBorder;
        final int horizontal = Math.round((isCard ? 20 : 4) * density);
        final int vertical = Math.round((isCard ? 16 : 4) * density);
        card.setPadding(horizontal, vertical, horizontal, vertical);
        endBeforeButtons(card);

        time.setTextColor(content);
        timeLeft.setTextColor(content);
        // Auto-size only shrinks a text to its view, so the view gets the height of the largest size.
        // While upstream's auto-size is on, setTextSize does nothing.
        TextViewCompat.setAutoSizeTextTypeWithDefaults(time, TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE);
        time.setTextSize(TypedValue.COMPLEX_UNIT_SP, NEXT_ALARM_SP);
        time.setMinHeight(time.getLineHeight());
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(time, 18, NEXT_ALARM_SP, 1, TypedValue.COMPLEX_UNIT_SP);
        if (((ViewGroup) card).getChildAt(0) instanceof ImageView icon) {
            icon.setImageTintList(ColorStateList.valueOf(content));
        }
    }

    /**
     * On a phone held sideways the buttons are beside the list. Ends a full-width card before them,
     * as upstream does with the list.
     */
    public static void endBeforeButtons(@NonNull View card) {
        final Context context = card.getContext();
        if (!ThemeUtils.isPortrait(context) && !ThemeUtils.isTablet()
            && card.getLayoutParams() instanceof ViewGroup.MarginLayoutParams margins) {
            // The margins of the layout are for left and right, setting only the end drops them.
            final int margin = margins.leftMargin;
            margins.setMarginStart(margin);
            margins.setMarginEnd(margin + ThemeUtils.getFabClearanceMarginPx(
                DeskClockApplication.getDefaultSharedPreferences(context), context.getResources().getDisplayMetrics()));
            card.setLayoutParams(margins);
        }
    }

    /**
     * Layers the fork's Expressive styles over the theme and accent color upstream just applied.
     * Must run before the activity inflates its views.
     */
    public static void applyTheme(@NonNull Activity activity) {
        activity.getTheme().applyStyle(R.style.ForkThemeOverlay_Expressive, true);
    }

    /**
     * Main screen: an emphasized title, a rounded-square central FAB in the primary container
     * color and tonal round side buttons, all of which squeeze a little while pressed.
     */
    public static void styleMainScreen(@NonNull MaterialToolbar toolbar, @NonNull FloatingActionButton fab,
                                       @NonNull FloatingActionButton leftButton,
                                       @NonNull FloatingActionButton rightButton) {

        toolbar.setTitleTextAppearance(toolbar.getContext(), R.style.ForkTextAppearance_TopBarTitle);

        styleFab(fab, com.google.android.material.R.attr.colorPrimaryContainer,
            com.google.android.material.R.attr.colorOnPrimaryContainer, MAIN_FAB_CORNER);
        styleFab(leftButton, com.google.android.material.R.attr.colorSecondaryContainer,
            com.google.android.material.R.attr.colorOnSecondaryContainer, SIDE_FAB_CORNER);
        styleFab(rightButton, com.google.android.material.R.attr.colorSecondaryContainer,
            com.google.android.material.R.attr.colorOnSecondaryContainer, SIDE_FAB_CORNER);
    }

    /**
     * Gives every button below {@code root} the Expressive press: round at rest, a rounded square
     * while pressed, with a spring between the two. Colors and strokes stay upstream's.
     */
    public static void morphButtonsOnPress(@NonNull View root) {
        morph(root, R.style.ForkShape_PressMorph);
    }

    /**
     * Gives every weekday below {@code root} its shape: a circle that springs to a rounded square
     * when it is chosen.
     */
    static void morphDaysOnCheck(@NonNull View root) {
        morph(root, R.style.ForkShape_Day);
    }

    private static void morph(@NonNull View root, @StyleRes int shapeStyle) {
        final StateListShapeAppearanceModel shape = keyShape(root.getContext(), shapeStyle);
        if (shape == null) {
            return;
        }
        applyKeyShape(root, shape, ThemeUtils.areSystemAnimationsDisabled(root.getContext()));
    }

    /**
     * A running timer's ring waves, like Material 3 Expressive progress indicators; a paused,
     * expired or reset timer's ring is a plain line again.
     */
    public static void waveWhileRunning(@Nullable BaseProgressIndicator<?> indicator, boolean running) {
        if (indicator == null) {
            return;
        }

        final float density = indicator.getResources().getDisplayMetrics().density;
        final boolean animate = !ThemeUtils.areSystemAnimationsDisabled(indicator.getContext());
        final int amplitude = running && animate ? Math.round(TIMER_WAVE_AMPLITUDE_DP * density) : 0;

        if (indicator.getWaveAmplitude() == amplitude) {
            return;
        }

        indicator.setWavelength(Math.round(TIMER_WAVELENGTH_DP * density));
        indicator.setWaveSpeed(Math.round(TIMER_WAVE_SPEED_DP * density));
        indicator.setIndicatorTrackGapSize(Math.round(TIMER_TRACK_GAP_DP * density));
        indicator.setWaveAmplitude(amplitude);
    }

    @SuppressLint("ClickableViewAccessibility")
    private static void styleFab(@NonNull FloatingActionButton fab, @AttrRes int containerColor,
                                 @AttrRes int contentColor, float corner) {

        fab.setBackgroundTintList(ColorStateList.valueOf(MaterialColors.getColor(fab, containerColor)));
        fab.setImageTintList(ColorStateList.valueOf(MaterialColors.getColor(fab, contentColor)));
        setCorner(fab, corner);

        if (ThemeUtils.areSystemAnimationsDisabled(fab.getContext())) {
            return;
        }

        final SpringAnimation spring = new SpringAnimation(new FloatValueHolder(corner))
            .setSpring(new SpringForce(corner).setStiffness(SPRING_STIFFNESS).setDampingRatio(SPRING_DAMPING));
        spring.addUpdateListener((animation, value, velocity) -> setCorner(fab, value));

        // Only watches the touch: returns false so upstream's click handling runs as before.
        fab.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> spring.animateToFinalPosition(corner * PRESSED_CORNER_FACTOR);
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> spring.animateToFinalPosition(corner);
            }
            return false;
        });
    }

    private static void setCorner(@NonNull FloatingActionButton fab, float corner) {
        // A bouncy spring overshoots: keep the corner between a square and a circle.
        final float clamped = Math.max(0f, Math.min(0.5f, corner));
        fab.setShapeAppearanceModel(ShapeAppearanceModel.builder()
            .setAllCornerSizes(new RelativeCornerSize(clamped))
            .build());
    }

    @Nullable
    private static StateListShapeAppearanceModel keyShape(@NonNull Context context, @StyleRes int shapeStyle) {
        final TypedArray attrs = context.obtainStyledAttributes(shapeStyle,
            new int[]{com.google.android.material.R.attr.shapeAppearance});
        try {
            return StateListShapeAppearanceModel.create(context, attrs, 0);
        } finally {
            attrs.recycle();
        }
    }

    private static void applyKeyShape(@NonNull View view, @NonNull StateListShapeAppearanceModel shape,
                                      boolean animationsDisabled) {

        if (view instanceof MaterialButton button) {
            button.setShapeAppearance(shape);
            if (!animationsDisabled) {
                button.setCornerSpringForce(new SpringForce()
                    .setStiffness(SPRING_STIFFNESS).setDampingRatio(SPRING_DAMPING));
            }
        } else if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                applyKeyShape(group.getChildAt(i), shape, animationsDisabled);
            }
        }
    }
}
