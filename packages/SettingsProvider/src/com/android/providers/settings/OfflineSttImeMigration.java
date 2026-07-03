/*
 * Copyright (C) 2026 e Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.providers.settings;

import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.text.TextUtils;

import com.android.providers.settings.SettingsState.Setting;

final class OfflineSttImeMigration {
    private static final String IME_PACKAGE = "foundation.e.stt.offline";
    private static final String IME_ID =
            IME_PACKAGE + "/dev.notune.transcribe.RustInputMethodService";

    private static final String MIGRATED_KEY = "eos_offline_stt_ime_migrated";
    private static final char INPUT_METHOD_SEPARATOR = ':';
    private static final char INPUT_METHOD_SUBTYPE_SEPARATOR = ';';

    private final Context context;
    private final SettingsState secureSettings;

    OfflineSttImeMigration(Context context, SettingsState secureSettings) {
        this.context = context;
        this.secureSettings = secureSettings;
    }


    void migrateIfNeeded() {
        if (isMigrationDone()) {
            return;
        }


        if (!isImeInstalled()) {
            return;
        }


        enableImeIfDisabled();
        markMigrationDone();
    }


    private boolean isMigrationDone() {
        final Setting marker = secureSettings.getSettingLocked(MIGRATED_KEY);
        return !marker.isNull() && "1".equals(marker.getValue());
    }


    private boolean isImeInstalled() {
        try {
            context.getPackageManager().getPackageInfo(IME_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }


    private void enableImeIfDisabled() {
        final String enabledImes =
                secureSettings.getSettingLocked(Settings.Secure.ENABLED_INPUT_METHODS).getValue();
        if (isImeEnabled(enabledImes)) {
            return;
        }


        secureSettings.insertSettingLocked(
                Settings.Secure.ENABLED_INPUT_METHODS,
                appendIme(enabledImes),
                null, false,
                SettingsState.SYSTEM_PACKAGE_NAME);
    }


    private boolean isImeEnabled(String enabledImes) {
        if (TextUtils.isEmpty(enabledImes)) {
            return false;
        }


        final TextUtils.SimpleStringSplitter splitter =
                new TextUtils.SimpleStringSplitter(INPUT_METHOD_SEPARATOR);
        splitter.setString(enabledImes);
        while (splitter.hasNext()) {
            if (IME_ID.equals(extractImeId(splitter.next()))) {
                return true;
            }
        }
        return false;
    }


    private String extractImeId(String enabledImeEntry) {
        final int subtypeSeparatorIndex = enabledImeEntry.indexOf(INPUT_METHOD_SUBTYPE_SEPARATOR);
        if (subtypeSeparatorIndex == -1) {
            return enabledImeEntry;
        }


        return enabledImeEntry.substring(0, subtypeSeparatorIndex);
    }


    private String appendIme(String enabledImes) {
        if (TextUtils.isEmpty(enabledImes)) {
            return IME_ID;
        }


        return enabledImes + INPUT_METHOD_SEPARATOR + IME_ID;
    }


    private void markMigrationDone() {
        secureSettings.insertSettingLocked(
                MIGRATED_KEY,
                "1",
                null, false,
                SettingsState.SYSTEM_PACKAGE_NAME);
    }
}
