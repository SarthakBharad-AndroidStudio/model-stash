package com.sarthak.modelstash.util;

import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

/**
 * A kit's price in euros, stored as whole cents (a long) so sums and sorting are
 * exact: 24,99 € is 2499. Never a float or double, which can't hold 0.10 exactly.
 *
 * Reading is forgiving, because prices get typed and pasted in every style:
 * "24,99", "24.99", "€ 24,99", "24,99 €", "EUR 24.99", "1.234,50", "1,234.50",
 * "25" and "25,-" all work.
 *
 * Plain Java (no Android classes), so it is unit-tested on your PC.
 */
public final class Price {

    /** Anything above 999 999,99 € is treated as a typo rather than a kit. */
    public static final long MAX_CENTS = 99_999_999L;

    private static final Currency EURO = Currency.getInstance("EUR");

    private Price() {
    }

    /**
     * The typed or imported text as cents.
     *
     * @return null for an empty field (no price), or for text that isn't a price
     *         (use isValid to tell the two apart)
     */
    @Nullable
    public static Long parse(@Nullable String text) {
        if (text == null) {
            return null;
        }
        String s = text.trim()
                .replace(" ", "")   // no-break space, as in "24,99 €"
                .replace(" ", "")   // narrow no-break space (French style)
                .replace(" ", "")
                .replace("€", "")
                .replace("'", "");      // Swiss grouping: 1'234.50
        String upper = s.toUpperCase(Locale.ROOT);
        if (upper.startsWith("EUR")) {
            s = s.substring(3);
        } else if (upper.endsWith("EUR")) {
            s = s.substring(0, s.length() - 3);
        }
        if (s.endsWith(",-") || s.endsWith(".-")) { // "25,-" = 25 euros
            s = s.substring(0, s.length() - 2);
        }
        if (s.isEmpty() || !s.matches("[0-9.,]+") || !Character.isDigit(s.charAt(0))) {
            return null;
        }

        String plain = withoutGrouping(s);
        if (plain == null || !plain.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            return null;
        }
        try {
            long cents = new BigDecimal(plain).movePointRight(2).longValueExact();
            return cents <= MAX_CENTS ? cents : null;
        } catch (ArithmeticException | NumberFormatException e) {
            return null;
        }
    }

    /** True when the text is empty (no price) or a price parse() understands. */
    public static boolean isValid(@Nullable String text) {
        return text == null || text.trim().isEmpty() || parse(text) != null;
    }

    /**
     * Works out which mark is the decimal point and drops the other, leaving
     * "1234.50" style text, or null when it can't be read unambiguously.
     */
    @Nullable
    private static String withoutGrouping(String s) {
        int lastComma = s.lastIndexOf(',');
        int lastDot = s.lastIndexOf('.');
        if (lastComma >= 0 && lastDot >= 0) {
            // Both: whichever comes last is the decimal mark ("1.234,50" / "1,234.50").
            char decimal = lastComma > lastDot ? ',' : '.';
            char grouping = decimal == ',' ? '.' : ',';
            String digits = s.replace(String.valueOf(grouping), "");
            if (digits.indexOf(decimal) != digits.lastIndexOf(decimal)) {
                return null; // two decimal marks
            }
            return digits.replace(decimal, '.');
        }
        char mark = lastComma >= 0 ? ',' : (lastDot >= 0 ? '.' : 0);
        if (mark == 0) {
            return s; // whole euros
        }
        int count = s.length() - s.replace(String.valueOf(mark), "").length();
        int decimals = s.length() - s.lastIndexOf(mark) - 1;
        if (count > 1) {
            // "1.234.567": only grouping, and every group must be three digits.
            return groupsOfThree(s, mark) ? s.replace(String.valueOf(mark), "") : null;
        }
        if (decimals == 3) {
            return s.replace(String.valueOf(mark), ""); // "1.234" = one thousand two hundred thirty-four euros
        }
        return s.replace(mark, '.'); // "24,99", "24.9"
    }

    private static boolean groupsOfThree(String s, char mark) {
        String[] parts = s.split(java.util.regex.Pattern.quote(String.valueOf(mark)), -1);
        for (int i = 1; i < parts.length; i++) {
            if (parts[i].length() != 3) {
                return false;
            }
        }
        return !parts[0].isEmpty() && parts[0].length() <= 3;
    }

    // ---- Showing ----

    /**
     * For people: "24,99 €" on a German phone, "€24.99" on an English one. Whole
     * euros drop the cents ("25 €"), which keeps the cards short.
     */
    public static String format(long cents, Locale locale) {
        NumberFormat f = NumberFormat.getCurrencyInstance(locale);
        f.setCurrency(EURO);
        boolean whole = cents % 100 == 0;
        f.setMinimumFractionDigits(whole ? 0 : 2);
        f.setMaximumFractionDigits(whole ? 0 : 2);
        return f.format(BigDecimal.valueOf(cents, 2));
    }

    public static String format(long cents) {
        return format(cents, Locale.getDefault());
    }

    /**
     * For the price field when editing: just the number, with the phone's decimal
     * mark and no grouping, e.g. "24,99" or "1234.50". The field shows the € itself.
     */
    public static String formatForEditing(@Nullable Long cents, Locale locale) {
        if (cents == null) {
            return "";
        }
        DecimalFormat f = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(locale));
        f.setGroupingUsed(false);
        return f.format(BigDecimal.valueOf(cents, 2));
    }

    public static String formatForEditing(@Nullable Long cents) {
        return formatForEditing(cents, Locale.getDefault());
    }

    /**
     * For the CSV file: always "24.99", whatever the phone's language, so the column
     * reads the same everywhere and never needs quoting. parse() reads it back.
     */
    public static String formatForCsv(@Nullable Long cents) {
        return cents == null ? "" : BigDecimal.valueOf(cents, 2).toPlainString();
    }
}
