package app.toketrope;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Short, quiet labels for the status line and the widget. */
final class Labels {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.US);

    private Labels() {
    }

    /** 0 → "12 am", 9 → "9 am", 12 → "12 pm", 21 → "9 pm". */
    static String hour(int hour) {
        int h = hour % 12 == 0 ? 12 : hour % 12;
        return h + (hour < 12 ? " am" : " pm");
    }

    /** "2026-12-12" → "Dec 12". */
    static String day(String isoDate) {
        return LocalDate.parse(isoDate).format(DAY);
    }

    /** 2.0 → "2", 3.5 → "3.5". */
    static String count(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    /** "9 pm · Dec 12 · 2" */
    static String confirmed(TapStore.Confirmed c) {
        return hour(c.hour) + " · " + day(c.date) + " · " + count(c.value);
    }
}
