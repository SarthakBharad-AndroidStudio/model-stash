package com.sarthak.modelstash;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.sarthak.modelstash.account.BackupCsv;
import com.sarthak.modelstash.account.BackupDecision;
import com.sarthak.modelstash.account.BackupDecision.Action;
import com.sarthak.modelstash.account.BackupDecision.Remote;
import com.sarthak.modelstash.data.ModelKit;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The online backup's text format and its safety rules (account/BackupCsv, account/BackupDecision). */
public class CloudBackupTest {

    private static ModelKit kit(String name, boolean wishlist) {
        ModelKit k = new ModelKit();
        k.name = name;
        k.wishlist = wishlist;
        k.createdAt = LocalDate.of(2026, 3, 14).atStartOfDay(java.time.ZoneId.systemDefault())
                .toInstant().toEpochMilli();
        return k;
    }

    private static List<ModelKit> sampleList() {
        ModelKit spitfire = kit("Spitfire Mk.IXc", false);
        spitfire.brand = "Eduard";
        spitfire.scale = "1:48";
        spitfire.kitNumber = "82151";
        spitfire.priceCents = 2499L;
        spitfire.buildStatus = 2;
        spitfire.buildStarted = LocalDate.of(2026, 11, 1).toEpochDay();
        spitfire.buildFinished = LocalDate.of(2026, 11, 20).toEpochDay();
        spitfire.description = "Weathered, \"invasion stripes\", one decal re-done;\nsecond line";
        spitfire.sourceUrl = "https://www.scalemates.com/kits/eduard-82151";

        ModelKit tiger = kit("Tiger I Ausf. E (früh)", false);
        tiger.brand = "Tamiya";
        tiger.scale = "1:35";
        tiger.buildStatus = 1;
        tiger.buildStarted = LocalDate.of(2026, 12, 2).toEpochDay();

        ModelKit wanted = kit("Mosquito FB.VI", true);
        wanted.brand = "Tamiya";
        wanted.scale = "1:32";
        wanted.priceCents = 18900L;
        return new ArrayList<>(Arrays.asList(spitfire, tiger, wanted));
    }

    // ---- BackupCsv ----

    @Test
    public void roundTripKeepsEveryField() {
        List<ModelKit> original = sampleList();
        List<ModelKit> back = BackupCsv.read(BackupCsv.write(original));
        assertEquals(3, back.size());

        ModelKit spitfire = find(back, "Spitfire Mk.IXc");
        assertEquals("Eduard", spitfire.brand);
        assertEquals("1:48", spitfire.scale);
        assertEquals("82151", spitfire.kitNumber);
        assertEquals(Long.valueOf(2499), spitfire.priceCents);
        assertEquals(2, spitfire.buildStatus);
        assertEquals(Long.valueOf(LocalDate.of(2026, 11, 1).toEpochDay()), spitfire.buildStarted);
        assertEquals(Long.valueOf(LocalDate.of(2026, 11, 20).toEpochDay()), spitfire.buildFinished);
        assertEquals("Weathered, \"invasion stripes\", one decal re-done;\nsecond line", spitfire.description);
        assertEquals("https://www.scalemates.com/kits/eduard-82151", spitfire.sourceUrl);
        assertEquals(original.get(0).createdAt, spitfire.createdAt);
        assertFalse(spitfire.wishlist);

        ModelKit tiger = find(back, "Tiger I Ausf. E (früh)");
        assertEquals(1, tiger.buildStatus);
        assertNull(tiger.buildFinished);

        ModelKit mosquito = find(back, "Mosquito FB.VI");
        assertTrue(mosquito.wishlist);
        assertEquals(Long.valueOf(18900), mosquito.priceCents);
    }

    @Test
    public void sameListGivesSameTextWhateverTheOrder() {
        List<ModelKit> list = sampleList();
        String first = BackupCsv.write(list);
        List<ModelKit> shuffled = new ArrayList<>(list);
        Collections.shuffle(shuffled, new Random(7));
        assertEquals(first, BackupCsv.write(shuffled));
        assertEquals(BackupCsv.sha256(first), BackupCsv.sha256(BackupCsv.write(shuffled)));
    }

    @Test
    public void anyChangeChangesTheHash() {
        List<ModelKit> list = sampleList();
        String before = BackupCsv.sha256(BackupCsv.write(list));
        list.get(1).buildStatus = 2;
        assertNotEquals(before, BackupCsv.sha256(BackupCsv.write(list)));
    }

    @Test
    public void writesEnglishLabelsAndOwnedKitsFirst() {
        String csv = BackupCsv.write(sampleList());
        assertTrue(csv.contains("Completed"));
        assertTrue(csv.contains("On the bench"));
        assertTrue(csv.contains("Wishlist"));
        assertTrue(csv.indexOf("Spitfire") < csv.indexOf("Mosquito"));
        assertTrue(csv.indexOf("Tiger") < csv.indexOf("Mosquito"));
    }

    @Test
    public void hashIsSixtyFourHexCharacters() {
        String hash = BackupCsv.sha256("abc");
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hash);
    }

    @Test
    public void emptyListStillMakesAValidBackup() {
        String csv = BackupCsv.write(new ArrayList<>());
        assertTrue(BackupCsv.read(csv).isEmpty());
        assertEquals(64, BackupCsv.sha256(csv).length());
    }

    @Test
    public void smallListsStayReadableText() throws Exception {
        String csv = BackupCsv.write(sampleList());
        BackupCsv.Payload payload = BackupCsv.encode(csv);
        assertEquals(csv, payload.plain);
        assertNull(payload.gzipped);
        assertEquals(csv, BackupCsv.decode(payload.plain, payload.gzipped));
    }

    @Test
    public void bigListsAreCompressedAndComeBackTheSame() throws Exception {
        List<ModelKit> many = new ArrayList<>();
        for (int i = 0; i < 6000; i++) {
            ModelKit k = kit("Kit number " + i + " with a fairly long name", i % 5 == 0);
            k.brand = "Brand " + (i % 40);
            k.scale = "1:72";
            k.description = "Bought at the show, box a bit crushed, decals fine. Item " + i;
            k.sourceUrl = "https://www.scalemates.com/kits/" + i;
            many.add(k);
        }
        String csv = BackupCsv.write(many);
        assertTrue(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > BackupCsv.PLAIN_LIMIT);
        BackupCsv.Payload payload = BackupCsv.encode(csv);
        assertNull(payload.plain);
        assertNotNull(payload.gzipped);
        assertTrue(payload.gzipped.length < BackupCsv.FIELD_LIMIT);
        assertEquals(csv, BackupCsv.decode(null, payload.gzipped));
        assertEquals(6000, BackupCsv.read(BackupCsv.decode(null, payload.gzipped)).size());
    }

    @Test
    public void refusesWhatCannotFitEvenCompressed() {
        StringBuilder noise = new StringBuilder();
        Random random = new Random(1);
        while (noise.length() < 3_000_000) {
            noise.append((char) ('!' + random.nextInt(90)));
        }
        try {
            BackupCsv.encode(noise.toString());
            fail("expected TooLargeException");
        } catch (BackupCsv.TooLargeException expected) {
            // fine
        }
    }

    @Test(expected = java.io.IOException.class)
    public void aDocumentWithoutAListIsAnError() throws Exception {
        BackupCsv.decode(null, null);
    }

    // ---- BackupDecision ----

    private static final String ME = "device-me";
    private static final String OTHER = "device-other";

    @Test
    public void firstBackupUploads() {
        assertEquals(Action.UPLOAD, BackupDecision.decide("h1", 3, Remote.none(), ME, 0, false));
    }

    @Test
    public void identicalBackupIsSkipped() {
        Remote remote = new Remote(true, "h1", OTHER, 5000, 3);
        assertEquals(Action.SKIP_UNCHANGED, BackupDecision.decide("h1", 3, remote, ME, 0, false));
    }

    @Test
    public void ownOlderBackupIsReplaced() {
        Remote remote = new Remote(true, "old", ME, 5000, 3);
        assertEquals(Action.UPLOAD, BackupDecision.decide("new", 4, remote, ME, 5000, false));
    }

    @Test
    public void anotherPhonesNewerBackupPauses() {
        Remote remote = new Remote(true, "theirs", OTHER, 9000, 10);
        assertEquals(Action.PAUSE_OTHER_PHONE, BackupDecision.decide("mine", 4, remote, ME, 5000, false));
    }

    @Test
    public void anotherPhonesBackupWeAlreadyRestoredIsReplaced() {
        Remote remote = new Remote(true, "theirs", OTHER, 9000, 10);
        assertEquals(Action.UPLOAD, BackupDecision.decide("merged", 12, remote, ME, 9000, false));
    }

    @Test
    public void emptyPhoneNeverWipesABackup() {
        Remote remote = new Remote(true, "full", ME, 5000, 10);
        assertEquals(Action.PAUSE_EMPTY, BackupDecision.decide("empty", 0, remote, ME, 5000, false));
    }

    @Test
    public void emptyBackupMayBeReplacedByEmptyList() {
        Remote remote = new Remote(true, "other-empty", ME, 5000, 0);
        assertEquals(Action.UPLOAD, BackupDecision.decide("empty", 0, remote, ME, 5000, false));
    }

    @Test
    public void forceOverridesBothPauses() {
        Remote newer = new Remote(true, "theirs", OTHER, 9000, 10);
        assertEquals(Action.UPLOAD, BackupDecision.decide("mine", 0, newer, ME, 0, true));
    }

    @Test
    public void backupWithoutDeviceIdCountsAsAnotherPhone() {
        Remote remote = new Remote(true, "x", null, 9000, 1);
        assertEquals(Action.PAUSE_OTHER_PHONE, BackupDecision.decide("y", 1, remote, ME, 0, false));
    }

    private static ModelKit find(List<ModelKit> kits, String name) {
        for (ModelKit k : kits) {
            if (k.name.equals(name)) {
                return k;
            }
        }
        throw new AssertionError("missing " + name);
    }
}
