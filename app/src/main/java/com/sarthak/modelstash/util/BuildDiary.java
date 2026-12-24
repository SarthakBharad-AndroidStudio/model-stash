package com.sarthak.modelstash.util;

import androidx.annotation.Nullable;

import com.sarthak.modelstash.data.ModelKit;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * The build diary: when you started a kit and when you finished it, like the
 * start and finish dates of a game on Backloggd.
 *
 * Dates are stored as days (LocalDate.toEpochDay(): 0 = 1 Jan 1970), not as
 * timestamps, so a date never shifts when you travel or the clocks change.
 *
 * The rules, in one place, used by every way the status can change (the
 * status chip on a kit's page, the edit screen,
 * multi-select and the CSV import):
 *   Unbuilt   no dates
 *   On the bench   a start date (today, unless it already had one), no end date
 *   Completed      a start date and an end date (today, unless they already had one)
 *
 * Plain Java (no Android classes), so it is unit-tested on your PC.
 */
public final class BuildDiary {

    private BuildDiary() {
    }

    /** A kit's build stage with its two dates. Immutable; null date = not set. */
    public static final class State {
        public final int status;
        @Nullable
        public final Long started;
        @Nullable
        public final Long finished;

        public State(int status, @Nullable Long started, @Nullable Long finished) {
            this.status = status;
            this.started = started;
            this.finished = finished;
        }

        public static State of(ModelKit kit) {
            return new State(BuildStatus.clamp(kit.buildStatus), kit.buildStarted, kit.buildFinished);
        }

        public void applyTo(ModelKit kit) {
            kit.buildStatus = status;
            kit.buildStarted = started;
            kit.buildFinished = finished;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof State)) {
                return false;
            }
            State s = (State) o;
            return status == s.status && java.util.Objects.equals(started, s.started)
                    && java.util.Objects.equals(finished, s.finished);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(status, started, finished);
        }

        @Override
        public String toString() {
            return "State{" + status + ", " + started + ", " + finished + "}";
        }
    }

    // ---- Changing the stage ----

    /**
     * Moves a kit to a new stage and fills in the dates it needs from today:
     *   Unbuilt → On the bench: started today.
     *   → Completed: finished today; a kit that was Unbuilt also starts today.
     *   → Unbuilt: both dates cleared. Completed → On the bench: the end date cleared.
     * Dates already known are never overwritten, and staying on the same stage
     * changes nothing. A kit that was already on the bench or finished before the
     * diary existed has no start date; finishing it doesn't invent one.
     */
    public static State moveTo(State from, int status, LocalDate today) {
        long day = today.toEpochDay();
        int target = BuildStatus.clamp(status);
        if (target == from.status) {
            return from;
        }
        Long start = from.started != null ? from.started
                : (from.status == BuildStatus.UNBUILT ? Long.valueOf(day) : null);
        switch (target) {
            case BuildStatus.IN_BUILD:
                return new State(BuildStatus.IN_BUILD, start, null);
            case BuildStatus.COMPLETED: {
                long end = start != null ? Math.max(day, start) : day;
                return new State(BuildStatus.COMPLETED, start, end);
            }
            default:
                return new State(BuildStatus.UNBUILT, null, null);
        }
    }

    /**
     * Makes stored or imported dates agree with the stage. Dates win where they say
     * more (an end date means it's finished); the stage wins where dates are missing
     * (an old Completed kit keeps its stage even without dates). Wishlist kits have none.
     */
    public static State normalize(State s, boolean wishlist) {
        if (wishlist) {
            return new State(BuildStatus.UNBUILT, null, null);
        }
        Long start = s.started;
        Long end = s.finished;
        if (start != null && end != null && end < start) {
            long swap = start; // typed the wrong way round
            start = end;
            end = swap;
        }
        if (end != null) {
            return new State(BuildStatus.COMPLETED, start, end);
        }
        int status = BuildStatus.clamp(s.status);
        if (start != null && status == BuildStatus.UNBUILT) {
            status = BuildStatus.IN_BUILD;
        }
        if (status == BuildStatus.UNBUILT) {
            return new State(BuildStatus.UNBUILT, null, null);
        }
        return new State(status, start, null);
    }

    // ---- Checking dates you pick ----

    /** Why a pair of dates can't be saved, or OK. */
    public enum Problem { OK, START_IN_FUTURE, END_IN_FUTURE, END_BEFORE_START }

    public static Problem check(@Nullable Long started, @Nullable Long finished, LocalDate today) {
        long now = today.toEpochDay();
        if (started != null && started > now) {
            return Problem.START_IN_FUTURE;
        }
        if (finished != null && finished > now) {
            return Problem.END_IN_FUTURE;
        }
        if (started != null && finished != null && finished < started) {
            return Problem.END_BEFORE_START;
        }
        return Problem.OK;
    }

    // ---- How long ----

    /**
     * Days a build took, counting both ends: started and finished the same day = 1.
     * For a kit still on the bench, the days so far including today. Null when unknown.
     */
    @Nullable
    public static Integer days(State s, LocalDate today) {
        if (s.started == null) {
            return null;
        }
        long end = s.finished != null ? s.finished
                : (s.status == BuildStatus.IN_BUILD ? today.toEpochDay() : -1);
        if (end < 0) {
            return null;
        }
        return (int) Math.max(1, end - s.started + 1);
    }

    public static LocalDate date(long epochDay) {
        return LocalDate.ofEpochDay(epochDay);
    }

    // ---- The diary page ----

    /** One line in the diary: a kit started or finished on a day. */
    public static final class Entry {
        public enum Kind { STARTED, FINISHED }

        public final ModelKit kit;
        public final Kind kind;
        public final long day;
        /** For FINISHED: how many days the build took; otherwise null. */
        @Nullable
        public final Integer buildDays;

        Entry(ModelKit kit, Kind kind, long day, @Nullable Integer buildDays) {
            this.kit = kit;
            this.kind = kind;
            this.day = day;
            this.buildDays = buildDays;
        }

        public YearMonth month() {
            return YearMonth.from(LocalDate.ofEpochDay(day));
        }
    }

    /**
     * Every start and finish in your stash, newest first. On the same day a finish
     * comes before a start, and same-kind entries are in name order.
     */
    public static List<Entry> timeline(List<ModelKit> kits, LocalDate today) {
        List<Entry> out = new ArrayList<>();
        for (ModelKit k : kits) {
            if (k.wishlist) {
                continue;
            }
            State s = State.of(k);
            if (s.started != null) {
                out.add(new Entry(k, Entry.Kind.STARTED, s.started, null));
            }
            if (s.finished != null && s.status == BuildStatus.COMPLETED) {
                out.add(new Entry(k, Entry.Kind.FINISHED, s.finished, days(s, today)));
            }
        }
        Collections.sort(out, Comparator
                .comparingLong((Entry e) -> -e.day)
                .thenComparing(e -> e.kind == Entry.Kind.FINISHED ? 0 : 1)
                .thenComparing(e -> e.kit.name, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    /** The numbers at the top of the diary, for one calendar year. */
    public static final class YearSummary {
        public final int year;
        public final int finished;
        public final int started;
        /** Kits on the bench right now (any year). */
        public final int onTheBench;
        /** Average days per kit finished this year, or null when none has both dates. */
        @Nullable
        public final Integer averageDays;

        YearSummary(int year, int finished, int started, int onTheBench, @Nullable Integer averageDays) {
            this.year = year;
            this.finished = finished;
            this.started = started;
            this.onTheBench = onTheBench;
            this.averageDays = averageDays;
        }
    }

    public static YearSummary summary(List<ModelKit> kits, int year, LocalDate today) {
        int finished = 0;
        int started = 0;
        int bench = 0;
        long totalDays = 0;
        int timed = 0;
        for (ModelKit k : kits) {
            if (k.wishlist) {
                continue;
            }
            State s = State.of(k);
            if (s.status == BuildStatus.IN_BUILD) {
                bench++;
            }
            if (s.started != null && LocalDate.ofEpochDay(s.started).getYear() == year) {
                started++;
            }
            if (s.status == BuildStatus.COMPLETED && s.finished != null
                    && LocalDate.ofEpochDay(s.finished).getYear() == year) {
                finished++;
                Integer d = days(s, today);
                if (d != null) {
                    totalDays += d;
                    timed++;
                }
            }
        }
        Integer average = timed == 0 ? null : (int) Math.round((double) totalDays / timed);
        return new YearSummary(year, finished, started, bench, average);
    }
}
