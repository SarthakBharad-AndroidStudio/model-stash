package com.sarthak.modelstash.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.sarthak.modelstash.R;
import com.sarthak.modelstash.data.ModelKit;
import com.sarthak.modelstash.util.BuildDiary;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * The diary page: a summary of this year, then a month heading and one line
 * per start or finish, newest first. Like a film diary, but for kits.
 */
class DiaryAdapter extends ListAdapter<DiaryAdapter.Row, RecyclerView.ViewHolder> {

    interface OnKitClick {
        void onKitClick(ModelKit kit, ImageView photo);
    }

    private static final int TYPE_SUMMARY = 0;
    private static final int TYPE_MONTH = 1;
    private static final int TYPE_ENTRY = 2;

    /** One line of the list: the summary, a month heading, or a diary entry. */
    static final class Row {
        final int type;
        final String key;
        @Nullable
        final BuildDiary.YearSummary summary;
        final boolean empty;
        @Nullable
        final YearMonth month;
        final int monthCount;
        @Nullable
        final BuildDiary.Entry entry;

        private Row(int type, String key, @Nullable BuildDiary.YearSummary summary, boolean empty,
                    @Nullable YearMonth month, int monthCount, @Nullable BuildDiary.Entry entry) {
            this.type = type;
            this.key = key;
            this.summary = summary;
            this.empty = empty;
            this.month = month;
            this.monthCount = monthCount;
            this.entry = entry;
        }

        /** What the row shows, so DiffUtil can tell a changed row from an unchanged one. */
        String content() {
            switch (type) {
                case TYPE_SUMMARY:
                    return summary.year + "/" + summary.finished + "/" + summary.started + "/"
                            + summary.onTheBench + "/" + summary.averageDays + "/" + empty;
                case TYPE_MONTH:
                    return month + "/" + monthCount;
                default:
                    return entry.kit.name + "/" + entry.kit.photoPath + "/" + entry.buildDays;
            }
        }
    }

    /** Builds the rows: summary first, then each month's heading followed by its entries. */
    static List<Row> rows(List<ModelKit> kits, LocalDate today) {
        List<Row> out = new ArrayList<>();
        List<BuildDiary.Entry> entries = BuildDiary.timeline(kits, today);
        BuildDiary.YearSummary summary = BuildDiary.summary(kits, today.getYear(), today);
        out.add(new Row(TYPE_SUMMARY, "summary", summary, entries.isEmpty(), null, 0, null));
        int i = 0;
        while (i < entries.size()) {
            YearMonth month = entries.get(i).month();
            int j = i;
            while (j < entries.size() && entries.get(j).month().equals(month)) {
                j++;
            }
            out.add(new Row(TYPE_MONTH, "month:" + month, null, false, month, j - i, null));
            for (int k = i; k < j; k++) {
                BuildDiary.Entry e = entries.get(k);
                out.add(new Row(TYPE_ENTRY, "entry:" + e.kit.id + ":" + e.kind + ":" + e.day,
                        null, false, null, 0, e));
            }
            i = j;
        }
        return out;
    }

    private static final DiffUtil.ItemCallback<Row> DIFF = new DiffUtil.ItemCallback<Row>() {
        @Override
        public boolean areItemsTheSame(@NonNull Row a, @NonNull Row b) {
            return a.key.equals(b.key);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Row a, @NonNull Row b) {
            return Objects.equals(a.content(), b.content());
        }
    };

    private final OnKitClick listener;

    DiaryAdapter(OnKitClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_SUMMARY) {
            return new SummaryHolder(inflater.inflate(R.layout.item_diary_summary, parent, false));
        }
        if (viewType == TYPE_MONTH) {
            return new MonthHolder(inflater.inflate(R.layout.item_diary_month, parent, false));
        }
        return new EntryHolder(inflater.inflate(R.layout.item_diary_entry, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = getItem(position);
        Context context = holder.itemView.getContext();
        if (holder instanceof SummaryHolder) {
            bindSummary((SummaryHolder) holder, row, context);
        } else if (holder instanceof MonthHolder) {
            MonthHolder h = (MonthHolder) holder;
            Locale locale = Locale.getDefault();
            h.month.setText(row.month.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, locale)
                    + " " + row.month.getYear());
            h.count.setText(context.getResources().getQuantityString(
                    R.plurals.diary_month_count, row.monthCount, row.monthCount));
        } else {
            bindEntry((EntryHolder) holder, row.entry, context);
        }
    }

    private void bindSummary(SummaryHolder h, Row row, Context context) {
        BuildDiary.YearSummary s = row.summary;
        h.year.setText(String.valueOf(s.year));
        h.empty.setVisibility(row.empty ? View.VISIBLE : View.GONE);
        h.numbers.setVisibility(row.empty ? View.GONE : View.VISIBLE);
        h.finished.setText(String.valueOf(s.finished));
        h.started.setText(String.valueOf(s.started));
        h.bench.setText(String.valueOf(s.onTheBench));
        boolean average = !row.empty && s.averageDays != null;
        h.average.setVisibility(average ? View.VISIBLE : View.GONE);
        if (average) {
            h.average.setText(context.getString(R.string.diary_summary_average,
                    DiaryText.daysText(context, s.averageDays)));
        }
    }

    private void bindEntry(EntryHolder h, BuildDiary.Entry e, Context context) {
        LocalDate date = LocalDate.ofEpochDay(e.day);
        h.day.setText(String.valueOf(date.getDayOfMonth()));
        h.weekday.setText(date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.getDefault()));
        h.name.setText(e.kit.name);
        boolean finished = e.kind == BuildDiary.Entry.Kind.FINISHED;
        String what;
        if (!finished) {
            what = context.getString(R.string.diary_entry_started);
        } else if (e.buildDays != null) {
            what = context.getString(R.string.diary_entry_finished, DiaryText.daysText(context, e.buildDays));
        } else {
            what = context.getString(R.string.diary_entry_finished_plain);
        }
        h.what.setText(what);
        // A small tick (finished) or arrow (started) in front, in the accent colour for finishes.
        Drawable icon = AppCompatResources.getDrawable(context, finished ? R.drawable.ic_check : R.drawable.ic_play);
        if (icon != null) {
            int size = Math.round(14 * context.getResources().getDisplayMetrics().density);
            icon.setBounds(0, 0, size, size);
        }
        h.what.setCompoundDrawablesRelative(icon, null, null, null);
        int tint = MaterialColors.getColor(h.what, finished
                ? androidx.appcompat.R.attr.colorPrimary
                : com.google.android.material.R.attr.colorOnSurfaceVariant);
        TextViewCompat.setCompoundDrawableTintList(h.what, ColorStateList.valueOf(tint));
        ModelAdapter.loadPhoto(h.photo, e.kit);
        h.itemView.setOnClickListener(v -> listener.onKitClick(e.kit, h.photo));
    }

    static final class SummaryHolder extends RecyclerView.ViewHolder {
        final TextView year;
        final View numbers;
        final TextView finished;
        final TextView started;
        final TextView bench;
        final TextView average;
        final TextView empty;

        SummaryHolder(View v) {
            super(v);
            year = v.findViewById(R.id.text_year);
            numbers = v.findViewById(R.id.group_year);
            finished = v.findViewById(R.id.text_year_finished);
            started = v.findViewById(R.id.text_year_started);
            bench = v.findViewById(R.id.text_year_bench);
            average = v.findViewById(R.id.text_year_average);
            empty = v.findViewById(R.id.text_empty);
        }
    }

    static final class MonthHolder extends RecyclerView.ViewHolder {
        final TextView month;
        final TextView count;

        MonthHolder(View v) {
            super(v);
            month = v.findViewById(R.id.text_month);
            count = v.findViewById(R.id.text_month_count);
        }
    }

    static final class EntryHolder extends RecyclerView.ViewHolder {
        final TextView day;
        final TextView weekday;
        final ImageView photo;
        final TextView name;
        final TextView what;

        EntryHolder(View v) {
            super(v);
            day = v.findViewById(R.id.text_day);
            weekday = v.findViewById(R.id.text_weekday);
            photo = v.findViewById(R.id.image_photo);
            name = v.findViewById(R.id.text_name);
            what = v.findViewById(R.id.text_what);
        }
    }
}
