// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.spotify;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.best.deskclock.data.CustomRingtone;
import com.best.deskclock.ringtone.CustomRingtoneHolder;

/**
 * A Spotify track, album, playlist, artist, show or episode saved in the ringtone picker. The
 * picker shows and removes it like a sound file the user added.
 */
public class SpotifyRingtoneHolder extends CustomRingtoneHolder {

    SpotifyRingtoneHolder(@NonNull Uri alarmUri, @NonNull String title) {
        // Not a stored custom ringtone: the id is never used.
        super(new CustomRingtone(-1, alarmUri, title), true);
    }
}
