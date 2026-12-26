package com.sarthak.modelstash.account;

import android.app.Application;
import android.content.Context;

import androidx.annotation.MainThread;
import androidx.lifecycle.LiveData;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.sarthak.modelstash.data.ModelRepository;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * When the online backup runs.
 *
 * - After any change to the list: ~20 seconds later, so a burst of edits (an
 *   import, a multi-select) becomes one upload. Each change restarts the wait.
 * - Right away: after signing in, after a restore, and when the user picks
 *   "Use this phone's list" (force).
 *
 * Both need a network connection; without one, WorkManager waits and runs the
 * backup as soon as there is one, even if the app has been closed meanwhile.
 */
public final class BackupScheduler {

    /** On every backup run, for the Account screen's "Backing up…". */
    public static final String TAG = "cloud-backup";
    private static final String WORK_AUTO = "cloud-backup-auto";
    private static final String WORK_NOW = "cloud-backup-now";
    private static final long DELAY_SECONDS = 20;

    private BackupScheduler() {
    }

    /**
     * Starts watching the kit list for changes (owned and wishlist). Called once
     * from ModelStashApp. Room re-emits these lists after every write, whichever
     * screen made it; the first emission at app start only checks the hash.
     */
    @MainThread
    public static void watchLocalChanges(Application app) {
        ModelRepository repository = ModelRepository.get(app);
        repository.getAll().observeForever(kits -> requestSoon(app));
        repository.getWishlist().observeForever(kits -> requestSoon(app));
    }

    /** Someone is signed in, confirmed and has answered the restore offer on this phone. */
    public static boolean canBackUp(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null && user.isEmailVerified()
                && BackupPrefs.forUser(context, user.getUid()).restoreDecided();
    }

    /** A change happened: back up in ~20 s (restarting the wait if one is pending). */
    public static void requestSoon(Context context) {
        if (!canBackUp(context)) {
            return;
        }
        WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_AUTO, ExistingWorkPolicy.REPLACE, request(DELAY_SECONDS, false));
    }

    /**
     * Back up now. force = "Use this phone's list": replaces the backup even if
     * another phone saved a newer one, or this list is empty.
     */
    public static void requestNow(Context context, boolean force) {
        if (!canBackUp(context)) {
            return;
        }
        WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NOW, force ? ExistingWorkPolicy.REPLACE : ExistingWorkPolicy.KEEP, request(0, force));
    }

    /** Signing out: nothing pending may run for an account that's gone. */
    public static void cancelAll(Context context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG);
    }

    public static LiveData<List<WorkInfo>> status(Context context) {
        return WorkManager.getInstance(context).getWorkInfosByTagLiveData(TAG);
    }

    private static OneTimeWorkRequest request(long delaySeconds, boolean force) {
        return new OneTimeWorkRequest.Builder(BackupWorker.class)
                .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .setInputData(BackupWorker.input(force))
                .addTag(TAG)
                .build();
    }
}
