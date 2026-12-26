package com.sarthak.modelstash.account;

import android.content.Context;

import androidx.annotation.WorkerThread;

import com.sarthak.modelstash.data.AppDatabase;
import com.sarthak.modelstash.data.ModelDao;
import com.sarthak.modelstash.data.ModelKit;
import com.sarthak.modelstash.util.CsvImport;

import java.util.List;

/**
 * Brings the kits of an online backup onto this phone, the same way a CSV import
 * does: kits that are already here (DuplicateFinder's rules) are skipped, so
 * restoring twice adds nothing, and nothing on the phone is deleted or changed.
 */
public final class BackupRestore {

    /** How many kits came in and how many were already on the phone. */
    public static final class Result {
        public final int added;
        public final int skipped;

        Result(int added, int skipped) {
            this.added = added;
            this.skipped = skipped;
        }
    }

    private BackupRestore() {
    }

    @WorkerThread
    public static Result restore(Context context, CloudBackup.Backup backup) throws Exception {
        List<ModelKit> parsed = BackupCsv.read(backup.csv());
        ModelDao dao = AppDatabase.get(context).modelDao();
        List<ModelKit> fresh = CsvImport.withoutDuplicates(parsed, dao.getAllNow());
        if (!fresh.isEmpty()) {
            long now = System.currentTimeMillis();
            for (int i = 0; i < fresh.size(); i++) {
                if (fresh.get(i).createdAt <= 0) {
                    fresh.get(i).createdAt = now - (fresh.size() - 1 - i) * 1000L; // keep the backup's order
                }
            }
            dao.insertAll(fresh); // every list on screen updates itself
        }
        return new Result(fresh.size(), parsed.size() - fresh.size());
    }
}
