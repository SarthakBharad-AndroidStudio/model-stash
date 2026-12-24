package com.sarthak.modelstash.util;

import com.sarthak.modelstash.data.ModelKit;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Your stash as a spreadsheet. CsvImport reads every column back, so an exported
 * file can be imported again as it was (everything except the photos).
 * The price is written in euros with a dot, "24.99", whatever the phone's language.
 *
 * Plain Java (no Android classes), so it can be unit-tested on your PC.
 */
public final class CsvExport {

    public static final String[] COLUMNS = {
            "name", "number", "brand", "scale", "price", "status", "started", "finished", "list",
            "description", "link", "added"};

    private CsvExport() {
    }

    /**
     * @param statusLabels the build stage names in order (Unbuilt, In build, Completed), from BuildStatus
     * @param ownedLabel   what to write in "list" for owned kits ("Stash")
     * @param wishLabel    what to write for wishlist kits ("Wishlist")
     */
    public static String write(List<ModelKit> kits, String[] statusLabels, String ownedLabel, String wishLabel) {
        CsvTable table = new CsvTable(COLUMNS);
        SimpleDateFormat date = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        for (ModelKit k : kits) {
            Map<String, String> row = table.addRow();
            row.put("name", k.name);
            row.put("number", orEmpty(k.kitNumber));
            row.put("brand", orEmpty(k.brand));
            row.put("scale", orEmpty(k.scale));
            row.put("price", Price.formatForCsv(k.priceCents)); // "24.99", euros
            int status = Math.max(0, Math.min(k.buildStatus, statusLabels.length - 1));
            row.put("status", k.wishlist || statusLabels.length == 0 ? "" : statusLabels[status]);
            // Build diary dates, as yyyy-MM-dd like "added"; empty when not set.
            row.put("started", k.buildStarted != null ? BuildDiary.date(k.buildStarted).toString() : "");
            row.put("finished", k.buildFinished != null ? BuildDiary.date(k.buildFinished).toString() : "");
            row.put("list", k.wishlist ? wishLabel : ownedLabel);
            row.put("description", orEmpty(k.description));
            row.put("link", orEmpty(k.sourceUrl));
            row.put("added", k.createdAt > 0 ? date.format(new Date(k.createdAt)) : "");
        }
        // A byte-order mark makes Excel open the file as UTF-8 (umlauts, Cyrillic...).
        return "﻿" + table.write();
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }
}
