package app.toketrope;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.OutOfQuotaPolicy;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Drains the tap queue, oldest first, while there is a network. Any failure keeps the tap
 * queued and schedules another attempt with exponential backoff; the sheet's duplicate check
 * makes repeated delivery of the same tap harmless.
 */
public final class SyncWorker extends Worker {

    private static final String UNIQUE_NAME = "sync";

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    /** Run now (or as soon as there is a network). Replaces any attempt waiting in backoff. */
    public static void enqueue(Context context) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.REPLACE, request);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        TapStore store = new TapStore(context);
        if (BuildConfig.ENDPOINT.isEmpty()) {
            store.fail("endpoint not configured");
            return Result.failure();
        }
        SheetClient client = new SheetClient(BuildConfig.ENDPOINT, BuildConfig.TOKEN);

        Tap tap;
        while ((tap = store.peek()) != null && !isStopped()) {
            SheetClient.Response response;
            try {
                response = client.send(tap);
            } catch (IOException e) {
                store.fail(e.getMessage() == null ? "no connection" : e.getMessage());
                return Result.retry();
            }
            if (!response.ok) {
                store.fail(response.error == null ? "sheet refused" : response.error);
                return Result.retry();
            }
            store.confirm(tap, response.value);
            TokeWidget.refresh(context);
        }
        return Result.success();
    }
}
