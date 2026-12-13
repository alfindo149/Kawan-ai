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

/** Hourly read-only market refresh. Android may defer it for battery/network policy. */
public final class GiaCryptoMarketScheduler {
    private static final String PERIODIC = "gia_crypto_market_hourly";
    private static final String MANUAL = "gia_crypto_market_manual";
    private GiaCryptoMarketScheduler() {}

    public static void ensureScheduled(Context context) {
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED).build();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
            GiaCryptoMarketWorker.class, 1, TimeUnit.HOURS)
            .setConstraints(constraints).addTag("gia_crypto_market").build();
        Context app = context.getApplicationContext();
        WorkManager.getInstance(app).enqueueUniquePeriodicWork(
            PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request);
        if (app.getSharedPreferences("gia_autonomy_local", Context.MODE_PRIVATE)
                .getString("crypto_market_snapshot_v1", "").isEmpty()) refreshNow(app);
    }

    public static void refreshNow(Context context) {
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED).build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(GiaCryptoMarketWorker.class)
            .setConstraints(constraints).addTag("gia_crypto_market").build();
        WorkManager.getInstance(context.getApplicationContext()).enqueueUniqueWork(
            MANUAL, ExistingWorkPolicy.REPLACE, request);
    }
}
