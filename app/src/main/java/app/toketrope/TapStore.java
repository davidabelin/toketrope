package app.toketrope;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Durable state, small enough for SharedPreferences: the queue of taps not yet confirmed by
 * the sheet, the last confirmed tap, and the last error. Writes use commit() so a tap is on
 * disk before the button animation has finished.
 */
public final class TapStore {

    /** A tap the sheet has acknowledged, with the value the cell now holds. */
    public static final class Confirmed {
        public final String date;
        public final int hour;
        public final double value;
        public final long at;

        Confirmed(String date, int hour, double value, long at) {
            this.date = date;
            this.hour = hour;
            this.value = value;
            this.at = at;
        }
    }

    private static final String PREFS = "toketrope";
    private static final String KEY_QUEUE = "queue";
    private static final String KEY_LAST = "last";
    private static final String KEY_ERROR = "error";

    private static final Object LOCK = new Object();
    private static final CopyOnWriteArrayList<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final SharedPreferences prefs;

    public TapStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void enqueue(Tap tap) {
        synchronized (LOCK) {
            List<Tap> queue = queue();
            queue.add(tap);
            prefs.edit().putString(KEY_QUEUE, encode(queue)).commit();
        }
        changed();
    }

    /** Oldest unconfirmed tap, or null. */
    public Tap peek() {
        synchronized (LOCK) {
            List<Tap> queue = queue();
            return queue.isEmpty() ? null : queue.get(0);
        }
    }

    public int pending() {
        synchronized (LOCK) {
            return queue().size();
        }
    }

    public void confirm(Tap tap, double value) {
        synchronized (LOCK) {
            List<Tap> queue = queue();
            queue.removeIf(t -> t.id.equals(tap.id));
            JSONObject last = new JSONObject();
            try {
                last.put("date", tap.date).put("hour", tap.hour).put("value", value).put("at", System.currentTimeMillis());
            } catch (JSONException e) {
                throw new IllegalStateException(e);
            }
            prefs.edit()
                    .putString(KEY_QUEUE, encode(queue))
                    .putString(KEY_LAST, last.toString())
                    .remove(KEY_ERROR)
                    .commit();
        }
        changed();
    }

    public void fail(String message) {
        synchronized (LOCK) {
            prefs.edit().putString(KEY_ERROR, message).commit();
        }
        changed();
    }

    public Confirmed last() {
        String raw = prefs.getString(KEY_LAST, null);
        if (raw == null) return null;
        try {
            JSONObject o = new JSONObject(raw);
            return new Confirmed(o.getString("date"), o.getInt("hour"), o.getDouble("value"), o.getLong("at"));
        } catch (JSONException e) {
            return null;
        }
    }

    public String error() {
        return prefs.getString(KEY_ERROR, null);
    }

    public static void addListener(Runnable listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(Runnable listener) {
        LISTENERS.remove(listener);
    }

    private static void changed() {
        for (Runnable l : LISTENERS) MAIN.post(l);
    }

    private List<Tap> queue() {
        List<Tap> out = new ArrayList<>();
        String raw = prefs.getString(KEY_QUEUE, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) out.add(Tap.fromJson(arr.getJSONObject(i)));
        } catch (JSONException e) {
            // Unreadable queue: nothing sensible to recover; start empty rather than crash forever.
        }
        return out;
    }

    private static String encode(List<Tap> queue) {
        JSONArray arr = new JSONArray();
        try {
            for (Tap t : queue) arr.put(t.toJson());
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return arr.toString();
    }
}
