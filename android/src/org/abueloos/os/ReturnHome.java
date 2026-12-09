package org.abueloos.os;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.telecom.TelecomManager;
import android.util.Log;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Back to the home screen when the screen turns off (elders.return_home_mode), so she never
 * wakes the phone up inside WhatsApp or another app she does not recognise.
 * - "immediate": HomeActivity is brought to the front as soon as the screen turns off.
 * - "delayed": only after return_home_delay_min minutes with the screen off. A wake-up alarm
 *   does it on time (a plain Handler stops while the phone sleeps) and SCREEN_ON checks again,
 *   in case Android delayed that alarm.
 * Never while a phone or WhatsApp call is on (the proximity sensor turns the screen off at the
 * ear), nor over a screen that must stay: the call screen or a reminder / alarm still showing.
 * Driven by AbueloCoreService's SCREEN_OFF / SCREEN_ON receiver: those broadcasts are only
 * delivered to receivers registered in code, never to the manifest.
 */
final class ReturnHome {
    private static final String TAG = "AbueloReturnHome";

    /** Open screens that must never be closed under her: the call screen, a reminder or alarm. */
    private static final Set<Activity> openProtected =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private static boolean tracking;

    private static final Handler main = new Handler(Looper.getMainLooper());
    /** elapsedRealtime() of the last SCREEN_OFF in "delayed" mode; 0 = nothing pending. */
    private static long screenOffAt;
    private static AlarmManager.OnAlarmListener pendingReturn;

    private ReturnHome() {}

    /** Starts noting which protected screens are open. Call once, early (the service's onCreate). */
    static synchronized void startTracking(Context c) {
        if (tracking) return;
        tracking = true;
        ((Application) c.getApplicationContext()).registerActivityLifecycleCallbacks(
                new Application.ActivityLifecycleCallbacks() {
                    @Override
                    public void onActivityCreated(Activity a, Bundle state) {
                        if (a instanceof InCallActivity || a instanceof ReminderActivity) openProtected.add(a);
                    }

                    @Override
                    public void onActivityDestroyed(Activity a) {
                        openProtected.remove(a);
                    }

                    @Override public void onActivityStarted(Activity a) {}
                    @Override public void onActivityResumed(Activity a) {}
                    @Override public void onActivityPaused(Activity a) {}
                    @Override public void onActivityStopped(Activity a) {}
                    @Override public void onActivitySaveInstanceState(Activity a, Bundle out) {}
                });
    }

    /** The screen just turned off. Runs on the main thread (receiver). */
    static void onScreenOff(Context c) {
        cancelPending(c);
        String mode = AbueloStore.returnHomeMode(c);
        if (AbueloStore.RETURN_HOME_IMMEDIATE.equals(mode)) {
            goHomeIfSafe(c, "screen_off");
        } else if (AbueloStore.RETURN_HOME_DELAYED.equals(mode)) {
            long delayMs = AbueloStore.returnHomeDelayMin(c) * 60_000L;
            screenOffAt = SystemClock.elapsedRealtime();
            schedule(c, screenOffAt + delayMs);
        }
    }

    /** The screen just turned on: cancel the timer, but go home if its time already passed. */
    static void onScreenOn(Context c) {
        long offAt = screenOffAt;
        cancelPending(c);
        if (offAt == 0L || !AbueloStore.RETURN_HOME_DELAYED.equals(AbueloStore.returnHomeMode(c))) return;
        long delayMs = AbueloStore.returnHomeDelayMin(c) * 60_000L;
        if (SystemClock.elapsedRealtime() - offAt >= delayMs) goHomeIfSafe(c, "screen_on_late");
    }

    private static void schedule(Context c, long atElapsed) {
        final Context app = c.getApplicationContext();
        AlarmManager.OnAlarmListener listener = () -> {
            pendingReturn = null;
            screenOffAt = 0L;
            goHomeIfSafe(app, "delay_elapsed");
        };
        pendingReturn = listener;
        AlarmManager am = app.getSystemService(AlarmManager.class);
        try {
            if (am == null) throw new IllegalStateException("no AlarmManager");
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                am.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, atElapsed, TAG, listener, main);
            } else {
                am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, atElapsed, TAG, listener, main);
            }
        } catch (RuntimeException e) {
            // Last resort: a Handler (late while the phone sleeps; SCREEN_ON catches up).
            Log.w(TAG, "alarm unavailable, using a handler", e);
            main.postAtTime(listener::onAlarm, SystemClock.uptimeMillis() + (atElapsed - SystemClock.elapsedRealtime()));
        }
    }

    private static void cancelPending(Context c) {
        screenOffAt = 0L;
        AlarmManager.OnAlarmListener l = pendingReturn;
        pendingReturn = null;
        if (l == null) return;
        main.removeCallbacksAndMessages(null); // the Handler fallback, if that is what ran
        AlarmManager am = c.getApplicationContext().getSystemService(AlarmManager.class);
        if (am != null) {
            try {
                am.cancel(l);
            } catch (RuntimeException ignored) {}
        }
    }

    private static void goHomeIfSafe(Context c, String reason) {
        String skip = reasonToStay(c);
        if (skip != null) {
            Log.i(TAG, "not going home (" + reason + "): " + skip);
            return;
        }
        // NO_ANIMATION: when the screen comes back on, Home is already there, with no slide of
        // the previous app. CLEAR_TOP also closes our own screens above Home (Dialer, Photos...).
        Intent home = new Intent(c, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        try {
            c.startActivity(home);
            Log.i(TAG, "back to home (" + reason + ")");
        } catch (RuntimeException e) {
            Log.w(TAG, "could not open home", e);
        }
    }

    /** Why the phone must stay where it is right now, or null when going home is safe. */
    private static String reasonToStay(Context c) {
        if (isPhoneCallOn(c)) return "phone call";
        if (isCallAudioOn(c)) return "call audio (WhatsApp or similar)";
        if (!openProtected.isEmpty()) return "call / reminder screen open";
        // A family member is setting the phone up from the hidden panel: leave them alone.
        if (AbueloStore.isMaintenanceModeActive(c)) return "family maintenance mode";
        return null;
    }

    @SuppressWarnings("MissingPermission")
    private static boolean isPhoneCallOn(Context c) {
        if (AbueloInCallService.currentCall() != null) return true;
        try {
            TelecomManager tm = c.getSystemService(TelecomManager.class);
            return tm != null && tm.isInCall();
        } catch (RuntimeException e) { // no READ_PHONE_STATE: the InCallService check above remains
            return false;
        }
    }

    /**
     * True while any app holds call audio: a WhatsApp voice or video call is MODE_IN_COMMUNICATION,
     * a phone call MODE_IN_CALL, and an incoming call that is still ringing MODE_RINGTONE.
     */
    static boolean isCallAudioOn(Context c) {
        AudioManager am = c.getSystemService(AudioManager.class);
        if (am == null) return false;
        int mode = am.getMode();
        return mode == AudioManager.MODE_IN_CALL
                || mode == AudioManager.MODE_IN_COMMUNICATION
                || mode == AudioManager.MODE_RINGTONE;
    }
}
