package app.toketrope;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Sends one tap to the Apps Script web app and reads its JSON answer. */
final class SheetClient {

    static final class Response {
        final boolean ok;
        final boolean duplicate;
        final boolean retry;
        final double value;
        final String error;

        Response(boolean ok, boolean duplicate, boolean retry, double value, String error) {
            this.ok = ok;
            this.duplicate = duplicate;
            this.retry = retry;
            this.value = value;
            this.error = error;
        }
    }

    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 40_000;

    private final String endpoint;
    private final String token;

    SheetClient(String endpoint, String token) {
        this.endpoint = endpoint;
        this.token = token;
    }

    /** Network or protocol trouble throws IOException (worth retrying); the sheet's verdict is returned. */
    Response send(Tap tap) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(endpoint).openConnection();
        try {
            c.setConnectTimeout(CONNECT_TIMEOUT_MS);
            c.setReadTimeout(READ_TIMEOUT_MS);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setInstanceFollowRedirects(true); // Apps Script answers with a 302 to the script output
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] body = tap.requestBody(token).getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = c.getOutputStream()) {
                out.write(body);
            }
            int status = c.getResponseCode();
            if (status / 100 != 2) throw new IOException("HTTP " + status);
            return parse(readAll(c.getInputStream()));
        } finally {
            c.disconnect();
        }
    }

    static Response parse(String text) throws IOException {
        try {
            JSONObject o = new JSONObject(text);
            return new Response(
                    o.optBoolean("ok", false),
                    o.optBoolean("duplicate", false),
                    o.optBoolean("retry", true),
                    o.optDouble("value", Double.NaN),
                    o.optString("error", null));
        } catch (JSONException e) {
            throw new IOException("unexpected response");
        }
    }

    private static String readAll(InputStream in) throws IOException {
        try (InputStream s = in) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int n;
            while ((n = s.read(chunk)) != -1) buf.write(chunk, 0, n);
            return buf.toString("UTF-8");
        }
    }
}
