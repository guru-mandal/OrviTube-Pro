package com.newtube.mobile.ui.common;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData;

/**
 * One-tap Incognito session toggle in the Home top bar.
 * Pauses watch history, search history, and local resume/stats tracking while active,
 * then restores the user's previous settings when turned off.
 */
public final class IncognitoMode {
    private static final String PREFS = "orvi_incognito";
    private static final String KEY_ACTIVE = "active";
    private static final String KEY_PREV_HISTORY = "prev_history_state";
    private static final String KEY_PREV_SEARCH_OFF = "prev_search_disabled";

    private IncognitoMode() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isOn(@NonNull Context context) {
        return com.newtube.mobile.Profiles.isIncognito() || prefs(context).getBoolean(KEY_ACTIVE, false);
    }

    /** Toggles Incognito mode and returns the new active state. */
    public static boolean toggle(@NonNull Context context) {
        if (com.newtube.mobile.Profiles.isIncognito()) {
            return true;
        }
        boolean next = !isOn(context);
        setOn(context, next);
        return next;
    }

    public static void setOn(@NonNull Context context, boolean on) {
        if (com.newtube.mobile.Profiles.isIncognito()) {
            com.liskovsoft.youtubeapi.app.Incognito.sOn = true;
            return;
        }
        SharedPreferences p = prefs(context);
        boolean wasOn = p.getBoolean(KEY_ACTIVE, false);
        if (wasOn == on) {
            com.liskovsoft.youtubeapi.app.Incognito.sOn = on;
            return;
        }
        com.liskovsoft.youtubeapi.app.Incognito.sOn = on;
        GeneralData general = GeneralData.instance(context);
        SearchData search = SearchData.instance(context);
        if (on) {
            p.edit()
                    .putBoolean(KEY_ACTIVE, true)
                    .putInt(KEY_PREV_HISTORY, general.getHistoryState())
                    .putBoolean(KEY_PREV_SEARCH_OFF, search.isSearchHistoryDisabled())
                    .apply();
            general.setHistoryState(GeneralData.HISTORY_DISABLED);
            search.setSearchHistoryDisabled(true);
            com.liskovsoft.youtubeapi.search.v2.SearchServiceGates.setHistoryDisabled(true);
            MediaServiceManager.instance().enableHistory(false);
            LastSession.clearMedia(context);
        } else {
            int prevHistory = p.getInt(KEY_PREV_HISTORY, GeneralData.HISTORY_AUTO);
            boolean prevSearchOff = p.getBoolean(KEY_PREV_SEARCH_OFF, false);
            p.edit()
                    .putBoolean(KEY_ACTIVE, false)
                    .remove(KEY_PREV_HISTORY)
                    .remove(KEY_PREV_SEARCH_OFF)
                    .apply();
            general.setHistoryState(prevHistory);
            search.setSearchHistoryDisabled(prevSearchOff);
            com.liskovsoft.youtubeapi.search.v2.SearchServiceGates.setHistoryDisabled(prevSearchOff);
            MediaServiceManager.instance().enableHistory(
                    prevHistory == GeneralData.HISTORY_AUTO || prevHistory == GeneralData.HISTORY_ENABLED);
        }
    }
}
