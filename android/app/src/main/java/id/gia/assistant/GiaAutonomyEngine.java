package id.gia.assistant;

import android.content.Context;
import android.content.SharedPreferences;
import android.webkit.JavascriptInterface;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Offline task planner and local persistence bridge for GIA. */
public final class GiaAutonomyEngine {
    private static final String PREFS = "gia_autonomy_local";
    private static final String KEY_DAY = "plan_day";
    private static final String KEY_TASKS = "plan_tasks";
    private final SharedPreferences prefs;
    private final Context context;

    public static final class Task {
        public final String id, category, title, detail;
        public final boolean approvalRequired;
        public boolean completed;

        Task(String id, String category, String title, String detail,
             boolean approvalRequired, boolean completed) {
            this.id=id; this.category=category; this.title=title; this.detail=detail;
            this.approvalRequired=approvalRequired; this.completed=completed;
        }

        JSONObject toJson() throws JSONException {
            JSONObject v=new JSONObject();
            v.put("id",id); v.put("category",category); v.put("title",title);
            v.put("detail",detail); v.put("approvalRequired",approvalRequired);
            v.put("completed",completed);
            return v;
        }
        static Task fromJson(JSONObject v) {
            return new Task(v.optString("id"),v.optString("category"),
                v.optString("title"),v.optString("detail"),
                v.optBoolean("approvalRequired",false),v.optBoolean("completed",false));
        }
    }

    public GiaAutonomyEngine(Context context) {
        this.context=context.getApplicationContext();
        prefs=this.context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());
    }

    public synchronized List<Task> getDailyPlan() {
        String day=today();
        if (!day.equals(prefs.getString(KEY_DAY,""))) savePlan(day,starterPlan());
        return readTasks();
    }

    @JavascriptInterface
    public synchronized String getDailyPlanJson() {
        JSONArray a=new JSONArray();
        for(Task t:getDailyPlan()) try { a.put(t.toJson()); } catch(JSONException ignored) {}
        return a.toString();
    }

    @JavascriptInterface
    public synchronized boolean setCompleted(String taskId, boolean completed) {
        List<Task> tasks=getDailyPlan();
        boolean found=false;
        for(Task t:tasks) if(t.id.equals(taskId)){t.completed=completed;found=true;break;}
        if(found) savePlan(prefs.getString(KEY_DAY,""),tasks);
        return found;
    }

    @JavascriptInterface
    public synchronized String getStatusSummary() {
        List<Task> tasks=getDailyPlan(); int done=0;
        for(Task t:tasks) if(t.completed) done++;
        return done+" dari "+tasks.size()+" tugas selesai";
    }

    /** Whitelisted JSON storage shared with the local WebView dashboard and backup. */
    @JavascriptInterface
    public synchronized String getDashboardData(String key) {
        if (!"finance".equals(key) && !"notes".equals(key) && !"tasks".equals(key)) return "";
        return prefs.getString("dashboard_" + key + "_v1", "");
    }

    @JavascriptInterface
    public synchronized boolean setDashboardData(String key, String json) {
        if (!"finance".equals(key) && !"notes".equals(key) && !"tasks".equals(key)) return false;
        if (json == null || json.length() > 1_000_000) return false;
        try {
            new JSONArray(json);
            return prefs.edit().putString("dashboard_" + key + "_v1", json).commit();
        } catch (JSONException invalid) {
            return false;
        }
    }

    @JavascriptInterface
    public synchronized String getResearchReportJson() {
        return prefs.getString("research_reports_v1", "[]");
    }

    @JavascriptInterface
    public synchronized String getResearchStatusJson() {
        JSONObject value = new JSONObject();
        try {
            value.put("lastRun", prefs.getString("research_last_run", "Belum pernah"));
            value.put("status", prefs.getString("research_last_status", "Menunggu jadwal riset pertama"));
            value.put("aiSummary", prefs.getString("research_ai_summary", ""));
            value.put("aiStatus", prefs.getString("research_ai_status", "Analisis lokal menunggu laporan dan kondisi perangkat aman."));
            value.put("aiSummaryAt", prefs.getString("research_ai_summary_at", ""));
        } catch (JSONException ignored) {}
        return value.toString();
    }

    @JavascriptInterface
    public void runResearchNow() { GiaResearchScheduler.runNow(context); }

    @JavascriptInterface
    public void ensureResearchSchedule() { GiaResearchScheduler.ensureScheduled(context); }

    private List<Task> starterPlan() {
        List<Task> a=new ArrayList<>();
        a.add(new Task("research","Riset","Cari peluang pendapatan","Catat tiga peluang jasa atau proyek digital yang realistis.",false,false));
        a.add(new Task("digital","Bisnis digital","Siapkan satu contoh produk","Buat contoh konten, desain, atau penawaran jasa untuk calon pelanggan.",false,false));
        a.add(new Task("prospect","Pelanggan","Susun daftar calon pelanggan","Catat calon pelanggan dan siapkan pesan penawaran. Jangan kirim otomatis.",false,false));
        a.add(new Task("crypto","Analisis kripto","Amati pasar tanpa transaksi","Catat tren dan risiko. Bukan sinyal beli/jual dan tidak mengeksekusi perdagangan.",false,false));
        a.add(new Task("finance","Keuangan","Perbarui catatan keuangan","Catat pemasukan, biaya, dan hasil yang benar-benar sudah diterima.",false,false));
        return a;
    }

    private List<Task> readTasks() {
        List<Task> a=new ArrayList<>();
        try {
            JSONArray values=new JSONArray(prefs.getString(KEY_TASKS,"[]"));
            for(int i=0;i<values.length();i++){
                JSONObject v=values.optJSONObject(i); if(v!=null)a.add(Task.fromJson(v));
            }
        } catch(JSONException ignored) {}
        return a;
    }

    private void savePlan(String day,List<Task> tasks) {
        JSONArray a=new JSONArray();
        for(Task t:tasks) try{a.put(t.toJson());}catch(JSONException ignored){}
        prefs.edit().putString(KEY_DAY,day).putString(KEY_TASKS,a.toString()).apply();
    }
}
