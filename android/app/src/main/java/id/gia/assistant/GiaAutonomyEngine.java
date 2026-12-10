package id.gia.assistant;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * First offline foundation for GIA Autonomous.
 *
 * This class creates and stores a daily work plan on the device. It does not
 * execute payments, trades, logins, or network requests. Those actions require
 * separate, explicit approval and separately reviewed integrations.
 */
public final class GiaAutonomyEngine {
    private static final String PREFS = "gia_autonomy_local";
    private static final String KEY_DAY = "plan_day";
    private static final String KEY_TASKS = "plan_tasks";

    private final SharedPreferences prefs;

    public static final class Task {
        public final String id;
        public final String category;
        public final String title;
        public final String detail;
        public final boolean approvalRequired;
        public boolean completed;

        Task(String id, String category, String title, String detail,
             boolean approvalRequired, boolean completed) {
            this.id = id;
            this.category = category;
            this.title = title;
            this.detail = detail;
            this.approvalRequired = approvalRequired;
            this.completed = completed;
        }

        JSONObject toJson() throws JSONException {
            JSONObject value = new JSONObject();
            value.put("id", id);
            value.put("category", category);
            value.put("title", title);
            value.put("detail", detail);
            value.put("approvalRequired", approvalRequired);
            value.put("completed", completed);
            return value;
        }

        static Task fromJson(JSONObject value) {
            return new Task(
                value.optString("id"),
                value.optString("category"),
                value.optString("title"),
                value.optString("detail"),
                value.optBoolean("approvalRequired", false),
                value.optBoolean("completed", false)
            );
        }
    }

    public GiaAutonomyEngine(Context context) {
        prefs = context.getApplicationContext()
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Returns today's locally stored plan, creating it once per local day. */
    public synchronized List<Task> getDailyPlan() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .format(new Date());
        if (!today.equals(prefs.getString(KEY_DAY, ""))) {
            savePlan(today, createStarterPlan());
        }
        return readTasks();
    }

    /** Mark a task complete and persist the change on this device. */
    public synchronized boolean setCompleted(String taskId, boolean completed) {
        List<Task> tasks = getDailyPlan();
        boolean found = false;
        for (Task task : tasks) {
            if (task.id.equals(taskId)) {
                task.completed = completed;
                found = true;
                break;
            }
        }
        if (found) savePlan(prefs.getString(KEY_DAY, ""), tasks);
        return found;
    }

    /** A compact local status summary for the dashboard. */
    public synchronized String getStatusSummary() {
        List<Task> tasks = getDailyPlan();
        int done = 0;
        for (Task task : tasks) if (task.completed) done++;
        return done + " dari " + tasks.size() + " tugas harian selesai";
    }

    private List<Task> createStarterPlan() {
        List<Task> tasks = new ArrayList<>();
        tasks.add(new Task("research", "Riset", "Cari peluang pendapatan",
            "Catat tiga peluang jasa atau proyek digital yang realistis.", false, false));
        tasks.add(new Task("digital", "Bisnis digital", "Siapkan satu contoh produk",
            "Buat contoh konten, desain, atau penawaran jasa untuk calon pelanggan.", false, false));
        tasks.add(new Task("prospect", "Pelanggan", "Susun daftar calon pelanggan",
            "Catat calon pelanggan dan siapkan pesan penawaran. Jangan kirim otomatis.", false, false));
        tasks.add(new Task("crypto", "Analisis kripto", "Amati pasar tanpa transaksi",
            "Catat tren dan risiko. Ini bukan sinyal beli/jual dan tidak mengeksekusi perdagangan.", false, false));
        tasks.add(new Task("finance", "Keuangan", "Perbarui catatan keuangan",
            "Catat pemasukan, biaya, dan hasil yang benar-benar sudah diterima.", false, false));
        return tasks;
    }

    private List<Task> readTasks() {
        List<Task> tasks = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(prefs.getString(KEY_TASKS, "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject value = array.optJSONObject(i);
                if (value != null) tasks.add(Task.fromJson(value));
            }
        } catch (JSONException ignored) {
            // A damaged local plan is safely replaced by the next daily reset.
        }
        return tasks;
    }

    private void savePlan(String day, List<Task> tasks) {
        JSONArray array = new JSONArray();
        for (Task task : tasks) {
            try { array.put(task.toJson()); }
            catch (JSONException ignored) { /* Skip malformed task only. */ }
        }
        prefs.edit()
            .putString(KEY_DAY, day)
            .putString(KEY_TASKS, array.toString())
            .apply();
    }
}
