package app.toketrope;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Where a tap lands in the sheet: the calendar date and the hour (0–23) nearest to the tap,
 * in local wall-clock time. 20:29 → 20, 20:30 → 21, 23:45 → 0 of the next day.
 *
 * Arithmetic is done on the instant time-line, so a tap during a daylight-saving gap or
 * overlap resolves to an hour that actually exists on the clock that day.
 */
public final class HourBucket {

    public static final ZoneId ZONE = ZoneId.of("America/Denver");

    public final LocalDate date;
    public final int hour;

    HourBucket(LocalDate date, int hour) {
        this.date = date;
        this.hour = hour;
    }

    public static HourBucket of(Instant instant) {
        return of(instant, ZONE);
    }

    public static HourBucket of(Instant instant, ZoneId zone) {
        ZonedDateTime nearest = instant.atZone(zone).plusMinutes(30).truncatedTo(ChronoUnit.HOURS);
        return new HourBucket(nearest.toLocalDate(), nearest.getHour());
    }

    @Override
    public String toString() {
        return date + " " + hour;
    }
}
