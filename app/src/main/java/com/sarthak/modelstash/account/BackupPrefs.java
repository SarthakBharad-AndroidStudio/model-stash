package com.sarthak.modelstash.account;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.UUID;

/**
 * What this phone remembers about the online backup, in its own preferences file
 * (cloud_backup.xml). The file is excluded from Android's own backup and phone
 * transfer (see res/xml/backup_rules.xml and data_extraction_rules.xml), so a new
 * phone or a reinstall starts fresh: a new device id, and the restore offer
 * shows again.
 *
 * Everything except the device id belongs to one account: signing in with a
 * different account (or signing out) starts over.
 */
public final class BackupPrefs {

    /** Also the name excluded in the backup rules: keep them in step. */
    public static final String FILE = "cloud_backup";

    public static final String STATE_OK = "ok";
    public static final String STATE_PAUSED_OTHER_PHONE = "paused_other_phone";
    public static final String STATE_PAUSED_EMPTY = "paused_empty";
    public static final String STATE_TOO_LARGE = "too_large";
    public static final String STATE_FAILED = "failed";

    private static final String KEY_DEVICE_ID = "device_id";
    private static final String KEY_UID = "uid";
    private static final String KEY_RESTORE_DECIDED = "restore_decided";
    private static final String KEY_LAST_HASH = "last_hash";
    private static final String KEY_LAST_SYNCED_AT = "last_synced_at";
    private static final String KEY_LAST_BACKUP_AT = "last_backup_at";
    private static final String KEY_LAST_COUNT = "last_count";
    private static final String KEY_STATE = "state";
    private static final String KEY_OTHER_DEVICE = "other_device";
    private static final String KEY_OTHER_AT = "other_at";

    private final SharedPreferences prefs;

    private BackupPrefs(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    /** The preferences for this account; anything left from another account is cleared first. */
    public static BackupPrefs forUser(Context context, @NonNull String uid) {
        SharedPreferences prefs = file(context);
        if (!uid.equals(prefs.getString(KEY_UID, null))) {
            String deviceId = deviceId(prefs);
            prefs.edit().clear().putString(KEY_DEVICE_ID, deviceId).putString(KEY_UID, uid).commit();
        }
        return new BackupPrefs(prefs);
    }

    /** After signing out: forget the account, keep the device id. */
    public static void clearAccount(Context context) {
        SharedPreferences prefs = file(context);
        String deviceId = deviceId(prefs);
        prefs.edit().clear().putString(KEY_DEVICE_ID, deviceId).commit();
    }

    /** Listen for changes (the Account screen refreshes its status line). */
    public static SharedPreferences file(Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** A random id for this install, made once. Tells "this phone" apart from others in the backup. */
    public String deviceId() {
        return deviceId(prefs);
    }

    private static synchronized String deviceId(SharedPreferences prefs) {
        String id = prefs.getString(KEY_DEVICE_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_DEVICE_ID, id).commit();
        }
        return id;
    }

    /**
     * True once the user has answered the restore offer on this phone (or there was
     * no backup to restore). Automatic backup only runs after that, so a new phone
     * never overwrites the backup before the user could restore it.
     */
    public boolean restoreDecided() {
        return prefs.getBoolean(KEY_RESTORE_DECIDED, false);
    }

    public void setRestoreDecided() {
        prefs.edit().putBoolean(KEY_RESTORE_DECIDED, true).apply();
    }

    /** SHA-256 of the list this phone last saved or restored, or null. */
    @Nullable
    public String lastHash() {
        return prefs.getString(KEY_LAST_HASH, null);
    }

    /** Server time of the backup this phone last saved or restored (0 = never). */
    public long lastSyncedAt() {
        return prefs.getLong(KEY_LAST_SYNCED_AT, 0);
    }

    /** When this phone last confirmed the backup is up to date, phone time (0 = never). */
    public long lastBackupAt() {
        return prefs.getLong(KEY_LAST_BACKUP_AT, 0);
    }

    public int lastCount() {
        return prefs.getInt(KEY_LAST_COUNT, 0);
    }

    public String state() {
        return prefs.getString(KEY_STATE, STATE_OK);
    }

    /** For STATE_PAUSED_OTHER_PHONE: the phone that saved the newer backup, and when. */
    @Nullable
    public String otherDevice() {
        return prefs.getString(KEY_OTHER_DEVICE, null);
    }

    public long otherAt() {
        return prefs.getLong(KEY_OTHER_AT, 0);
    }

    /** The backup now holds exactly this phone's list. */
    public void markSynced(String hash, long serverTime, int count) {
        prefs.edit()
                .putString(KEY_LAST_HASH, hash)
                .putLong(KEY_LAST_SYNCED_AT, serverTime)
                .putLong(KEY_LAST_BACKUP_AT, System.currentTimeMillis())
                .putInt(KEY_LAST_COUNT, count)
                .putString(KEY_STATE, STATE_OK)
                .remove(KEY_OTHER_DEVICE)
                .remove(KEY_OTHER_AT)
                .apply();
    }

    /** A restore brought the backup's kits in; this phone's list may still differ (merge). */
    public void markRestored(long serverTime) {
        prefs.edit()
                .putLong(KEY_LAST_SYNCED_AT, serverTime)
                .remove(KEY_LAST_HASH) // the merged list is compared afresh on the next run
                .putString(KEY_STATE, STATE_OK)
                .remove(KEY_OTHER_DEVICE)
                .remove(KEY_OTHER_AT)
                .putBoolean(KEY_RESTORE_DECIDED, true)
                .apply();
    }

    public void setPausedOtherPhone(@Nullable String deviceName, long at) {
        prefs.edit()
                .putString(KEY_STATE, STATE_PAUSED_OTHER_PHONE)
                .putString(KEY_OTHER_DEVICE, deviceName)
                .putLong(KEY_OTHER_AT, at)
                .apply();
    }

    public void setState(String state) {
        prefs.edit().putString(KEY_STATE, state).apply();
    }
}
