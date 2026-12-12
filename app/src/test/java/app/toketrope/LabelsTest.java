package app.toketrope;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LabelsTest {

    @Test
    public void hoursReadLikeTheSheetHeaders() {
        assertEquals("12 am", Labels.hour(0));
        assertEquals("1 am", Labels.hour(1));
        assertEquals("11 am", Labels.hour(11));
        assertEquals("12 pm", Labels.hour(12));
        assertEquals("9 pm", Labels.hour(21));
        assertEquals("11 pm", Labels.hour(23));
    }

    @Test
    public void countsDropNeedlessDecimals() {
        assertEquals("2", Labels.count(2.0));
        assertEquals("3.5", Labels.count(3.5));
    }

    @Test
    public void dayIsShort() {
        assertEquals("Dec 12", Labels.day("2026-12-12"));
        assertEquals("Jan 1", Labels.day("2027-01-01"));
    }

    @Test
    public void confirmedLineJoinsTheThree() {
        TapStore.Confirmed c = new TapStore.Confirmed("2026-12-12", 21, 2.0, 0L);
        assertEquals("9 pm · Dec 12 · 2", Labels.confirmed(c));
    }
}
