/*
 * Copyright (C) 2024 E FOUNDATION
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.android.server.location;

import static com.android.internal.util.ConcurrentUtils.DIRECT_EXECUTOR;

import android.annotation.NonNull;
import android.annotation.Nullable;
import android.content.Context;
import android.location.Location;
import android.location.LocationResult;
import android.location.LocationManager;
import android.location.util.identity.CallerIdentity;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;


import com.android.server.FgThread;
import com.android.server.location.provider.LocationProviderManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

public class FakeLocationResolver {
    public static final String TAG = "FakeLocationResolver";

    private static final String FAKE_LOCATIONS_URI = "content://foundation.e.advancedprivacy.fakelocations";

    private static final String PARAM_UID = "uid";
    private static final String PARAM_LATITUDE = "latitude";
    private static final String PARAM_LONGITUDE = "longitude";

    private static final String FAKE_LOCATION_PROVIDER = LocationManager.FUSED_PROVIDER;

    public static @Nullable LocationResult fakeLocations(
            @NonNull Context context,
            @Nullable LocationResult baseLocations,
            @NonNull CallerIdentity identity) {
        final int uid = identity.getUid();
        final String packageName = identity.getPackageName();

        if (baseLocations == null || packageName == null || uid < 0) {
            Log.w(TAG, "FakeLocationResolver::fakeLocations invalid parameters");
            return baseLocations;
        }
        final FakeLocation latLon = getFakeLocation(context, packageName, uid);
        if (latLon == null) return baseLocations;

        return LocationResult.wrap(overrideLatLon(baseLocations.asList(), latLon));
    }

    public static @Nullable Location fakeLocation(
            @NonNull Context context,
            @Nullable Location baseLocation,
            @NonNull CallerIdentity identity) {
        final int uid = identity.getUid();
        final String packageName = identity.getPackageName();

        if (baseLocation == null || packageName == null || uid < 0) {
            Log.w(TAG, "FakeLocationResolver::fakeLocation invalid parameters");
            return baseLocation;
        }
        final FakeLocation latLon = getFakeLocation(context, packageName, uid);
        if (latLon == null) return baseLocation;

        return overrideLatLon(baseLocation, latLon);
    }

    public static boolean hasFakeLocation(@NonNull Context context, @NonNull CallerIdentity identity) {
        final int uid = identity.getUid();
        final String packageName = identity.getPackageName();

        if (packageName == null || uid < 0) {
            Log.w(TAG, "FakeLocationResolver::hasFakeLocation invalid parameters");
            return false;
        }
        final FakeLocation latLon = getFakeLocation(context, packageName, uid);
        if (latLon == null) {
            return false;
        }

        return true;
    }

    public static @Nullable Location buildFakeLocation(
            @NonNull Context context,
            @NonNull CallerIdentity identity,
            @Nullable String provider
    ){
        final int uid = identity.getUid();
        final String packageName = identity.getPackageName();
        if (packageName == null || uid < 0) {
            Log.w(TAG, "FakeLocationResolver::buildFakeLocation invalid parameters");
            return null;
        }

        final FakeLocation latLon = getFakeLocation(context, packageName, uid);
        if (latLon == null) {
            return null;
        }

        final String fakeProvider = (provider != null) ? provider : FAKE_LOCATION_PROVIDER;
        return buildFakeLocationObject(latLon, fakeProvider);
    }

    public static boolean deliverFakeLocationQuickly(
            @NonNull Context context,
            @NonNull CallerIdentity identity,
            @NonNull LocationProviderManager.LocationTransport transport,
            @Nullable String provider
    ) {
        Location fakeLocation = buildFakeLocation(context, identity, provider);
        if (fakeLocation == null) {
            return false;
        }

        // Take the same executor as in all LocationRegistration constructor
        Executor executor = (identity.getPid() == Process.myPid()) ? FgThread.getExecutor() : DIRECT_EXECUTOR;
        executor.execute(() -> {
            try {
                transport.deliverOnLocationChanged(LocationResult.wrap(fakeLocation), null);
            } catch (Exception e) {
                Log.e(TAG, "FakeLocationResolver::deliverFakeLocationQuickly can't deliver fakelocation to "  + identity.getPackageName());
            }
        });

        return true;
    }

    private static class FakeLocation {
        double latitude;
        double longitude;

        public FakeLocation(double latitude, double longitude) {
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }

    private static @Nullable FakeLocation getFakeLocation(@NonNull Context context, @NonNull String packageName, int uid) {
        // getContentResolver requires that
        // binder.getCallingUId() and context.getOpPackageName() are coherent.
        final long ident = Binder.clearCallingIdentity();
        try {
            final Bundle extra = new Bundle();
            extra.putInt(PARAM_UID, uid);
            final Bundle result = context.getContentResolver().call(
                    Uri.parse(FAKE_LOCATIONS_URI),
                    "",
                    packageName,
                    extra
            );

            if (result != null && result.containsKey(PARAM_LATITUDE) && result.containsKey(PARAM_LONGITUDE)) {
                return new FakeLocation(result.getDouble(PARAM_LATITUDE), result.getDouble(PARAM_LONGITUDE));
            }
        } catch(Exception e) {
            Log.w(TAG, "Can't getFakeLocation", e);
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
        return null;
    }

    private static @NonNull List<Location> overrideLatLon(@NonNull List<Location> baseLocations, @NonNull FakeLocation latLon) {
        final ArrayList<Location> fakedLocations = new ArrayList<Location>(baseLocations.size());
        for (Location location: baseLocations) {
            Location fakedLocation = overrideLatLon(location, latLon);

            fakedLocations.add(fakedLocation);
        }
        return fakedLocations;
    }

    private static @NonNull Location overrideLatLon(@NonNull Location baseLocation, @NonNull FakeLocation latLon) {
        final Location fakedLocation = new Location(baseLocation);
        fakedLocation.setLatitude(latLon.latitude);
        fakedLocation.setLongitude(latLon.longitude);
        fakedLocation.setAltitude(3.0);
        fakedLocation.setSpeed(0.01f);

        return fakedLocation;
    }

    private static @NonNull Location buildFakeLocationObject(
            @NonNull FakeLocation latLon,
            @NonNull String provider
    ) {
        Location fakedLocation = new Location(provider);
        fakedLocation.setLatitude(latLon.latitude);
        fakedLocation.setLongitude(latLon.longitude);

        // Set default value for all the other required fields.
        fakedLocation.setAccuracy(3f);
        fakedLocation.setAltitude(3.0);
        fakedLocation.setBearing(1f);
        fakedLocation.setSpeed(0.01f);
        fakedLocation.setTime(System.currentTimeMillis());
        fakedLocation.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());

        fakedLocation.setBearingAccuracyDegrees(0.1f);
        fakedLocation.setVerticalAccuracyMeters(0.1f);
        fakedLocation.setSpeedAccuracyMetersPerSecond(0.01f);

        return fakedLocation;
    }
}
