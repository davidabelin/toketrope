package app.toketrope;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.io.IOException;
import java.time.Instant;

public class SheetClientTest {

    @Test
    public void parsesASuccessfulIncrement() throws IOException {
        SheetClient.Response r = SheetClient.parse(
                "{\"ok\":true,\"duplicate\":false,\"sheet\":\"Dec\",\"cell\":\"X13\",\"date\":\"2026-12-12\",\"hour\":21,\"value\":2}");
        assertTrue(r.ok);
        assertFalse(r.duplicate);
        assertEquals(2.0, r.value, 0.0);
        assertNull(r.error);
    }

    @Test
    public void parsesADuplicateAsSuccess() throws IOException {
        SheetClient.Response r = SheetClient.parse("{\"ok\":true,\"duplicate\":true,\"value\":2}");
        assertTrue(r.ok);
        assertTrue(r.duplicate);
    }

    @Test
    public void parsesARefusal() throws IOException {
        SheetClient.Response r = SheetClient.parse("{\"ok\":false,\"error\":\"unauthorized\",\"retry\":false}");
        assertFalse(r.ok);
        assertEquals("unauthorized", r.error);
        assertFalse(r.retry);
    }

    @Test(expected = IOException.class)
    public void nonJsonIsATransportProblem() throws IOException {
        SheetClient.parse("<html>Sorry, unable to open the file at this time.</html>");
    }

    @Test
    public void requestBodyCarriesTheRoundedBucketAndTheRawInstant() throws Exception {
        Instant instant = Instant.parse("2026-12-13T03:40:00Z"); // 20:40 Denver → hour 21
        Tap tap = Tap.at(instant);
        JSONObject body = new JSONObject(tap.requestBody("secret"));
        assertEquals("secret", body.getString("token"));
        assertEquals(tap.id, body.getString("id"));
        assertEquals("2026-12-12", body.getString("date"));
        assertEquals(21, body.getInt("hour"));
        assertEquals(instant.toEpochMilli(), body.getLong("at"));
    }

    @Test
    public void tapSurvivesTheQueueEncoding() throws Exception {
        Tap tap = Tap.at(Instant.parse("2026-12-12T15:00:00Z"));
        Tap back = Tap.fromJson(tap.toJson());
        assertEquals(tap.id, back.id);
        assertEquals(tap.at, back.at);
        assertEquals(tap.date, back.date);
        assertEquals(tap.hour, back.hour);
    }
}
