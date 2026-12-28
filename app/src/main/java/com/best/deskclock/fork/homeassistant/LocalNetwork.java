// SPDX-License-Identifier: GPL-3.0-only

package com.best.deskclock.fork.homeassistant;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Android 17 blocks connections to devices at home until the user allows them. Without the
 * permission the server search finds nothing and a connection just times out.
 */
final class LocalNetwork {

    static final String PERMISSION = Manifest.permission.ACCESS_LOCAL_NETWORK;

    private LocalNetwork() {
    }

    static boolean isBlocked(@NonNull Context context) {
        return Build.VERSION.SDK_INT >= 37
            && context.checkSelfPermission(PERMISSION) != PackageManager.PERMISSION_GRANTED;
    }

    /**
     * @return {@code true} if the user has to allow local connections before this address can work
     */
    static boolean needsPermission(@NonNull Context context, @NonNull String url) {
        final String host = HomeAssistantClient.hostOf(HomeAssistantClient.normalizeUrl(url));
        return isBlocked(context) && HomeAssistantClient.isLocalHost(host) && !isThisDevice(host);
    }

    private static boolean isThisDevice(@NonNull String host) {
        return host.equals("localhost") || host.equals("::1") || host.startsWith("127.");
    }

    /**
     * Replaces a failure to connect by the reason, when that is the missing permission. Also for a
     * public name that leads to an address at home. Not on the main thread, it may look up the name.
     */
    @NonNull
    static HomeAssistantClient.HomeAssistantException explain(@NonNull Context context, @NonNull String url,
                                                             @NonNull HomeAssistantClient.HomeAssistantException error) {
        return switch (error.failure) {
            case HOST_NOT_FOUND, CONNECTION_REFUSED, TIMEOUT, NETWORK ->
                isBlocked(context) && (needsPermission(context, url) || leadsHome(url))
                    ? new HomeAssistantClient.HomeAssistantException(
                        HomeAssistantClient.Failure.LOCAL_NETWORK_DENIED, 0, null, error)
                    : error;
            default -> error;
        };
    }

    private static boolean leadsHome(@NonNull String url) {
        try {
            final InetAddress address = InetAddress.getByName(
                HomeAssistantClient.hostOf(HomeAssistantClient.normalizeUrl(url)));
            return !address.isLoopbackAddress()
                && HomeAssistantClient.isLocalHost(String.valueOf(address.getHostAddress()));
        } catch (UnknownHostException e) {
            return false;
        }
    }
}
