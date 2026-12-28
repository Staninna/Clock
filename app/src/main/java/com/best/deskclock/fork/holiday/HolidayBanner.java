// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.holiday;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.best.deskclock.DeskClockApplication;
import com.best.deskclock.R;
import com.best.deskclock.base.AppExecutors;
import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.databinding.ForkHolidayBannerBinding;
import com.best.deskclock.dialogfragment.DatePickerDialogFragment;
import com.best.deskclock.fork.theme.ForkExpressive;
import com.best.deskclock.provider.Alarm;
import com.best.deskclock.utils.ThemeUtils;
import com.google.android.material.color.ColorRoles;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.util.Calendar;

/**
 * The holiday pause on the alarm tab: its menu item, the date picker and the banner that shows the
 * dates for as long as a holiday is planned or going on.
 */
public final class HolidayBanner implements DefaultLifecycleObserver,
    SharedPreferences.OnSharedPreferenceChangeListener {

    private final Fragment mFragment;
    private final ForkHolidayBannerBinding mBinding;
    private final SharedPreferences mPrefs;

    private HolidayBanner(@NonNull Fragment fragment, @NonNull ForkHolidayBannerBinding binding) {
        mFragment = fragment;
        mBinding = binding;
        mPrefs = DeskClockApplication.getDefaultSharedPreferences(fragment.requireContext());
    }

    /**
     * Called once the views of the alarm tab exist.
     */
    public static void attach(@NonNull Fragment fragment, @NonNull ForkHolidayBannerBinding binding) {
        final HolidayBanner banner = new HolidayBanner(fragment, binding);
        binding.forkHolidayEnd.setOnClickListener(v -> save(fragment.requireContext(), null));
        binding.forkHolidayCard.setOnClickListener(v -> pickDates(fragment));
        ForkExpressive.endBeforeButtons(binding.getRoot());

        // The accent themes have a tertiary color, but not its container.
        final Context context = binding.getRoot().getContext();
        final ColorRoles colors = MaterialColors.getColorRoles(context,
            MaterialColors.getColor(binding.getRoot(), com.google.android.material.R.attr.colorTertiary));
        binding.forkHolidayCard.setCardBackgroundColor(colors.getAccentContainer());
        binding.forkHolidayIcon.setImageTintList(ColorStateList.valueOf(colors.getOnAccentContainer()));
        binding.forkHolidayBannerTitle.setTextColor(colors.getOnAccentContainer());
        binding.forkHolidayText.setTextColor(colors.getOnAccentContainer());
        binding.forkHolidayEnd.setTextColor(colors.getOnAccentContainer());

        fragment.getViewLifecycleOwner().getLifecycle().addObserver(banner);
        reconnectPicker(fragment);
    }

    public static void addMenuItem(@NonNull Fragment fragment, @NonNull Menu menu) {
        menu.add(0, R.id.fork_menu_holiday, 1, R.string.fork_holiday_title)
            .setIcon(R.drawable.ic_fork_holiday)
            .setOnMenuItemClickListener(item -> {
                pickDates(fragment);
                return true;
            })
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        mPrefs.registerOnSharedPreferenceChangeListener(this);
        refresh();
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        mPrefs.unregisterOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onSharedPreferenceChanged(@NonNull SharedPreferences prefs, @Nullable String key) {
        if (HolidayPause.KEY_START.equals(key) || HolidayPause.KEY_END.equals(key)) {
            // Changes are saved from a background thread, and both keys change in one go.
            mBinding.getRoot().post(this::refresh);
        }
    }

    private void refresh() {
        final Context context = mBinding.getRoot().getContext();
        final HolidayPause.Dates holiday = HolidayPause.current(mPrefs);

        mBinding.getRoot().setVisibility(holiday == null ? View.GONE : View.VISIBLE);
        if (holiday != null) {
            final boolean hasStarted = holiday.hasStarted();
            mBinding.forkHolidayText.setText(context.getString(
                hasStarted ? R.string.fork_holiday_banner_active : R.string.fork_holiday_banner_planned,
                holiday.format(context)));
            mBinding.forkHolidayEnd.setText(hasStarted ? R.string.fork_holiday_end : R.string.fork_holiday_cancel);
        }
    }

    private static void pickDates(@NonNull Fragment fragment) {
        final SharedPreferences prefs = DeskClockApplication.getDefaultSharedPreferences(fragment.requireContext());

        // Upstream's picker wants an alarm. One at the end of today keeps today selectable.
        final Calendar now = Calendar.getInstance();
        final Alarm range = new Alarm(now.get(Calendar.YEAR), now.get(Calendar.MONTH),
            now.get(Calendar.DAY_OF_MONTH), 23, 59);
        final HolidayPause.Dates holiday = HolidayPause.current(prefs);
        if (holiday != null) {
            range.pauseStartDate = holiday.start();
            range.pauseEndDate = holiday.end();
        }

        final Context context = fragment.requireContext().getApplicationContext();
        DatePickerDialogFragment.showMaterialDateRangePicker(fragment.getChildFragmentManager(), range,
            SettingsDAO.getFirstDayOfWeek(prefs), ThemeUtils.loadFont(SettingsDAO.getGeneralFont(prefs)),
            (start, end) -> save(context, new HolidayPause.Dates(start, end)));
    }

    /**
     * A picker that is open while the screen turns comes back without its listener, and its save
     * button would do nothing.
     */
    @SuppressWarnings("unchecked")
    private static void reconnectPicker(@NonNull Fragment fragment) {
        final Fragment picker = fragment.getChildFragmentManager()
            .findFragmentByTag(DatePickerDialogFragment.TAG_DATE_RANGE_PICKER);
        if (picker instanceof MaterialDatePicker<?> open) {
            final Context context = fragment.requireContext().getApplicationContext();
            ((MaterialDatePicker<Pair<Long, Long>>) open).addOnPositiveButtonClickListener(dates -> {
                if (dates.first != null && dates.second != null) {
                    save(context, new HolidayPause.Dates(dates.first, dates.second));
                }
            });
        }
    }

    private static void save(@NonNull Context context, @Nullable HolidayPause.Dates holiday) {
        final Context appContext = context.getApplicationContext();
        AppExecutors.getDiskIO().execute(() -> HolidayPause.set(appContext, holiday));
    }
}
