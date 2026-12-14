// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.spotify;

import static android.view.View.GONE;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.recyclerview.widget.RecyclerView;

import com.best.deskclock.R;
import com.best.deskclock.databinding.RingtoneItemSoundBinding;
import com.best.deskclock.ringtone.RingtoneAdapter;
import com.best.deskclock.uidata.UiConfig;

/**
 * An action row of the Spotify section of the ringtone picker: browse the user's Spotify account,
 * or add content from a link.
 */
public final class SpotifyActionRow implements RingtoneAdapter.RingtoneItem {

    public static final int VIEW_TYPE = Integer.MIN_VALUE + 2;

    private final boolean mBrowse;
    private final Runnable mOnClick;

    /**
     * @param browse {@code true} for the "browse your Spotify" row, {@code false} for "add from link"
     */
    SpotifyActionRow(boolean browse, @NonNull Runnable onClick) {
        mBrowse = browse;
        mOnClick = onClick;
    }

    @Override
    public int getViewType() {
        return VIEW_TYPE;
    }

    @NonNull
    public static RecyclerView.ViewHolder createViewHolder(@NonNull ViewGroup parent, @NonNull UiConfig.Fonts fonts) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
            .inflate(R.layout.ringtone_item_sound, parent, false), fonts);
    }

    public void bind(@NonNull RecyclerView.ViewHolder holder) {
        final RingtoneItemSoundBinding binding = ((ViewHolder) holder).mBinding;
        final Context context = holder.itemView.getContext();

        if (mBrowse) {
            binding.ringtoneImage.setImageDrawable(AppCompatResources.getDrawable(context, R.drawable.ic_fork_library_music));
            binding.ringtoneName.setText(SpotifyAccount.isLoggedIn(context)
                ? R.string.fork_spotify_browse_row
                : R.string.fork_spotify_login_row);
        } else {
            binding.ringtoneImage.setImageDrawable(AppCompatResources.getDrawable(context, R.drawable.ic_add));
            binding.ringtoneName.setText(R.string.fork_spotify_add_row);
        }

        holder.itemView.setOnClickListener(v -> mOnClick.run());
    }

    private static final class ViewHolder extends RecyclerView.ViewHolder {

        private final RingtoneItemSoundBinding mBinding;

        private ViewHolder(@NonNull View itemView, @NonNull UiConfig.Fonts fonts) {
            super(itemView);

            mBinding = RingtoneItemSoundBinding.bind(itemView);
            mBinding.soundImageSelected.setVisibility(GONE);
            mBinding.deleteRingtoneButton.setVisibility(GONE);
            mBinding.ringtoneName.setTypeface(fonts.general());
        }
    }
}
