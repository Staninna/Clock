// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.math;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static androidx.core.util.TypedValueCompat.dpToPx;
import static com.best.deskclock.DeskClockApplication.getDefaultSharedPreferences;
import static com.best.deskclock.settings.PreferencesDefaultValues.DEFAULT_MATH_HARDNESS_LEVEL;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.view.HapticFeedbackConstantsCompat;
import androidx.core.widget.NestedScrollView;

import com.best.deskclock.R;
import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.databinding.AlarmEditBottomSheetBinding;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.uicomponents.CustomDialog;
import com.best.deskclock.utils.ThemeUtils;
import com.best.deskclock.utils.Utils;
import com.google.android.material.radiobutton.MaterialRadioButton;

import java.util.function.Consumer;

/**
 * The fork's math rows in the alarm editing panel, around upstream's "hardness level" row: a switch
 * above it and the number of problems below it.
 */
public final class AlarmMathRows {

    private AlarmMathRows() {
    }

    /**
     * Shows the math settings of the alarm. The first call adds the rows to the panel.
     *
     * @param context      the context for dialogs
     * @param onDialogOpen receives a dialog opened from a row
     * @param onChanged    called when the user changes a math setting: the panel must bind the math rows
     *                     and everything that depends on them again
     * @return {@code true} if the alarm has no hardness level to choose: upstream's row is hidden
     */
    public static boolean bind(@NonNull Context context, @NonNull AlarmEditBottomSheetBinding binding, @NonNull Alarm alarm,
                               @NonNull Consumer<AlertDialog> onDialogOpen, @NonNull Runnable onChanged) {

        final SharedPreferences prefs = getDefaultSharedPreferences(context);

        if (switchRow(binding) == null) {
            addRows(binding, ThemeUtils.loadFont(SettingsDAO.getGeneralFont(prefs)));
        }

        bindSwitch(binding, alarm, prefs, onChanged);
        bindProblemCount(context, binding, alarm, prefs, onDialogOpen, onChanged);

        if (MathSettings.isPerAlarmDisabled(prefs) || !alarm.math.challengeEnabled) {
            binding.mathHardnessLevelLayout.setVisibility(GONE);
            binding.mathHardnessLevelLayout.setOnClickListener(null);
            return true;
        }
        return false;
    }

    /** The switch: shown whenever one of the math rows is. */
    public static CheckBox switchRow(@NonNull AlarmEditBottomSheetBinding binding) {
        return binding.getRoot().findViewById(R.id.fork_math_challenge_on_off);
    }

    public static View problemCountRow(@NonNull AlarmEditBottomSheetBinding binding) {
        return binding.getRoot().findViewById(R.id.fork_math_problem_count_layout);
    }

    private static void addRows(@NonNull AlarmEditBottomSheetBinding binding, Typeface font) {
        final View hardnessRow = binding.mathHardnessLevelLayout;
        final ViewGroup panel = (ViewGroup) hardnessRow.getParent();

        final View switchRow = inflateRow(panel, R.layout.fork_alarm_edit_math_switch, font);
        panel.addView(switchRow, panel.indexOfChild(hardnessRow));

        final View countRow = inflateRow(panel, R.layout.fork_alarm_edit_math_count, font);
        panel.addView(countRow, panel.indexOfChild(hardnessRow) + 1);

        putBelow(switchRow, binding.missedAlarmRepeatLimitLayout);
        putBelow(hardnessRow, switchRow);
        putBelow(countRow, hardnessRow);
        putBelow(binding.crescendoDurationLayout, countRow);
    }

    @NonNull
    private static View inflateRow(@NonNull ViewGroup panel, @LayoutRes int layout, Typeface font) {
        final View row = LayoutInflater.from(panel.getContext()).inflate(layout, panel, false);
        ThemeUtils.applyFontToTextViews(row, font);
        return row;
    }

    private static void putBelow(@NonNull View row, @NonNull View rowAbove) {
        final ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) row.getLayoutParams();
        params.topToBottom = rowAbove.getId();
        row.setLayoutParams(params);
    }

    /**
     * Per-alarm switch to turn the math challenge off, e.g. for kitchen timers or bedtime alarms.
     * Shown whenever a math challenge could apply to this alarm.
     */
    private static void bindSwitch(@NonNull AlarmEditBottomSheetBinding binding, @NonNull Alarm alarm,
                                   @NonNull SharedPreferences prefs, @NonNull Runnable onChanged) {

        final CheckBox row = switchRow(binding);
        final boolean challengeConfigured = !MathSettings.isPerAlarmDisabled(prefs)
            || !DEFAULT_MATH_HARDNESS_LEVEL.equals(SettingsDAO.getAlarmMathHardnessLevel(prefs));

        if (!challengeConfigured) {
            row.setVisibility(GONE);
            return;
        }

        row.setVisibility(VISIBLE);
        row.setOnCheckedChangeListener(null);
        row.setChecked(alarm.math.challengeEnabled);
        row.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Utils.performHapticFeedback(buttonView, SettingsDAO.isVibrationsEnabled(prefs), HapticFeedbackConstantsCompat.VIRTUAL_KEY);
            alarm.math.challengeEnabled = isChecked;
            onChanged.run();
        });
    }

    /**
     * Number of math problems for this alarm; only shown with per-alarm math settings and a math
     * challenge enabled for the alarm.
     */
    private static void bindProblemCount(@NonNull Context context, @NonNull AlarmEditBottomSheetBinding binding,
                                         @NonNull Alarm alarm, @NonNull SharedPreferences prefs,
                                         @NonNull Consumer<AlertDialog> onDialogOpen, @NonNull Runnable onChanged) {

        final View row = problemCountRow(binding);

        if (MathSettings.isPerAlarmDisabled(prefs)
            || !alarm.math.challengeEnabled
            || DEFAULT_MATH_HARDNESS_LEVEL.equals(alarm.mathHardnessLevel)) {
            row.setVisibility(GONE);
            return;
        }

        row.setVisibility(VISIBLE);

        final int count = alarm.math.problemCount;
        final TextView value = row.findViewById(R.id.fork_math_problem_count_value);
        value.setText(count <= 0
            ? context.getString(R.string.fork_math_problem_count_auto_short,
                MathChallengeLevels.requiredProblemCount(alarm.mathHardnessLevel))
            : String.valueOf(count));

        row.setOnClickListener(v -> {
            final AlertDialog dialog = createProblemCountDialog(context, alarm, onChanged);
            onDialogOpen.accept(dialog);
            dialog.show();
        });
    }

    @NonNull
    private static AlertDialog createProblemCountDialog(@NonNull Context context, @NonNull Alarm alarm, @NonNull Runnable onChanged) {
        final String[] entries = context.getResources().getStringArray(R.array.fork_math_problem_count_entries);
        final int padding = (int) dpToPx(24, context.getResources().getDisplayMetrics());
        final int minHeight = (int) dpToPx(48, context.getResources().getDisplayMetrics());

        final RadioGroup group = new RadioGroup(context);
        group.setPadding(padding, 0, padding, 0);

        for (int i = 0; i < entries.length; i++) {
            final MaterialRadioButton button = new MaterialRadioButton(context);
            button.setId(View.generateViewId());
            button.setText(entries[i]);
            button.setTag(i);
            button.setMinHeight(minHeight);
            group.addView(button);
            if (i == Math.max(0, alarm.math.problemCount)) {
                button.setChecked(true);
            }
        }

        final NestedScrollView scrollView = new NestedScrollView(context);
        scrollView.addView(group);

        return CustomDialog.create(
            context,
            null,
            AppCompatResources.getDrawable(context, R.drawable.ic_calculate),
            context.getString(R.string.fork_math_problem_count_title),
            null,
            scrollView,
            null,
            null,
            context.getString(android.R.string.cancel),
            null,
            null,
            null,
            alertDialog -> group.setOnCheckedChangeListener((radioGroup, checkedId) -> {
                final RadioButton checked = radioGroup.findViewById(checkedId);
                if (checked != null) {
                    alarm.math.problemCount = (int) checked.getTag();
                    onChanged.run();
                }
                alertDialog.dismiss();
            }),
            CustomDialog.SoftInputMode.NONE
        );
    }
}
