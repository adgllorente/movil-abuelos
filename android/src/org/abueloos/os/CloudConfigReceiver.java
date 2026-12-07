package org.abueloos.os;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * Connects the phone to the family's Supabase project over USB, without typing anything on it:
 *
 *   adb shell am broadcast -n org.abueloos.os/.CloudConfigReceiver \
 *       -a org.abueloos.os.SET_CLOUD --es url https://xxxx.supabase.co \
 *       --es key <anon key> --es elder_id carmen
 *
 * The manifest protects it with android.permission.DUMP, which the ADB shell holds and normal
 * apps cannot get, so no other app on the phone can point it at another server.
 * scripts/connect_cloud.sh sends it with the values from .env (never committed).
 */
public final class CloudConfigReceiver extends BroadcastReceiver {
    public static final String ACTION_SET = "org.abueloos.os.SET_CLOUD";
    public static final String ACTION_CLEAR = "org.abueloos.os.CLEAR_CLOUD";
    private static final String TAG = "AbueloSync";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_CLEAR.equals(action)) {
            AbueloStore.setSupabaseConfig(context, "", "");
            Log.i(TAG, "cloud config cleared over ADB");
            setResultCode(1);
            setResultData("cleared");
            return;
        }
        if (!ACTION_SET.equals(action)) return;

        String url = intent.getStringExtra("url");
        String key = intent.getStringExtra("key");
        String elderId = intent.getStringExtra("elder_id");
        String problem = null;
        if (url == null || !url.trim().startsWith("https://")) problem = "url must start with https://";
        else if (key == null || key.trim().length() < 20) problem = "key missing or too short";
        else if (elderId == null || !elderId.trim().matches("[a-z0-9_-]{1,40}")) problem = "elder_id missing or invalid";
        if (problem != null) {
            Log.w(TAG, "cloud config rejected: " + problem);
            setResultCode(0);
            setResultData("rejected: " + problem);
            return;
        }

        AbueloStore.setSupabaseConfig(context, url, key);
        AbueloStore.setElderId(context, elderId);
        Log.i(TAG, "cloud config saved over ADB for elder " + elderId.trim());
        AbueloCoreService.requestSyncNow(context);
        setResultCode(1);
        setResultData("saved for " + elderId.trim() + "; first sync started (adb logcat -s AbueloSync)");
    }
}
