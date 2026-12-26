package com.sarthak.modelstash.account;

/**
 * Decides what an automatic backup run does, from what's on the phone and what's
 * in the online backup. Kept apart from Firestore so the rules can be unit-tested.
 *
 * The two safety rules:
 * 1. Never replace a backup another phone made after this phone last saved or
 *    restored one. Otherwise using two phones would quietly lose kits.
 * 2. Never replace a backup that has kits with an empty list (e.g. a fresh
 *    install where the user hasn't restored yet).
 * In both cases backup pauses and the Account screen asks the user.
 * "Use this phone's list" on that screen sets force, which skips both rules.
 *
 * Plain Java (no Android classes), so it can be unit-tested on your PC.
 */
public final class BackupDecision {

    public enum Action {
        /** The backup already holds exactly this list. */
        SKIP_UNCHANGED,
        /** Save this phone's list. */
        UPLOAD,
        /** Another phone saved a newer backup: ask the user. */
        PAUSE_OTHER_PHONE,
        /** This phone's list is empty and the backup isn't: ask the user. */
        PAUSE_EMPTY
    }

    /** The online backup as last read. exists = false when there is none yet. */
    public static final class Remote {
        public final boolean exists;
        public final String hash;
        public final String deviceId;
        /** Server time of the last write, in milliseconds since 1970. */
        public final long updatedAt;
        public final int kitCount;

        public Remote(boolean exists, String hash, String deviceId, long updatedAt, int kitCount) {
            this.exists = exists;
            this.hash = hash;
            this.deviceId = deviceId;
            this.updatedAt = updatedAt;
            this.kitCount = kitCount;
        }

        public static Remote none() {
            return new Remote(false, null, null, 0, 0);
        }
    }

    private BackupDecision() {
    }

    /**
     * @param localHash       BackupCsv.sha256 of this phone's list
     * @param localCount      kits on this phone
     * @param thisDevice      this install's device id (BackupPrefs)
     * @param lastSyncedAt    server time of the backup this phone last wrote or restored (0 = never)
     * @param force           the user chose "use this phone's list"
     */
    public static Action decide(String localHash, int localCount, Remote remote, String thisDevice,
                                long lastSyncedAt, boolean force) {
        if (!remote.exists) {
            return Action.UPLOAD;
        }
        if (localHash.equals(remote.hash)) {
            return Action.SKIP_UNCHANGED;
        }
        if (force) {
            return Action.UPLOAD;
        }
        boolean otherPhone = remote.deviceId == null || !remote.deviceId.equals(thisDevice);
        if (otherPhone && remote.updatedAt > lastSyncedAt) {
            return Action.PAUSE_OTHER_PHONE;
        }
        if (localCount == 0 && remote.kitCount > 0) {
            return Action.PAUSE_EMPTY;
        }
        return Action.UPLOAD;
    }
}
