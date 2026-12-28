// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.homeassistant;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.text.format.DateUtils;

import androidx.annotation.NonNull;

import com.best.deskclock.utils.LogUtils;

/**
 * Sends the next alarm once Home Assistant can be reached again. Waits for a network, and tries
 * again after 5, 10, 15 minutes and so on while the server does not answer. Survives a restart.
 */
public final class NextAlarmJob extends JobService {

    private static final int JOB_ID = 0x4841; // "HA"
    private static final long PAUSE_MS = 5 * DateUtils.MINUTE_IN_MILLIS;

    static void schedule(@NonNull Context context) {
        try {
            context.getSystemService(JobScheduler.class).schedule(
                new JobInfo.Builder(JOB_ID, new ComponentName(context, NextAlarmJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setMinimumLatency(DateUtils.MINUTE_IN_MILLIS)
                    .setBackoffCriteria(PAUSE_MS, JobInfo.BACKOFF_POLICY_LINEAR)
                    .setPersisted(true)
                    .build());
        } catch (RuntimeException e) {
            LogUtils.e("HomeAssistant: unable to plan sending the next alarm later", e);
        }
    }

    static void cancel(@NonNull Context context) {
        context.getSystemService(JobScheduler.class).cancel(JOB_ID);
    }

    @Override
    public boolean onStartJob(@NonNull JobParameters params) {
        HomeAssistant.sendNextAlarmAgain(this, isDone -> jobFinished(params, !isDone));
        return true;
    }

    @Override
    public boolean onStopJob(@NonNull JobParameters params) {
        // The network went away: try again when it is back.
        return true;
    }
}
