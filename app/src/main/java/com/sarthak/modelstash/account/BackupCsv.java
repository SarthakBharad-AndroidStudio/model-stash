package com.sarthak.modelstash.account;

import com.sarthak.modelstash.data.ModelKit;
import com.sarthak.modelstash.util.CsvExport;
import com.sarthak.modelstash.util.CsvImport;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The online backup's content: the whole kit list as one CSV text, in the same
 * format as Import &amp; export (CsvExport / CsvImport), so a backup is exactly
 * what an exported file would be.
 *
 * Two differences from a file you export yourself:
 * - the labels are fixed English words ("Stash", "On the bench" ...) instead of
 *   the phone's language, so a backup restores correctly on any phone;
 * - the kits are always in the same order, so the same list always gives the
 *   same text and the same SHA-256. That's how the app knows nothing changed
 *   and skips the upload.
 *
 * Firestore documents are capped at 1 MiB. Up to PLAIN_LIMIT bytes the CSV is
 * stored as readable text; above it, gzip-compressed (a CSV shrinks to roughly
 * a fifth), which still fits tens of thousands of kits.
 *
 * Plain Java (no Android classes), so it can be unit-tested on your PC.
 */
public final class BackupCsv {

    /** Stored in every backup document, so a later app version knows what it is reading. */
    public static final String FORMAT = "model-stash-csv-1";

    /** Build stages in BuildStatus order, as CsvImport understands them in any language. */
    static final String[] STATUS_LABELS = {"Unbuilt", "On the bench", "Completed"};
    static final String LIST_STASH = "Stash";
    static final String LIST_WISHLIST = "Wishlist";

    /** Above this many bytes of UTF-8, the CSV is stored compressed. */
    public static final int PLAIN_LIMIT = 900_000;
    /** The most a document field may hold here; Firestore's limit for the whole document is 1 MiB. */
    public static final int FIELD_LIMIT = 1_000_000;
    /** A restored backup larger than this when unpacked isn't one of ours. */
    private static final int MAX_UNPACKED = 50 * 1024 * 1024;

    /** The list is too big even compressed. */
    public static final class TooLargeException extends Exception {
        TooLargeException(String message) {
            super(message);
        }
    }

    /** What goes into the document: exactly one of the two is set. */
    public static final class Payload {
        /** The CSV as text, or null when it's compressed. */
        public final String plain;
        /** The CSV gzip-compressed, or null when it's plain. */
        public final byte[] gzipped;

        Payload(String plain, byte[] gzipped) {
            this.plain = plain;
            this.gzipped = gzipped;
        }
    }

    private BackupCsv() {
    }

    /** The backup text for a list of kits (owned and wishlist). The list itself isn't changed. */
    public static String write(List<ModelKit> kits) {
        List<ModelKit> sorted = new ArrayList<>(kits);
        Collections.sort(sorted, (a, b) -> {
            if (a.wishlist != b.wishlist) {
                return a.wishlist ? 1 : -1; // stash first, like an export
            }
            int byName = a.name.compareToIgnoreCase(b.name);
            if (byName != 0) {
                return byName;
            }
            int exact = a.name.compareTo(b.name);
            if (exact != 0) {
                return exact;
            }
            return Long.compare(a.createdAt, b.createdAt); // same name twice: oldest first
        });
        return CsvExport.write(sorted, STATUS_LABELS, LIST_STASH, LIST_WISHLIST);
    }

    /** The kits in a backup text. Rows without a "list" column would go to the stash. */
    public static List<ModelKit> read(String csv) {
        return CsvImport.parse(csv, false, STATUS_LABELS);
    }

    /** Lower-case hex SHA-256 of the UTF-8 text: 64 characters. */
    public static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(64);
            for (byte b : digest) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every Java runtime", e);
        }
    }

    /** Plain text when it's small enough, otherwise compressed. */
    public static Payload encode(String csv) throws TooLargeException {
        byte[] utf8 = csv.getBytes(StandardCharsets.UTF_8);
        if (utf8.length <= PLAIN_LIMIT) {
            return new Payload(csv, null);
        }
        byte[] packed = gzip(utf8);
        if (packed.length > FIELD_LIMIT) {
            throw new TooLargeException("Backup is " + packed.length + " bytes even compressed");
        }
        return new Payload(null, packed);
    }

    /** The CSV text back from a document's fields (one of them is null). */
    public static String decode(String plain, byte[] gzipped) throws IOException {
        if (plain != null) {
            return plain;
        }
        if (gzipped == null) {
            throw new IOException("The backup holds no list");
        }
        return gunzip(gzipped);
    }

    static byte[] gzip(byte[] data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(1024, data.length / 4));
        try (GZIPOutputStream zip = new GZIPOutputStream(out)) {
            zip.write(data);
        } catch (IOException e) {
            throw new IllegalStateException("In-memory gzip can't fail", e);
        }
        return out.toByteArray();
    }

    static String gunzip(byte[] data) throws IOException {
        try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(data))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(data.length * 5);
            byte[] buffer = new byte[16 * 1024];
            int read;
            int total = 0;
            while ((read = in.read(buffer)) != -1) {
                total += read;
                if (total > MAX_UNPACKED) {
                    throw new IOException("Backup too large when unpacked");
                }
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
