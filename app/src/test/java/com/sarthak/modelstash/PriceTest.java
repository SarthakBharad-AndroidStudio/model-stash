package com.sarthak.modelstash;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.sarthak.modelstash.data.ModelKit;
import com.sarthak.modelstash.util.CsvExport;
import com.sarthak.modelstash.util.CsvImport;
import com.sarthak.modelstash.util.ModelSort;
import com.sarthak.modelstash.util.Price;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class PriceTest {

    @Test
    public void readsTheWaysPricesGetTyped() {
        assertEquals(Long.valueOf(2499), Price.parse("24,99"));
        assertEquals(Long.valueOf(2499), Price.parse("24.99"));
        assertEquals(Long.valueOf(2490), Price.parse("24,9"));
        assertEquals(Long.valueOf(2500), Price.parse("25"));
        assertEquals(Long.valueOf(2500), Price.parse("25,-"));
        assertEquals(Long.valueOf(2499), Price.parse(" € 24,99 "));
        assertEquals(Long.valueOf(2499), Price.parse("24,99 €"));
        assertEquals(Long.valueOf(2499), Price.parse("EUR 24.99"));
        assertEquals(Long.valueOf(123450), Price.parse("1.234,50"));
        assertEquals(Long.valueOf(123450), Price.parse("1,234.50"));
        assertEquals(Long.valueOf(123400), Price.parse("1.234"));
        assertEquals(Long.valueOf(12345600), Price.parse("123.456"));
        assertEquals(Long.valueOf(0), Price.parse("0"));
    }

    @Test
    public void rejectsWhatIsNotAPrice() {
        assertNull(Price.parse(""));
        assertNull(Price.parse(null));
        assertNull(Price.parse("abc"));
        assertNull(Price.parse("-5"));
        assertNull(Price.parse("24,9999"));         // four decimals: not money
        assertNull(Price.parse("2,4,9"));
        assertNull(Price.parse("1.2.3"));
        assertNull(Price.parse("12.34,56,7"));
        assertNull(Price.parse("1000000"));         // over 999 999,99 €: a typo
        assertTrue(Price.isValid(""));              // empty = no price, that's fine
        assertTrue(Price.isValid("24,99"));
        assertFalse(Price.isValid("cheap"));
    }

    @Test
    public void showsEurosTheWayThePhoneWritesThem() {
        String german = Price.format(2499, Locale.GERMANY);
        assertTrue(german, german.startsWith("24,99") && german.endsWith("€"));
        assertTrue(Price.format(2500, Locale.GERMANY).startsWith("25"));
        assertFalse("whole euros drop the cents", Price.format(2500, Locale.GERMANY).contains(","));
        assertEquals("€24.99", Price.format(2499, Locale.UK));
        assertEquals("24,99", Price.formatForEditing(2499L, Locale.GERMANY));
        assertEquals("1234.50", Price.formatForEditing(123450L, Locale.UK));
        assertEquals("", Price.formatForEditing(null, Locale.GERMANY));
        assertEquals("24.99", Price.formatForCsv(2499L));
        assertEquals("", Price.formatForCsv(null));
    }

    @Test
    public void editingTextReadsBackToTheSamePrice() {
        for (Locale locale : new Locale[]{Locale.GERMANY, Locale.UK, Locale.FRANCE}) {
            assertEquals(Long.valueOf(123405), Price.parse(Price.formatForEditing(123405L, locale)));
        }
    }

    @Test
    public void csvKeepsThePrice() {
        ModelKit a = kit("Tiger I", 3999L);
        ModelKit b = kit("Panther", null);
        String csv = CsvExport.write(Arrays.asList(a, b),
                new String[]{"Unbuilt", "On the bench", "Completed"}, "Stash", "Wishlist");
        assertTrue(csv.contains("39.99"));
        List<ModelKit> back = CsvImport.parse(csv, false);
        assertEquals(Long.valueOf(3999), back.get(0).priceCents);
        assertNull(back.get(1).priceCents);
    }

    @Test
    public void csvUnderstandsPriceSpellings() {
        List<ModelKit> kits = CsvImport.parse(
                "Name;Preis\r\nTiger I;\"39,99 €\"\r\nPanther;teuer\r\n", false);
        assertEquals(Long.valueOf(3999), kits.get(0).priceCents);
        assertNull("unreadable price: row kept, price empty", kits.get(1).priceCents);
        kits = CsvImport.parse("name,Price (€)\r\nZero,12.5\r\n", false);
        assertEquals(Long.valueOf(1250), kits.get(0).priceCents);
    }

    @Test
    public void sortsMostExpensiveFirstAndUnpricedLast() {
        List<ModelKit> kits = new ArrayList<>(Arrays.asList(
                kit("Bf 109", 1999L), kit("Zero", null), kit("Tiger I", 3999L),
                kit("Anson", null), kit("Spitfire", 1999L)));
        List<String> names = new ArrayList<>();
        for (ModelKit k : ModelSort.sorted(kits, ModelSort.Mode.PRICE)) {
            names.add(k.name);
        }
        assertEquals(Arrays.asList("Tiger I", "Bf 109", "Spitfire", "Anson", "Zero"), names);
    }

    private static ModelKit kit(String name, Long cents) {
        ModelKit k = new ModelKit();
        k.name = name;
        k.priceCents = cents;
        return k;
    }
}
