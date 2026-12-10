package id.gia.assistant;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

/** Schedules GIA's background market and opportunity research. */
public final class GiaResearchScheduler {
    private static final String PERIODIC_NAME = "gia_research_every_12_hours";
    private static final String MANUAL_NAME = "gia_research_manual";
    private GiaResearchScheduler() {}

    public static void ensureScheduled(Context context) {
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();
        PeriodicWorkRequest periodic = new PeriodicWorkRequest.Builder(
            GiaResearchWorker.class, 12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .addTag("gia_research")
            .build();
        Context app = context.getApplicationContext();
        WorkManager.getInstance(app).enqueueUniquePeriodicWork(
            PERIODIC_NAME, ExistingPeriodicWorkPolicy.UPDATE, periodic);
        if (app.getSharedPreferences("gia_autonomy_local", Context.MODE_PRIVATE)
                .getString("research_last_run", "").isEmpty()) runNow(app);
    }

    public static void runNow(Context context) {
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(GiaResearchWorker.class)
            .setConstraints(constraints)
            .addTag("gia_research")
            .build();
        WorkManager.getInstance(context.getApplicationContext()).enqueueUniqueWork(
            MANUAL_NAME, ExistingWorkPolicy.REPLACE, request);
    }
}
