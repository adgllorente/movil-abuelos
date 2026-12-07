package org.abueloos.os;

import android.Manifest;
import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.UserManager;
import android.util.Log;

/**
 * Official Android Enterprise Device Owner receiver.
 * Activated via ADB on a fresh phone (before adding Google account):
 *   adb shell dpm set-device-owner org.abueloos.os/.AbueloDeviceAdminReceiver
 *
 * Keeps bootloader LOCKED so CaixaBank (Play Integrity), WhatsApp & VoLTE work 100%.
 */
public final class AbueloDeviceAdminReceiver extends DeviceAdminReceiver {
    private static final String TAG = "AbueloDPM";

    private static final String[] AUTO_PERMISSIONS = {
            Manifest.permission.CALL_PHONE,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_EXTERNAL_STORAGE
    };

    /** Safe system restrictions: NEVER include DISALLOW_ADJUST_VOLUME (which mutes master audio in AOSP). */
    private static final String[] SAFE_RESTRICTIONS = {
            UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES,
            UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY,
            UserManager.DISALLOW_FACTORY_RESET,
            UserManager.DISALLOW_SAFE_BOOT,
            UserManager.DISALLOW_ADD_USER,
            UserManager.DISALLOW_CONFIG_LOCALE,
            UserManager.DISALLOW_AIRPLANE_MODE
    };

    public static ComponentName component(Context c) {
        return new ComponentName(c.getApplicationContext(), AbueloDeviceAdminReceiver.class);
    }

    public static boolean isDeviceOwner(Context c) {
        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        return dpm != null && dpm.isDeviceOwnerApp(c.getPackageName());
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && "org.abueloos.os.SYNC_TIME".equals(intent.getAction())) {
            long epoch = intent.getLongExtra("epoch_ms", 0L);
            if (epoch > 0 && isDeviceOwner(context)) {
                DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
                if (dpm != null) {
                    try {
                        dpm.setTimeZone(component(context), "Europe/Madrid");
                        dpm.setTime(component(context), epoch);
                    } catch (RuntimeException ignored) {}
                }
            }
        }
    }

    @Override
    public void onEnabled(Context context, Intent intent) {
        super.onEnabled(context, intent);
        applyPoliciesIfOwner(context);
    }

    /** Applies all Device Owner protections silently if we own the device; no-op otherwise. */
    public static void applyPoliciesIfOwner(Context c) {
        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        if (dpm == null || !dpm.isDeviceOwnerApp(c.getPackageName())) {
            return;
        }
        ComponentName admin = component(c);
        String pkg = c.getPackageName();
        try {
            // 1. Re-enable Android Backup Service (disabled by default in Device Owner) so WhatsApp Drive works
            dpm.setBackupServiceEnabled(admin, true);

            // 2. Ensure master audio is NEVER muted & kill the swipe Lock Screen ("Efecto Móvil de Tapa")
            dpm.setMasterVolumeMuted(admin, false);
            try {
                dpm.setKeyguardDisabled(admin, true);
            } catch (RuntimeException ignored) {}

            // 3. Auto-grant all runtime permissions so the elder NEVER sees a permission popup
            for (String perm : AUTO_PERMISSIONS) {
                try {
                    dpm.setPermissionGrantState(admin, pkg, perm,
                            DevicePolicyManager.PERMISSION_GRANT_STATE_GRANTED);
                } catch (RuntimeException ignored) {}
            }

            // 4. Clear any hard install block during USB provisioning & apply safe OS restrictions
            dpm.clearUserRestriction(admin, UserManager.DISALLOW_INSTALL_APPS);
            dpm.clearUserRestriction(admin, UserManager.DISALLOW_UNINSTALL_APPS);
            for (String r : SAFE_RESTRICTIONS) {
                try {
                    dpm.addUserRestriction(admin, r);
                } catch (RuntimeException ignored) {}
            }
            try {
                dpm.setTimeZone(admin, "Europe/Madrid");
            } catch (RuntimeException ignored) {}

            // 5. Force GPS Location ON for family safety & automatic Church/Mass geofence
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                dpm.setLocationEnabled(admin, true);
            }

            // 6. Hide carrier SIM Toolkit popups & commercial OEM adware (Taboola, Glance, Aura, Meta),
            //    NEVER hiding Play Store (com.android.vending) or OEM Dialer (112 emergency calls).
            String[] bloatware = {
                    "com.android.stk",
                    "com.taboola.mip",
                    "com.glance.lockscreenM",
                    "com.aura.oobe.motorola",
                    "com.orange.aura.oobe",
                    "com.aura.oobe.vodafone",
                    "com.motorola.brapps",
                    "com.facebook.katana",
                    "com.facebook.appmanager",
                    "com.facebook.system",
                    "com.facebook.services",
                    "com.instagram.android",
                    "com.google.android.videos",
                    "com.google.android.apps.youtube.music"
            };
            for (String junk : bloatware) {
                try {
                    dpm.setApplicationHidden(admin, junk, true);
                } catch (RuntimeException ignored) {}
            }

            // 6b. Silence noisy marketing/tips notifications (e.g. Motorola Tips popup over clock!)
            String[] noisyPackages = {
                    "com.motorola.moto",
                    "com.motorola.actions",
                    "com.motorola.genie",
                    "com.motorola.personalize",
                    "com.google.android.youtube",
                    "com.google.android.apps.photos"
            };
            for (String noisy : noisyPackages) {
                try {
                    dpm.setPermissionGrantState(admin, noisy, Manifest.permission.POST_NOTIFICATIONS,
                            DevicePolicyManager.PERMISSION_GRANT_STATE_DENIED);
                } catch (RuntimeException ignored) {}
            }
            // 7. Set AbueloOS as persistent default Home Launcher
            IntentFilter homeFilter = new IntentFilter(Intent.ACTION_MAIN);
            homeFilter.addCategory(Intent.CATEGORY_HOME);
            homeFilter.addCategory(Intent.CATEGORY_DEFAULT);
            dpm.addPersistentPreferredActivity(admin, homeFilter, new ComponentName(c, HomeActivity.class));

            Log.i(TAG, "Device Owner policies enforced cleanly");
        } catch (RuntimeException e) {
            Log.w(TAG, "Failed applying some Device Owner policies", e);
        }
    }

    /** Temporarily unlocks Settings / App Installs when family opens FamilyActivity, or releases Device Owner. */
    public static void setFamilyMaintenanceMode(Context c, boolean unlocked) {
        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        if (dpm == null || !dpm.isDeviceOwnerApp(c.getPackageName())) return;
        ComponentName admin = component(c);
        if (unlocked) {
            dpm.clearUserRestriction(admin, UserManager.DISALLOW_INSTALL_APPS);
            dpm.clearUserRestriction(admin, UserManager.DISALLOW_UNINSTALL_APPS);
        } else {
            dpm.addUserRestriction(admin, UserManager.DISALLOW_INSTALL_APPS);
            dpm.addUserRestriction(admin, UserManager.DISALLOW_UNINSTALL_APPS);
        }
    }

    /** Emergency clean exit from Device Owner without wiping the grandparent's phone. */
    @SuppressWarnings("deprecation")
    public static boolean releaseDeviceOwner(Context c) {
        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        if (dpm == null || !dpm.isDeviceOwnerApp(c.getPackageName())) return false;
        ComponentName admin = component(c);
        try {
            for (String r : SAFE_RESTRICTIONS) {
                dpm.clearUserRestriction(admin, r);
            }
            dpm.clearPackagePersistentPreferredActivities(admin, c.getPackageName());
            try {
                dpm.setKeyguardDisabled(admin, false);
                dpm.setApplicationHidden(admin, "com.android.stk", false);
            } catch (RuntimeException ignored) {}
            dpm.clearDeviceOwnerApp(c.getPackageName());
            return true;
        } catch (RuntimeException e) {
            Log.e(TAG, "Could not release Device Owner", e);
            return false;
        }
    }
}
