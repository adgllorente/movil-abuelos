package org.abueloos.os;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Local persistent state for the elder's phone, synchronized with Supabase & the iOS AbueloOS Familia app.
 * Pre-loaded with sensible defaults so the phone works 100% offline out of the box.
 */
public final class AbueloStore {
    private static final String PREFS = "abuelo_os_v2";

    public static final class ContactItem {
        public final String id;
        public final String name;
        public final String relation;
        public final String phone;
        public final String photoPath;
        public final int colorHex;
        public final boolean speedDial;
        public final boolean autoAnswer;

        public ContactItem(String id, String name, String relation, String phone,
                           String photoPath, int colorHex, boolean speedDial, boolean autoAnswer) {
            this.id = id;
            this.name = name;
            this.relation = relation;
            this.phone = phone;
            this.photoPath = photoPath;
            this.colorHex = colorHex;
            this.speedDial = speedDial;
            this.autoAnswer = autoAnswer;
        }

        public String initials() {
            String trimmed = name == null ? "?" : name.trim();
            if (trimmed.isEmpty()) return "?";
            String[] parts = trimmed.split("\\s+");
            if (parts.length >= 2) {
                return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
            }
            return trimmed.substring(0, Math.min(2, trimmed.length())).toUpperCase();
        }
    }

    public static final class ReminderItem {
        public final String id;
        public final String timeHm;      // "15:00"
        public final String title;       // "Pastilla de la tensión"
        public final String boxPhotoPath;// Optional real photo of pharmacy box
        public final String voicePath;   // Optional real voice audio recorded by daughter/grandson
        public final boolean fastingAlert; // "Analítica en ayunas - no desayunar"
        public final String confirmedDate; // "2026-12-07" if already confirmed today
        /** "" = every day; "YYYY-MM-DD" = only that day (fasting lab alerts). */
        public final String dateIso;
        /** KIND_MEDICATION (medicine / fasting reminder) or KIND_ALARM (wake-up alarm). */
        public final String kind;
        /** "family" (AbueloOS Familia) or "elder" (set by her on this phone). */
        public final String createdBy;
        /** family_voice_audio_url: a recording played after the alarm greeting ("" = none). */
        public final String voiceUrl;

        public ReminderItem(String id, String timeHm, String title, String boxPhotoPath,
                            String voicePath, boolean fastingAlert, String confirmedDate) {
            this(id, timeHm, title, boxPhotoPath, voicePath, fastingAlert, confirmedDate, "");
        }

        public ReminderItem(String id, String timeHm, String title, String boxPhotoPath,
                            String voicePath, boolean fastingAlert, String confirmedDate,
                            String dateIso) {
            this(id, timeHm, title, boxPhotoPath, voicePath, fastingAlert, confirmedDate, dateIso,
                    KIND_MEDICATION, "family", "");
        }

        public ReminderItem(String id, String timeHm, String title, String boxPhotoPath,
                            String voicePath, boolean fastingAlert, String confirmedDate,
                            String dateIso, String kind, String createdBy, String voiceUrl) {
            this.id = id;
            this.timeHm = timeHm;
            this.title = title;
            this.boxPhotoPath = boxPhotoPath;
            this.voicePath = voicePath;
            this.fastingAlert = fastingAlert;
            this.confirmedDate = confirmedDate;
            this.dateIso = dateIso == null ? "" : dateIso;
            this.kind = KIND_ALARM.equals(kind) ? KIND_ALARM : KIND_MEDICATION;
            this.createdBy = "elder".equals(createdBy) ? "elder" : "family";
            this.voiceUrl = voiceUrl == null ? "" : voiceUrl;
        }

        public boolean isOneDayOnly() {
            return !dateIso.isEmpty();
        }

        public boolean isAlarm() {
            return KIND_ALARM.equals(kind);
        }

        public boolean isSetByElder() {
            return "elder".equals(createdBy);
        }

        ReminderItem withConfirmedDate(String date) {
            return new ReminderItem(id, timeHm, title, boxPhotoPath, voicePath, fastingAlert, date, dateIso,
                    kind, createdBy, voiceUrl);
        }
    }

    public static final String KIND_MEDICATION = "medication";
    public static final String KIND_ALARM = "alarm";

    public static final class GeofenceZone {
        public final String name;
        public final String kind; // "church", "clinic", "home"
        public final double lat;
        public final double lon;
        public final float radiusMeters;

        public GeofenceZone(String name, String kind, double lat, double lon, float radiusMeters) {
            this.name = name;
            this.kind = kind;
            this.lat = lat;
            this.lon = lon;
            this.radiusMeters = radiusMeters;
        }
    }

    private AbueloStore() {}

    private static SharedPreferences prefs(Context c) {
        Context storage = c.isDeviceProtectedStorage() ? c : c.createDeviceProtectedStorageContext();
        return storage.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String elderName(Context c) {
        return prefs(c).getString("elder_name", "Abuelo");
    }

    public static void setElderProfile(Context c, String elderId, String name, String secretWord) {
        prefs(c).edit()
                .putString("elder_id", elderId)
                .putString("elder_name", name)
                .putString("secret_word", secretWord)
                .apply();
    }

    public static String elderId(Context c) {
        return prefs(c).getString("elder_id", "");
    }

    public static String secretFamilyWord(Context c) {
        return prefs(c).getString("secret_word", "");
    }

    public static boolean autoSpeakerOnCall(Context c) {
        return prefs(c).getBoolean("auto_speaker", true);
    }

    public static void setAutoSpeakerOnCall(Context c, boolean enabled) {
        prefs(c).edit().putBoolean("auto_speaker", enabled).apply();
    }

    public static boolean blockUnknownCallers(Context c) {
        if (System.currentTimeMillis() < prefs(c).getLong("doctor_window_until", 0L)) {
            return false; // Temporarily open for an expected call from the doctor or hospital
        }
        return prefs(c).getBoolean("block_unknown_callers", false);
    }

    public static void openDoctorWindowHours(Context c, int hours) {
        long until = System.currentTimeMillis() + hours * 3600_000L;
        prefs(c).edit().putLong("doctor_window_until", until).apply();
    }

    /** From AbueloOS Familia: "Bloquear desconocidos" and the doctor window end (0 = closed). */
    public static void setCallFirewall(Context c, boolean blockUnknown, long doctorWindowUntilMs) {
        prefs(c).edit()
                .putBoolean("block_unknown_callers", blockUnknown)
                .putLong("doctor_window_until", Math.max(0L, doctorWindowUntilMs))
                .apply();
    }

    public static boolean isTemporaryQuietActive(Context c) {
        return System.currentTimeMillis() < prefs(c).getLong("quiet_until_ms", 0L)
                || prefs(c).getBoolean("in_church_geofence", false);
    }

    public static void setTemporaryQuietMinutes(Context c, int minutes) {
        long until = minutes <= 0 ? 0L : (System.currentTimeMillis() + minutes * 60_000L);
        prefs(c).edit().putLong("quiet_until_ms", until).apply();
    }

    /** True while a family technician unlocked the phone via the 4-second clock hold (auto-relocks after timeout). */
    public static boolean isMaintenanceModeActive(Context c) {
        return System.currentTimeMillis() < prefs(c).getLong("maintenance_until_ms", 0L);
    }

    public static void setMaintenanceMinutes(Context c, int minutes) {
        long until = minutes <= 0 ? 0L : (System.currentTimeMillis() + minutes * 60_000L);
        prefs(c).edit().putLong("maintenance_until_ms", until).apply();
    }

    public static void setInChurchGeofence(Context c, boolean inside, String placeName) {
        prefs(c).edit()
                .putBoolean("in_church_geofence", inside)
                .putString("quiet_place_name", inside ? placeName : "")
                .apply();
    }

    /** Modular home screen: whether optional tiles (bank, radio, whatsapp) are shown for this elder. */
    public static boolean isTileEnabled(Context c, String key, boolean defaultVal) {
        return prefs(c).getBoolean("tile_" + key, defaultVal);
    }

    public static void setTileEnabled(Context c, String key, boolean enabled) {
        prefs(c).edit().putBoolean("tile_" + key, enabled).apply();
    }

    public static String supabaseUrl(Context c) {
        return prefs(c).getString("supabase_url", "");
    }

    public static String supabaseAnonKey(Context c) {
        return prefs(c).getString("supabase_anon_key", "");
    }

    public static void setSupabaseConfig(Context c, String url, String anonKey) {
        String u = url == null ? "" : url.trim();
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        prefs(c).edit()
                .putString("supabase_url", u)
                .putString("supabase_anon_key", anonKey == null ? "" : anonKey.trim())
                .apply();
    }

    /**
     * Whether the cloud has ever sent this elder's contacts. Until it has, an empty cloud list
     * means "nobody set them up yet" and the phone keeps its own; afterwards it means the
     * family removed them all.
     */
    public static boolean cloudContactsSeen(Context c, String elderId) {
        return prefs(c).getBoolean("cloud_contacts_seen_" + elderId, false);
    }

    public static void setCloudContactsSeen(Context c, String elderId) {
        prefs(c).edit().putBoolean("cloud_contacts_seen_" + elderId, true).apply();
    }

    /** Which row of public.elders this phone is. Written by CloudConfigReceiver (ADB). */
    public static void setElderId(Context c, String elderId) {
        prefs(c).edit().putString("elder_id", elderId == null ? "" : elderId.trim()).apply();
    }

    // ---- Rows created on the phone that the cloud has not accepted yet ----
    // Sync keeps them locally until their upload succeeds, so a pull never erases them.

    public static java.util.Set<String> pendingUploads(Context c, String table) {
        return new java.util.HashSet<>(prefs(c).getStringSet("pending_up_" + table,
                java.util.Collections.emptySet()));
    }

    public static void setPendingUpload(Context c, String table, String id, boolean pending) {
        java.util.Set<String> s = pendingUploads(c, table);
        if (pending ? s.add(id) : s.remove(id)) {
            prefs(c).edit().putStringSet("pending_up_" + table, s).apply();
        }
    }

    // ---- Medication alarms currently armed in AlarmManager (so removed ones can be cancelled) ----

    public static java.util.Set<String> armedAlarmIds(Context c) {
        return new java.util.HashSet<>(prefs(c).getStringSet("armed_alarm_ids",
                java.util.Collections.emptySet()));
    }

    public static void setAlarmArmed(Context c, String id, boolean armed) {
        java.util.Set<String> s = armedAlarmIds(c);
        if (armed ? s.add(id) : s.remove(id)) {
            prefs(c).edit().putStringSet("armed_alarm_ids", s).apply();
        }
    }

    public static long snoozedUntil(Context c, String reminderId) {
        return prefs(c).getLong("snooze_" + reminderId, 0L);
    }

    public static void setSnoozedUntil(Context c, String reminderId, long untilMs) {
        if (untilMs <= 0) {
            prefs(c).edit().remove("snooze_" + reminderId).apply();
        } else {
            prefs(c).edit().putLong("snooze_" + reminderId, untilMs).apply();
        }
    }

    public static void recordMorningActivity(Context c, String todayIso) {
        SharedPreferences p = prefs(c);
        if (!todayIso.equals(p.getString("last_morning_checkin", ""))) {
            p.edit().putString("last_morning_checkin", todayIso).apply();
        }
    }

    public static String lastMorningCheckin(Context c) {
        return prefs(c).getString("last_morning_checkin", "");
    }

    public static List<ContactItem> contacts(Context c) {
        String raw = prefs(c).getString("contacts_json", "");
        List<ContactItem> list = new ArrayList<>();
        if (!raw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    list.add(new ContactItem(
                            o.optString("id", String.valueOf(i)),
                            o.optString("name", "Familiar"),
                            o.optString("relation", "Familia"),
                            o.optString("phone", ""),
                            o.optString("photoPath", ""),
                            o.optInt("colorHex", 0xFF1D4ED8),
                            o.optBoolean("speedDial", i < 3),
                            o.optBoolean("autoAnswer", false)
                    ));
                }
            } catch (JSONException ignored) {}
        }
        if (list.isEmpty()) {
            list.add(new ContactItem("1", "Hijos", "Familia", "", "", 0xFF1D4ED8, true, false));
            list.add(new ContactItem("2", "Nietos", "Familia", "", "", 0xFF047857, true, false));
            list.add(new ContactItem("3", "Casa", "Familia", "", "", 0xFFB45309, true, false));
        }
        return list;
    }

    public static void saveContacts(Context c, List<ContactItem> items) {
        JSONArray arr = new JSONArray();
        for (ContactItem it : items) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", it.id);
                o.put("name", it.name);
                o.put("relation", it.relation);
                o.put("phone", it.phone);
                o.put("photoPath", it.photoPath);
                o.put("colorHex", it.colorHex);
                o.put("speedDial", it.speedDial);
                o.put("autoAnswer", it.autoAnswer);
                arr.put(o);
            } catch (JSONException ignored) {}
        }
        prefs(c).edit().putString("contacts_json", arr.toString()).apply();
    }

    /**
     * Adds a contact on the phone. The id is a UUID so the same
     * row can be upserted to elder_contacts; it stays marked as pending until the upload succeeds.
     */
    public static ContactItem addOrUpdateContact(Context c, String name, String phone, String relation) {
        List<ContactItem> cur = new ArrayList<>(contacts(c));
        // Remove empty placeholder slots if real contacts are added
        cur.removeIf(item -> item.phone.isEmpty() && item.name.startsWith("Familia "));
        int[] palette = {0xFF1D4ED8, 0xFF047857, 0xFFB45309, 0xFFBE123C, 0xFF6D28D9};
        int color = palette[cur.size() % palette.length];
        ContactItem item = new ContactItem(java.util.UUID.randomUUID().toString(),
                name, relation, phone, "", color, cur.size() < 3, false);
        cur.add(item);
        saveContacts(c, cur);
        setPendingUpload(c, "elder_contacts", item.id, true);
        return item;
    }

    public static ContactItem findContactByNumber(Context c, String number) {
        if (number == null || number.isEmpty()) return null;
        String clean = number.replaceAll("[^0-9]", "");
        if (clean.length() > 9) clean = clean.substring(clean.length() - 9);
        if (clean.isEmpty()) return null;
        for (ContactItem it : contacts(c)) {
            String p = it.phone.replaceAll("[^0-9]", "");
            if (p.length() > 9) p = p.substring(p.length() - 9);
            if (!p.isEmpty() && p.equals(clean)) return it;
        }
        return null;
    }

    public static List<ReminderItem> reminders(Context c) {
        String raw = prefs(c).getString("reminders_json", "");
        List<ReminderItem> list = new ArrayList<>();
        if (!raw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    list.add(new ReminderItem(
                            o.optString("id", String.valueOf(i)),
                            o.optString("timeHm", "15:00"),
                            o.optString("title", "Medicina"),
                            o.optString("boxPhotoPath", ""),
                            o.optString("voicePath", ""),
                            o.optBoolean("fastingAlert", false),
                            o.optString("confirmedDate", ""),
                            o.optString("dateIso", ""),
                            o.optString("kind", KIND_MEDICATION),
                            o.optString("createdBy", "family"),
                            o.optString("voiceUrl", "")
                    ));
                }
            } catch (JSONException ignored) {}
        }
        return list;
    }

    public static ReminderItem findReminder(Context c, String id) {
        if (id == null) return null;
        for (ReminderItem r : reminders(c)) {
            if (r.id.equals(id)) return r;
        }
        return null;
    }

    /** Saves the list and says whether it differs from what was stored. */
    public static boolean saveReminders(Context c, List<ReminderItem> items) {
        JSONArray arr = new JSONArray();
        for (ReminderItem it : items) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", it.id);
                o.put("timeHm", it.timeHm);
                o.put("title", it.title);
                o.put("boxPhotoPath", it.boxPhotoPath);
                o.put("voicePath", it.voicePath);
                o.put("fastingAlert", it.fastingAlert);
                o.put("confirmedDate", it.confirmedDate);
                o.put("dateIso", it.dateIso);
                o.put("kind", it.kind);
                o.put("createdBy", it.createdBy);
                o.put("voiceUrl", it.voiceUrl);
                arr.put(o);
            } catch (JSONException ignored) {}
        }
        String json = arr.toString();
        boolean changed = !json.equals(prefs(c).getString("reminders_json", ""));
        if (changed) prefs(c).edit().putString("reminders_json", json).apply();
        return changed;
    }

    /**
     * Adds a reminder on the phone. The id is a UUID so the same row
     * can be upserted to elder_reminders; it stays marked as pending until the upload succeeds.
     */
    public static ReminderItem addReminder(Context c, String timeHm, String title, boolean fasting) {
        List<ReminderItem> list = new ArrayList<>(reminders(c));
        ReminderItem item = new ReminderItem(
                java.util.UUID.randomUUID().toString(),
                timeHm, title, "", "", fasting, "");
        list.add(item);
        saveReminders(c, list);
        setPendingUpload(c, "elder_reminders", item.id, true);
        return item;
    }

    // ---- Wake-up alarms she sets herself (elders.allow_elder_alarms / max_elder_alarms) ----

    /** Whether the DESPERTADOR button shows on her home screen (default true, like the column). */
    public static boolean allowElderAlarms(Context c) {
        return prefs(c).getBoolean("allow_elder_alarms", true);
    }

    /** How many alarms she may set herself (1..5, default 2). */
    public static int maxElderAlarms(Context c) {
        return prefs(c).getInt("max_elder_alarms", 2);
    }

    public static void setElderAlarmSettings(Context c, boolean allow, int max) {
        prefs(c).edit()
                .putBoolean("allow_elder_alarms", allow)
                .putInt("max_elder_alarms", Math.max(1, Math.min(5, max)))
                .apply();
    }

    /** Wake-up alarms she set herself on this phone, by time. */
    public static List<ReminderItem> elderAlarms(Context c) {
        List<ReminderItem> list = new ArrayList<>();
        for (ReminderItem r : reminders(c)) if (r.isAlarm() && r.isSetByElder()) list.add(r);
        list.sort((a, b) -> a.timeHm.compareTo(b.timeHm));
        return list;
    }

    /**
     * Adds a daily wake-up alarm she set herself. Like addReminder, it waits as a pending upload
     * (kind = alarm, created_by = elder) until the cloud accepts it; it rings in any case.
     */
    public static ReminderItem addElderAlarm(Context c, String timeHm, String title) {
        List<ReminderItem> list = new ArrayList<>(reminders(c));
        ReminderItem item = new ReminderItem(java.util.UUID.randomUUID().toString(),
                timeHm, title, "", "", false, "", "", KIND_ALARM, "elder", "");
        list.add(item);
        saveReminders(c, list);
        setPendingUpload(c, "elder_reminders", item.id, true);
        return item;
    }

    /**
     * Removes a reminder from this phone. If the cloud already has it, it is switched off there
     * (active=false) on the next sync; until then a pull must not bring it back.
     */
    public static void removeReminder(Context c, String reminderId) {
        List<ReminderItem> list = new ArrayList<>(reminders(c));
        list.removeIf(r -> r.id.equals(reminderId));
        saveReminders(c, list);
        if (pendingUploads(c, "elder_reminders").contains(reminderId)) {
            setPendingUpload(c, "elder_reminders", reminderId, false); // never reached the cloud
        } else {
            setPendingUpload(c, PENDING_REMINDER_OFF, reminderId, true);
        }
    }

    /** Pending-upload "table" of reminders removed on the phone and still active in the cloud. */
    public static final String PENDING_REMINDER_OFF = "elder_reminders_off";

    public static void markReminderConfirmed(Context c, String reminderId, String todayIso) {
        List<ReminderItem> list = reminders(c);
        List<ReminderItem> updated = new ArrayList<>();
        for (ReminderItem r : list) {
            if (r.id.equals(reminderId)) {
                updated.add(r.withConfirmedDate(todayIso));
            } else {
                updated.add(r);
            }
        }
        saveReminders(c, updated);
    }

    public static List<GeofenceZone> geofences(Context c) {
        String raw = prefs(c).getString("geofences_json", "");
        List<GeofenceZone> list = new ArrayList<>();
        if (!raw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    list.add(new GeofenceZone(
                            o.optString("name", "Parroquia"),
                            o.optString("kind", "church"),
                            o.optDouble("lat", 0),
                            o.optDouble("lon", 0),
                            (float) o.optDouble("radius", 90.0)
                    ));
                }
            } catch (JSONException ignored) {}
        }
        return list;
    }

    public static void saveGeofences(Context c, List<GeofenceZone> zones) {
        JSONArray arr = new JSONArray();
        for (GeofenceZone z : zones) {
            try {
                JSONObject o = new JSONObject();
                o.put("name", z.name);
                o.put("kind", z.kind);
                o.put("lat", z.lat);
                o.put("lon", z.lon);
                o.put("radius", z.radiusMeters);
                arr.put(o);
            } catch (JSONException ignored) {}
        }
        prefs(c).edit().putString("geofences_json", arr.toString()).apply();
    }
}
