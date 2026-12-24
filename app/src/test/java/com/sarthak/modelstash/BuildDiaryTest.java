package com.sarthak.modelstash;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.sarthak.modelstash.data.ModelKit;
import com.sarthak.modelstash.util.BuildDiary;
import com.sarthak.modelstash.util.BuildDiary.State;
import com.sarthak.modelstash.util.BuildStatus;
import com.sarthak.modelstash.util.CsvExport;
import com.sarthak.modelstash.util.CsvImport;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class BuildDiaryTest {

    private static final LocalDate DEC_3 = LocalDate.of(2026, 12, 3);
    private static final LocalDate DEC_15 = LocalDate.of(2026, 12, 15);
    private static final long D3 = DEC_3.toEpochDay();
    private static final long D15 = DEC_15.toEpochDay();

    private static final State UNBUILT = new State(BuildStatus.UNBUILT, null, null);

    @Test
    public void startingRecordsTodayAndFinishingRecordsTheEnd() {
        State started = BuildDiary.moveTo(UNBUILT, BuildStatus.IN_BUILD, DEC_3);
        assertEquals(new State(BuildStatus.IN_BUILD, D3, null), started);
        State done = BuildDiary.moveTo(started, BuildStatus.COMPLETED, DEC_15);
        assertEquals(new State(BuildStatus.COMPLETED, D3, D15), done);
        assertEquals(Integer.valueOf(13), BuildDiary.days(done, DEC_15)); // both days count
    }

    @Test
    public void finishingAnUnbuiltKitStartsAndEndsItToday() {
        State done = BuildDiary.moveTo(UNBUILT, BuildStatus.COMPLETED, DEC_3);
        assertEquals(new State(BuildStatus.COMPLETED, D3, D3), done);
        assertEquals(Integer.valueOf(1), BuildDiary.days(done, DEC_3));
    }

    @Test
    public void goingBackClearsWhatNoLongerApplies() {
        State done = new State(BuildStatus.COMPLETED, D3, D15);
        assertEquals(new State(BuildStatus.IN_BUILD, D3, null),
                BuildDiary.moveTo(done, BuildStatus.IN_BUILD, DEC_15));
        assertEquals(UNBUILT, BuildDiary.moveTo(done, BuildStatus.UNBUILT, DEC_15));
    }

    @Test
    public void sameStageChangesNothing() {
        State bench = new State(BuildStatus.IN_BUILD, D3, null);
        assertSame(bench, BuildDiary.moveTo(bench, BuildStatus.IN_BUILD, DEC_15));
        State oldDone = new State(BuildStatus.COMPLETED, null, null); // from before the diary
        assertSame(oldDone, BuildDiary.moveTo(oldDone, BuildStatus.COMPLETED, DEC_15));
    }

    @Test
    public void kitsStartedBeforeTheDiaryDontGetAnInventedStart() {
        State oldBench = new State(BuildStatus.IN_BUILD, null, null);
        State done = BuildDiary.moveTo(oldBench, BuildStatus.COMPLETED, DEC_15);
        assertNull(done.started);
        assertEquals(Long.valueOf(D15), done.finished);
        assertNull("length unknown", BuildDiary.days(done, DEC_15));
    }

    @Test
    public void benchDaysCountToday() {
        State bench = new State(BuildStatus.IN_BUILD, D3, null);
        assertEquals(Integer.valueOf(5), BuildDiary.days(bench, LocalDate.of(2026, 12, 7)));
        assertNull(BuildDiary.days(UNBUILT, DEC_15));
    }

    @Test
    public void normalizeMakesDatesAndStageAgree() {
        assertEquals(new State(BuildStatus.COMPLETED, D3, D15),
                BuildDiary.normalize(new State(BuildStatus.UNBUILT, D3, D15), false)); // an end = finished
        assertEquals(new State(BuildStatus.COMPLETED, D3, D15),
                BuildDiary.normalize(new State(BuildStatus.COMPLETED, D15, D3), false)); // swapped round
        assertEquals(new State(BuildStatus.IN_BUILD, D3, null),
                BuildDiary.normalize(new State(BuildStatus.UNBUILT, D3, null), false));
        assertEquals(UNBUILT, BuildDiary.normalize(new State(BuildStatus.COMPLETED, D3, D15), true));
        assertEquals(new State(BuildStatus.COMPLETED, null, null),
                BuildDiary.normalize(new State(BuildStatus.COMPLETED, null, null), false));
    }

    @Test
    public void checkCatchesImpossibleDates() {
        assertEquals(BuildDiary.Problem.OK, BuildDiary.check(D3, D15, DEC_15));
        assertEquals(BuildDiary.Problem.END_BEFORE_START, BuildDiary.check(D15, D3, DEC_15));
        assertEquals(BuildDiary.Problem.END_IN_FUTURE, BuildDiary.check(D3, D15, DEC_3));
        assertEquals(BuildDiary.Problem.START_IN_FUTURE, BuildDiary.check(D15, null, DEC_3));
    }

    @Test
    public void timelineIsNewestFirstWithFinishesBeforeStartsOnTheSameDay() {
        ModelKit tiger = kit("Tiger I", BuildStatus.COMPLETED, D3, D15);
        ModelKit zero = kit("Zero", BuildStatus.IN_BUILD, D15, null);
        ModelKit sealed = kit("Panther", BuildStatus.UNBUILT, null, null);
        ModelKit wish = kit("Wanted", BuildStatus.UNBUILT, null, null);
        wish.wishlist = true;
        List<BuildDiary.Entry> t = BuildDiary.timeline(Arrays.asList(sealed, zero, tiger, wish), DEC_15);
        assertEquals(3, t.size());
        assertEquals("Tiger I", t.get(0).kit.name);
        assertEquals(BuildDiary.Entry.Kind.FINISHED, t.get(0).kind);
        assertEquals(Integer.valueOf(13), t.get(0).buildDays);
        assertEquals("Zero", t.get(1).kit.name);
        assertEquals(BuildDiary.Entry.Kind.STARTED, t.get(2).kind);
        assertEquals(D3, t.get(2).day);
    }

    @Test
    public void yearSummaryCountsThisYearOnly() {
        ModelKit a = kit("A", BuildStatus.COMPLETED, D3, D15);                           // 13 days
        ModelKit b = kit("B", BuildStatus.COMPLETED, D15, D15);                          // 1 day
        ModelKit c = kit("C", BuildStatus.IN_BUILD, D15, null);
        ModelKit old = kit("Old", BuildStatus.COMPLETED,
                LocalDate.of(2025, 1, 1).toEpochDay(), LocalDate.of(2025, 2, 1).toEpochDay());
        BuildDiary.YearSummary s = BuildDiary.summary(Arrays.asList(a, b, c, old), 2026, DEC_15);
        assertEquals(2, s.finished);
        assertEquals(3, s.started);
        assertEquals(1, s.onTheBench);
        assertEquals(Integer.valueOf(7), s.averageDays);
    }

    @Test
    public void csvKeepsTheDiaryDates() {
        ModelKit done = kit("Tiger I", BuildStatus.COMPLETED, D3, D15);
        ModelKit bench = kit("Zero", BuildStatus.IN_BUILD, D15, null);
        String csv = CsvExport.write(Arrays.asList(done, bench),
                new String[]{"Unbuilt", "On the bench", "Completed"}, "Stash", "Wishlist");
        List<ModelKit> back = CsvImport.parse(csv, false, new String[]{"Unbuilt", "On the bench", "Completed"});
        assertEquals(Long.valueOf(D3), back.get(0).buildStarted);
        assertEquals(Long.valueOf(D15), back.get(0).buildFinished);
        assertEquals(BuildStatus.COMPLETED, back.get(0).buildStatus);
        assertEquals(Long.valueOf(D15), back.get(1).buildStarted);
        assertNull(back.get(1).buildFinished);
    }

    @Test
    public void csvFinishDateAloneMeansCompleted() {
        List<ModelKit> kits = CsvImport.parse("name,start date,end date\r\nTiger I,2026-12-03,2026-12-15\r\n", false);
        assertEquals(BuildStatus.COMPLETED, kits.get(0).buildStatus);
        assertEquals(Long.valueOf(D3), kits.get(0).buildStarted);
        kits = CsvImport.parse("name,started,list\r\nTiger I,2026-12-03,Wishlist\r\n", false);
        assertNull("wishlist kits have no diary", kits.get(0).buildStarted);
    }

    private static ModelKit kit(String name, int status, Long started, Long finished) {
        ModelKit k = new ModelKit();
        k.name = name;
        k.buildStatus = status;
        k.buildStarted = started;
        k.buildFinished = finished;
        return k;
    }
}
