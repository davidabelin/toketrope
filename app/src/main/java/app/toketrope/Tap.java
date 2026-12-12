package app.toketrope;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.util.UUID;

/** One press of the button: a unique id, when it happened, and the sheet cell it belongs to. */
public final class Tap {

    public final String id;
    public final long at;      // epoch millis of the tap itself, kept for the record
    public final String date;  // yyyy-MM-dd, local
    public final int hour;     // 0–23, local, already rounded

    Tap(String id, long at, String date, int hour) {
        this.id = id;
        this.at = at;
        this.date = date;
        this.hour = hour;
    }

    public static Tap at(Instant instant) {
        HourBucket bucket = HourBucket.of(instant);
        return new Tap(UUID.randomUUID().toString(), instant.toEpochMilli(), bucket.date.toString(), bucket.hour);
    }

    /** Body of the POST to the Apps Script endpoint. */
    public String requestBody(String token) {
        try {
            return new JSONObject()
                    .put("token", token)
                    .put("id", id)
                    .put("date", date)
                    .put("hour", hour)
                    .put("at", at)
                    .toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    JSONObject toJson() throws JSONException {
        return new JSONObject().put("id", id).put("at", at).put("date", date).put("hour", hour);
    }

    static Tap fromJson(JSONObject o) throws JSONException {
        return new Tap(o.getString("id"), o.getLong("at"), o.getString("date"), o.getInt("hour"));
    }
}
