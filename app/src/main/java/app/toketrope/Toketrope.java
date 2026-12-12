package app.toketrope;

import android.content.Context;

import java.time.Instant;

/** The one thing the app does. Shared by the screen and the widget. */
final class Toketrope {

    private Toketrope() {
    }

    /** Records a tap right now: durable on disk first, delivered to the sheet as soon as possible. */
    static Tap record(Context context) {
        Tap tap = Tap.at(Instant.now());
        new TapStore(context).enqueue(tap);
        SyncWorker.enqueue(context);
        return tap;
    }
}
