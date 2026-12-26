package com.sarthak.modelstash.account;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.sarthak.modelstash.data.AppDatabase;
import com.sarthak.modelstash.data.ModelKit;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * One automatic backup run, scheduled by BackupScheduler after the list changes.
 *
 * 1. Nothing to do unless someone is signed in, their email is confirmed and
 *    they've answered the restore offer on this phone.
 * 2. Builds the CSV of every kit. Same SHA-256 as the last backup this phone
 *    made: done, without touching the network.
 * 3. Otherwise reads the backup document and lets BackupDecision choose:
 *    upload, nothing (already identical), or pause and let the Account screen
 *    ask the user (another phone saved a newer backup / this list is empty).
 *
 * Network trouble = retry later (WorkManager backs off); being refused by the
 * security rules = stop and show it on the Account screen.
 */
public class BackupWorker extends Worker {

    static final String KEY_FORCE = "force";
    private static final String TAG = "CloudBackup";
    private static final int MAX_ATTEMPTS = 6;
    /** Runs never overlap, even when an automatic and a "use this phone's list" run meet. */
    private static final Object LOCK = new Object();

    public BackupWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    static Data input(boolean force) {
        return new Data.Builder().putBoolean(KEY_FORCE, force).build();
    }

    @NonNull
    @Override
    public Result doWork() {
        synchronized (LOCK) {
            return runOnce();
        }
    }

    private Result runOnce() {
        Context context = getApplicationContext();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || !user.isEmailVerified()) {
            return Result.success();
        }
        BackupPrefs prefs = BackupPrefs.forUser(context, user.getUid());
        if (!prefs.restoreDecided()) {
            return Result.success(); // the restore offer comes first
        }
        boolean force = getInputData().getBoolean(KEY_FORCE, false);

        List<ModelKit> kits = AppDatabase.get(context).modelDao().getAllNow();
        String csv = BackupCsv.write(kits);
        String hash = BackupCsv.sha256(csv);
        if (!force && hash.equals(prefs.lastHash()) && BackupPrefs.STATE_OK.equals(prefs.state())) {
            return Result.success(); // unchanged since the last backup
        }

        try {
            return backUp(context, user, prefs, csv, hash, kits.size(), force, true);
        } catch (BackupCsv.TooLargeException e) {
            Log.w(TAG, "List too large for one document", e);
            prefs.setState(BackupPrefs.STATE_TOO_LARGE);
            return Result.failure();
        } catch (Exception e) {
            FirebaseFirestoreException.Code code = firestoreCode(e);
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                    || code == FirebaseFirestoreException.Code.UNAUTHENTICATED
                    || code == FirebaseFirestoreException.Code.INVALID_ARGUMENT) {
                Log.w(TAG, "Backup refused: " + code, e);
                prefs.setState(BackupPrefs.STATE_FAILED);
                return Result.failure();
            }
            Log.w(TAG, "Backup failed, will retry", e);
            if (getRunAttemptCount() + 1 >= MAX_ATTEMPTS) {
                prefs.setState(BackupPrefs.STATE_FAILED);
                return Result.failure();
            }
            return Result.retry();
        }
    }

    private Result backUp(Context context, FirebaseUser user, BackupPrefs prefs, String csv, String hash,
                          int count, boolean force, boolean mayRefreshToken) throws Exception {
        try {
            CloudBackup.Backup remote = CloudBackup.fetch(user.getUid());
            BackupDecision.Action action = BackupDecision.decide(
                    hash, count, remote.toRemote(), prefs.deviceId(), prefs.lastSyncedAt(), force);
            switch (action) {
                case SKIP_UNCHANGED:
                    prefs.markSynced(hash, remote.updatedAt, count);
                    return Result.success();
                case PAUSE_OTHER_PHONE:
                    prefs.setPausedOtherPhone(remote.deviceName, remote.updatedAt);
                    return Result.success();
                case PAUSE_EMPTY:
                    prefs.setState(BackupPrefs.STATE_PAUSED_EMPTY);
                    return Result.success();
                case UPLOAD:
                default:
                    long at = CloudBackup.upload(context, user.getUid(), prefs.deviceId(), csv, hash, count);
                    prefs.markSynced(hash, at, count);
                    return Result.success();
            }
        } catch (Exception e) {
            // Just confirmed the email? The sign-in token still says "not confirmed" until it's
            // refreshed, and the security rules refuse it. Refresh once and try again.
            if (mayRefreshToken && firestoreCode(e) == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                Tasks.await(user.getIdToken(true), 30, TimeUnit.SECONDS);
                return backUp(context, user, prefs, csv, hash, count, force, false);
            }
            throw e;
        }
    }

    /** The Firestore error code inside Tasks.await's wrapper, or null. */
    static FirebaseFirestoreException.Code firestoreCode(Throwable e) {
        Throwable t = e;
        while (t != null) {
            if (t instanceof FirebaseFirestoreException) {
                return ((FirebaseFirestoreException) t).getCode();
            }
            t = t.getCause(); // Tasks.await wraps it in an ExecutionException
        }
        return null;
    }
}
