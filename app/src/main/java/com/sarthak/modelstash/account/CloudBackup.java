package com.sarthak.modelstash.account;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.core.content.pm.PackageInfoCompat;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * The user's backup document in Firestore: backups/{user id}, one per account.
 *
 * Fields (the security rules in firebase/firestore.rules check every one):
 *   format      "model-stash-csv-1"
 *   csv         the list as CSV text            (or, for big lists:)
 *   csvGzip     the same CSV gzip-compressed    (exactly one of the two)
 *   kitCount    how many kits
 *   hash        SHA-256 of the CSV text (64 hex characters)
 *   deviceId    the random id of the install that wrote it (BackupPrefs)
 *   deviceName  e.g. "Google Pixel 9a", shown in the restore offer
 *   appVersion  versionCode of the app that wrote it
 *   updatedAt   server time of the write
 *
 * Every method blocks until Firestore answers, so call them off the main
 * thread (BackupWorker, or the Account screen's background executor).
 * Reads always go to the server, never to Firestore's on-phone cache: a
 * backup decision must not be made on stale data.
 */
public final class CloudBackup {

    static final String COLLECTION = "backups";
    private static final long TIMEOUT_SECONDS = 45;

    /** The backup document as read. */
    public static final class Backup {
        public final boolean exists;
        @Nullable
        public final String hash;
        @Nullable
        public final String deviceId;
        @Nullable
        public final String deviceName;
        /** Server time of the last write, ms since 1970 (0 when there's no backup). */
        public final long updatedAt;
        public final int kitCount;
        @Nullable
        private final String plain;
        @Nullable
        private final byte[] gzipped;

        Backup(boolean exists, @Nullable String hash, @Nullable String deviceId, @Nullable String deviceName,
               long updatedAt, int kitCount, @Nullable String plain, @Nullable byte[] gzipped) {
            this.exists = exists;
            this.hash = hash;
            this.deviceId = deviceId;
            this.deviceName = deviceName;
            this.updatedAt = updatedAt;
            this.kitCount = kitCount;
            this.plain = plain;
            this.gzipped = gzipped;
        }

        /** The CSV text it holds. */
        public String csv() throws IOException {
            return BackupCsv.decode(plain, gzipped);
        }

        BackupDecision.Remote toRemote() {
            return exists
                    ? new BackupDecision.Remote(true, hash, deviceId, updatedAt, kitCount)
                    : BackupDecision.Remote.none();
        }
    }

    private CloudBackup() {
    }

    private static DocumentReference doc(String uid) {
        return FirebaseFirestore.getInstance().collection(COLLECTION).document(uid);
    }

    /** Reads the backup (exists = false when there is none). */
    @WorkerThread
    public static Backup fetch(String uid) throws Exception {
        DocumentSnapshot snap = Tasks.await(doc(uid).get(Source.SERVER), TIMEOUT_SECONDS, TimeUnit.SECONDS);
        if (!snap.exists()) {
            return new Backup(false, null, null, null, 0, 0, null, null);
        }
        Long count = snap.getLong("kitCount");
        Timestamp at = snap.getTimestamp("updatedAt");
        Blob packed = snap.getBlob("csvGzip");
        return new Backup(true,
                snap.getString("hash"),
                snap.getString("deviceId"),
                snap.getString("deviceName"),
                at != null ? at.toDate().getTime() : 0,
                count != null ? count.intValue() : 0,
                snap.getString("csv"),
                packed != null ? packed.toBytes() : null);
    }

    /**
     * Replaces the backup with this list.
     *
     * @return the server time of the write (read back, so the next run can tell
     * whether another phone wrote after this one)
     */
    @WorkerThread
    public static long upload(Context context, String uid, String deviceId, String csv, String hash, int kitCount)
            throws Exception {
        BackupCsv.Payload payload = BackupCsv.encode(csv); // TooLargeException when it can't fit
        Map<String, Object> data = new HashMap<>();
        data.put("format", BackupCsv.FORMAT);
        if (payload.plain != null) {
            data.put("csv", payload.plain);
        } else {
            data.put("csvGzip", Blob.fromBytes(payload.gzipped));
        }
        data.put("kitCount", kitCount);
        data.put("hash", hash);
        data.put("deviceId", deviceId);
        data.put("deviceName", deviceName());
        data.put("appVersion", appVersion(context));
        data.put("updatedAt", FieldValue.serverTimestamp());

        DocumentReference ref = doc(uid);
        Tasks.await(ref.set(data), TIMEOUT_SECONDS, TimeUnit.SECONDS); // a whole replace, never a merge
        DocumentSnapshot written = Tasks.await(ref.get(Source.SERVER), TIMEOUT_SECONDS, TimeUnit.SECONDS);
        Timestamp at = written.getTimestamp("updatedAt");
        return at != null ? at.toDate().getTime() : System.currentTimeMillis();
    }

    /** Deletes the backup (for "Delete account"). Nothing happens when there is none. */
    @WorkerThread
    public static void delete(String uid) throws Exception {
        Tasks.await(doc(uid).delete(), TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    /** "Google Pixel 9a": shown in the restore offer so you know which phone made the backup. */
    static String deviceName() {
        String maker = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.trim();
        String model = Build.MODEL == null ? "" : Build.MODEL.trim();
        String name;
        if (maker.isEmpty() || model.toLowerCase(Locale.ROOT).startsWith(maker.toLowerCase(Locale.ROOT))) {
            name = model;
        } else {
            name = Character.toUpperCase(maker.charAt(0)) + maker.substring(1) + " " + model;
        }
        name = name.trim();
        if (name.isEmpty()) {
            name = "Android phone";
        }
        return name.length() > 100 ? name.substring(0, 100) : name;
    }

    private static long appVersion(Context context) {
        try {
            return PackageInfoCompat.getLongVersionCode(
                    context.getPackageManager().getPackageInfo(context.getPackageName(), 0));
        } catch (PackageManager.NameNotFoundException e) {
            return 0;
        }
    }
}
