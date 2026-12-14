// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.spotify;

import static com.best.deskclock.DeskClockApplication.getDefaultSharedPreferences;

import android.content.SharedPreferences;
import android.net.Uri;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.loader.app.LoaderManager;

import com.best.deskclock.R;
import com.best.deskclock.data.SettingsDAO;
import com.best.deskclock.ringtone.HeaderHolder;
import com.best.deskclock.ringtone.RingtoneAdapter;
import com.best.deskclock.ringtone.RingtonePickerActivity;
import com.best.deskclock.utils.ThemeUtils;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The Spotify section of the ringtone picker: two rows to add content, and the saved sources.
 *
 * <p>Spotify sources can't be previewed: a tap selects the source, a second tap lets the user rename
 * it or change its link.</p>
 */
public final class SpotifyPicker {

    /** Key to an extra that defines if Spotify content can be chosen (alarms only). */
    public static final String EXTRA_ALLOW_SPOTIFY = "extra_allow_spotify";

    private final RingtonePickerActivity mActivity;
    private final SharedPreferences mPrefs;
    private final FragmentManager mFragmentManager;
    private final boolean mAllowSpotify;
    private final Supplier<Uri> mSelectedUri;
    private final Runnable mStopPreview;
    private final Consumer<Uri> mSelect;
    private RingtoneAdapter mAdapter;

    /**
     * @param isNew       {@code false} when the activity is recreated, e.g. after a rotation
     * @param selectedUri gives the selected ringtone
     * @param stopPreview stops the ringtone being previewed
     * @param select      selects a ringtone; the picker then reloads the list
     */
    public SpotifyPicker(@NonNull RingtonePickerActivity activity, boolean isNew, @NonNull Supplier<Uri> selectedUri,
                         @NonNull Runnable stopPreview, @NonNull Consumer<Uri> select) {

        mActivity = activity;
        mPrefs = getDefaultSharedPreferences(activity);
        mFragmentManager = activity.getSupportFragmentManager();
        mAllowSpotify = activity.getIntent().getBooleanExtra(EXTRA_ALLOW_SPOTIFY, false);
        mSelectedUri = selectedUri;
        mStopPreview = stopPreview;
        mSelect = select;

        if (!mAllowSpotify) {
            return;
        }

        if (isNew) {
            addSelectedSourceIfUnknown();
        }

        mFragmentManager.setFragmentResultListener(SpotifySourceDialogFragment.REQUEST_KEY, activity,
            (requestKey, bundle) -> {
                String result = bundle.getString(SpotifySourceDialogFragment.RESULT_URI);
                SpotifyUtils.Source source = SpotifyUtils.fromAlarmUri(result == null ? null : Uri.parse(result));
                if (source != null) {
                    onSourceChosen(source);
                }
            });

        activity.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onResume(@NonNull LifecycleOwner owner) {
                refreshActionRows();
            }
        });
    }

    /**
     * An alarm may use a Spotify source that is not in the list (e.g. after a restore).
     */
    private void addSelectedSourceIfUnknown() {
        final Uri selected = mSelectedUri.get();
        final SpotifyUtils.Source current = SpotifyUtils.fromAlarmUri(selected);
        if (current == null) {
            return;
        }

        for (SpotifyUtils.Source source : SpotifySourcesDAO.getSources(mPrefs)) {
            if (source.toAlarmUri().equals(selected)) {
                return;
            }
        }

        SpotifySourcesDAO.addSource(mPrefs, current);
    }

    /**
     * @return the rows of the picker with the Spotify section added before the device sounds.
     * {@code items} itself stays as it is: the loader delivers the same list again after a rotation.
     */
    @NonNull
    public List<RingtoneAdapter.RingtoneItem> addRows(@NonNull List<RingtoneAdapter.RingtoneItem> items,
                                                      @NonNull RingtoneAdapter adapter) {
        mAdapter = adapter;

        // The device sounds are the last section. The list is empty when the sounds couldn't be read.
        int position = items.size() - 1;
        while (position >= 0 && items.get(position).getViewType() != RingtoneAdapter.VIEW_TYPE_HEADER) {
            position--;
        }

        if (!mAllowSpotify || position < 0) {
            return items;
        }

        final List<RingtoneAdapter.RingtoneItem> rows = new ArrayList<>();
        rows.add(new HeaderHolder(R.string.fork_spotify_section));
        rows.add(new SpotifyActionRow(true, () -> {
            mStopPreview.run();
            SpotifyBrowseDialogFragment.show(mFragmentManager);
        }));
        rows.add(new SpotifyActionRow(false, () -> {
            mStopPreview.run();
            SpotifySourceDialogFragment.show(mFragmentManager, SpotifySourceDialogFragment.newInstance(null));
        }));
        for (SpotifyUtils.Source source : SpotifySourcesDAO.getSources(mPrefs)) {
            rows.add(new SpotifyRingtoneHolder(source.toAlarmUri(), source.displayTitle(mActivity)));
        }

        final List<RingtoneAdapter.RingtoneItem> result = new ArrayList<>(items);
        result.addAll(position, rows);
        return result;
    }

    /**
     * Called when a ringtone is tapped, before the picker selects it.
     *
     * @return {@code true} if the tap is handled: the user edits the Spotify source already selected
     */
    public boolean onClick(@NonNull Uri uri) {
        if (!SpotifyUtils.isSpotifyAlarmUri(uri)) {
            return false;
        }

        if (uri.equals(mSelectedUri.get())) {
            SpotifySourceDialogFragment.show(mFragmentManager, SpotifySourceDialogFragment.newInstance(uri));
            return true;
        }

        showSelectedMessage();
        return false;
    }

    /**
     * Removes a Spotify source from the list. Alarms using it keep working: their ringtone URI holds
     * all the information.
     *
     * @return {@code false} if the ringtone is no Spotify source: the picker must remove it
     */
    public boolean onRemove(@NonNull Uri uri, @NonNull Uri defaultUri) {
        if (!SpotifyUtils.isSpotifyAlarmUri(uri)) {
            return false;
        }

        SpotifySourcesDAO.removeSource(mPrefs, uri);

        if (uri.equals(mSelectedUri.get())) {
            mSelect.accept(defaultUri);
        }

        reload();
        return true;
    }

    private void onSourceChosen(@NonNull SpotifyUtils.Source source) {
        // Replace the previous version of the same source (e.g. renamed).
        final SpotifyUtils.Source previous = SpotifyUtils.fromAlarmUri(mSelectedUri.get());
        if (previous != null && !(previous.type() == source.type() && previous.id().equals(source.id()))) {
            // The link was changed: keep the old source in the list too.
            SpotifySourcesDAO.addSource(mPrefs, previous);
        }

        SpotifySourcesDAO.addSource(mPrefs, source);

        mStopPreview.run();
        mSelect.accept(source.toAlarmUri());
        reload();

        showSelectedMessage();
    }

    private void reload() {
        LoaderManager.getInstance(mActivity).restartLoader(0, null, mActivity);
    }

    /**
     * The action rows change after logging in or out.
     */
    private void refreshActionRows() {
        if (mAdapter == null) {
            return;
        }

        final List<RingtoneAdapter.RingtoneItem> items = mAdapter.getItems();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i) instanceof SpotifyActionRow) {
                mAdapter.notifyItemChanged(i);
            }
        }
    }

    private void showSelectedMessage() {
        final int message = SpotifyUtils.isSpotifyInstalled(mActivity)
            ? R.string.fork_spotify_selected_message
            : R.string.fork_spotify_selected_not_installed_message;

        Snackbar snackbar = Snackbar.make(mActivity.findViewById(R.id.coordinator_layout), message, Snackbar.LENGTH_LONG);
        TextView text = snackbar.getView().findViewById(com.google.android.material.R.id.snackbar_text);
        if (text != null) {
            text.setMaxLines(4);
            text.setTypeface(ThemeUtils.loadFont(SettingsDAO.getGeneralFont(mPrefs)));
        }
        snackbar.show();
    }

    /**
     * Shows the Spotify icon if the ringtone is Spotify content.
     *
     * @return {@code false} if the ringtone isn't Spotify content: nothing changed
     */
    public static boolean showIcon(@NonNull ImageView view, @Nullable Uri uri) {
        if (!SpotifyUtils.isSpotifyAlarmUri(uri)) {
            return false;
        }

        view.setImageDrawable(AppCompatResources.getDrawable(view.getContext(), R.drawable.ic_fork_queue_music));
        return true;
    }
}
