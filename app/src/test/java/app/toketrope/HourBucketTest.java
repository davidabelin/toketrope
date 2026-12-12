package app.toketrope;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public class HourBucketTest {

    private static HourBucket at(String offsetDateTime) {
        Instant instant = OffsetDateTime.parse(offsetDateTime).toInstant();
        return HourBucket.of(instant, HourBucket.ZONE);
    }

    private static void assertBucket(HourBucket b, String date, int hour) {
        assertEquals(LocalDate.parse(date), b.date);
        assertEquals(hour, b.hour);
    }

    @Test
    public void justBeforeHalfPastRoundsDown() {
        assertBucket(at("2026-12-12T20:29:59-07:00"), "2026-12-12", 20);
    }

    @Test
    public void halfPastRoundsUp() {
        assertBucket(at("2026-12-12T20:30:00-07:00"), "2026-12-12", 21);
    }

    @Test
    public void onTheHourStays() {
        assertBucket(at("2026-12-12T08:00:00-07:00"), "2026-12-12", 8);
    }

    @Test
    public void lateEveningRollsToMidnightOfNextDay() {
        assertBucket(at("2026-12-12T23:45:00-07:00"), "2026-12-13", 0);
    }

    @Test
    public void newYearsEveRollsIntoNextYear() {
        assertBucket(at("2026-12-31T23:31:00-07:00"), "2027-01-01", 0);
    }

    @Test
    public void midnightAndJustAfterStayOnTheNewDay() {
        assertBucket(at("2026-12-13T00:00:00-07:00"), "2026-12-13", 0);
        assertBucket(at("2026-12-13T00:29:00-07:00"), "2026-12-13", 0);
    }

    @Test
    public void springForwardGapResolvesToTheHourThatExists() {
        // 2026-03-08 02:00 MST does not exist; clocks jump to 03:00 MDT.
        assertBucket(at("2026-03-08T01:45:00-07:00"), "2026-03-08", 3);
        assertBucket(at("2026-03-08T01:20:00-07:00"), "2026-03-08", 1);
        assertBucket(at("2026-03-08T03:10:00-06:00"), "2026-03-08", 3);
    }

    @Test
    public void fallBackOverlapKeepsWallClockHour() {
        // 2026-11-01 01:00–02:00 happens twice: first MDT (-06), then MST (-07).
        assertBucket(at("2026-11-01T01:45:00-06:00"), "2026-11-01", 1);
        assertBucket(at("2026-11-01T01:45:00-07:00"), "2026-11-01", 2);
        assertBucket(at("2026-11-01T00:40:00-06:00"), "2026-11-01", 1);
    }

    @Test
    public void instantIsInterpretedInDenverNotUtc() {
        // 03:10 UTC on the 13th is 20:10 on the 12th in Denver (MST).
        assertBucket(at("2026-12-13T03:10:00Z"), "2026-12-12", 20);
    }
}
