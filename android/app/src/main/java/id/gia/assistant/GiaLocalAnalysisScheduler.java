package id.gia.assistant;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

public final class GiaLocalAnalysisScheduler {
    private static final String WORK_NAME = "gia_local_offline_analysis";
    private GiaLocalAnalysisScheduler() {}

    public static void runWhenSafe(Context context) {
        Constraints constraints = new Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .setRequiresDeviceIdle(true)
            .build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(GiaLocalAnalysisWorker.class)
            .setConstraints(constraints)
            .addTag("gia_local_analysis")
            .build();
        WorkManager.getInstance(context.getApplicationContext()).enqueueUniqueWork(
            WORK_NAME, ExistingWorkPolicy.REPLACE, request);
    }
}
