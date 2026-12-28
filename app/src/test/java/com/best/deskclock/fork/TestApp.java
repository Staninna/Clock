// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork;

import android.app.Application;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;

import com.best.deskclock.DeskClockApplication;
import com.best.deskclock.data.DataModel;

import org.robolectric.RuntimeEnvironment;
import org.robolectric.util.ReflectionHelpers;

/**
 * The part of the running app that alarms need: its context and its data. The application's own
 * {@code onCreate} needs resources that unit tests lack.
 */
public final class TestApp {

    private TestApp() {
    }

    /**
     * @return the settings of the app
     */
    public static SharedPreferences start() {
        final DeskClockApplication app = new DeskClockApplication();
        ReflectionHelpers.callInstanceMethod(ContextWrapper.class, app, "attachBaseContext",
            ReflectionHelpers.ClassParameter.from(Context.class, RuntimeEnvironment.getApplication()));
        setInstance(app);

        final SharedPreferences prefs = DeskClockApplication.getDefaultSharedPreferences(app);
        DataModel.getDataModel().init(prefs);
        return prefs;
    }

    public static void stop() {
        setInstance(null);
    }

    private static void setInstance(Application app) {
        ReflectionHelpers.setStaticField(DeskClockApplication.class, "sInstance", app);
    }
}
