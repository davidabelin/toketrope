package app.toketrope;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.RemoteViews;

/** Home-screen button. Same code path as the app; shows the last recording underneath. */
public final class TokeWidget extends AppWidgetProvider {

    static final String ACTION_TOKE = "app.toketrope.TOKE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_TOKE.equals(intent.getAction())) {
            Vibrator vibrator = context.getSystemService(Vibrator.class);
            if (vibrator != null) vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK));
            Toketrope.record(context);
            refresh(context);
            return;
        }
        super.onReceive(context, intent);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, build(context));
    }

    /** Redraws every instance; called after a tap and after the sheet confirms. */
    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, TokeWidget.class));
        if (ids.length > 0) manager.updateAppWidget(ids, build(context));
    }

    private static RemoteViews build(Context context) {
        TapStore store = new TapStore(context);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_toke);

        Intent toke = new Intent(context, TokeWidget.class).setAction(ACTION_TOKE);
        PendingIntent pending = PendingIntent.getBroadcast(
                context, 0, toke, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        views.setOnClickPendingIntent(R.id.widget_toke, pending);

        String status;
        TapStore.Confirmed last = store.last();
        if (store.pending() > 0) status = context.getString(R.string.widget_saving);
        else if (last != null) status = Labels.hour(last.hour) + " · " + Labels.day(last.date);
        else status = context.getString(R.string.app_name);
        views.setTextViewText(R.id.widget_status, status);
        return views;
    }
}
