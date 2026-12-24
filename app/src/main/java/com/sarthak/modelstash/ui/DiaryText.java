package com.sarthak.modelstash.ui;

import android.content.Context;
import android.text.format.DateUtils;

import com.sarthak.modelstash.R;
import com.sarthak.modelstash.data.ModelKit;
import com.sarthak.modelstash.util.BuildDiary;
import com.sarthak.modelstash.util.BuildStatus;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Words for the build diary, in the phone's language and date style:
 * "Started 3 Dec · day 5" on a card, "3 – 15 Dec · 13 days" for a finished kit.
 * The rules behind the dates live in util/BuildDiary; this only turns them into text.
 */
final class DiaryText {

    private DiaryText() {
    }

    /** The card's third line, or "" when there's nothing to say (Unbuilt, or no dates known). */
    static String cardLine(Context context, ModelKit kit, LocalDate today) {
        if (kit.wishlist) {
            return "";
        }
        BuildDiary.State s = BuildDiary.State.of(kit);
        Integer days = BuildDiary.days(s, today);
        if (s.status == BuildStatus.IN_BUILD && s.started != null) {
            return context.getString(R.string.diary_card_started, shortDate(context, s.started),
                    days != null ? days : 1);
        }
        if (s.status == BuildStatus.COMPLETED && s.started != null && s.finished != null) {
            return context.getString(R.string.diary_card_finished, range(context, s.started, s.finished),
                    daysText(context, days != null ? days : 1));
        }
        if (s.status == BuildStatus.COMPLETED && s.finished != null) {
            return context.getString(R.string.diary_card_finished_only, shortDate(context, s.finished));
        }
        return "";
    }

    /** The kit page's diary line, or "" for an Unbuilt kit. */
    static String detailLine(Context context, ModelKit kit, LocalDate today) {
        if (kit.wishlist) {
            return "";
        }
        BuildDiary.State s = BuildDiary.State.of(kit);
        Integer days = BuildDiary.days(s, today);
        if (s.status == BuildStatus.IN_BUILD) {
            if (s.started == null) {
                return context.getString(R.string.diary_detail_started_unknown);
            }
            return context.getString(R.string.diary_detail_started, longDate(context, s.started),
                    daysText(context, days != null ? days : 1));
        }
        if (s.status == BuildStatus.COMPLETED) {
            if (s.started != null && s.finished != null) {
                return context.getString(R.string.diary_detail_finished, longDate(context, s.started),
                        longDate(context, s.finished), daysText(context, days != null ? days : 1));
            }
            if (s.finished != null) {
                return context.getString(R.string.diary_detail_finished_only, longDate(context, s.finished));
            }
            return context.getString(R.string.diary_detail_finished_unknown);
        }
        return "";
    }

    /** "13 days" / "1 day". */
    static String daysText(Context context, int days) {
        return context.getResources().getQuantityString(R.plurals.diary_days, days, days);
    }

    /** "3 Dec" (with the year when it isn't this year). */
    static String shortDate(Context context, long epochDay) {
        return DateUtils.formatDateTime(context, millis(epochDay),
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH);
    }

    /** "3 December 2026". */
    static String longDate(Context context, long epochDay) {
        return DateUtils.formatDateTime(context, millis(epochDay),
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_YEAR);
    }

    /** "3 Dec 2026", for the date fields on the edit screen. */
    static String mediumDate(Context context, long epochDay) {
        return DateUtils.formatDateTime(context, millis(epochDay),
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_YEAR | DateUtils.FORMAT_ABBREV_MONTH);
    }

    /** "3 – 15 Dec", "28 Nov – 3 Dec", or one date when both are the same day. */
    static String range(Context context, long startDay, long endDay) {
        // formatDateRange treats an end at midnight as the end of the previous day,
        // so the day after the finish is what makes the finish day show.
        return DateUtils.formatDateRange(context, millis(startDay), millis(endDay + 1),
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH);
    }

    /** Midnight at the start of that day, in the phone's time zone. */
    static long millis(long epochDay) {
        return LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
