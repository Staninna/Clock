// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.theme;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.AttrRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.best.deskclock.R;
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
        final StateListShapeAppearanceModel shape = keyShape(root.getContext());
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
    private static StateListShapeAppearanceModel keyShape(@NonNull Context context) {
        final TypedArray attrs = context.obtainStyledAttributes(R.style.ForkShape_PressMorph,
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
