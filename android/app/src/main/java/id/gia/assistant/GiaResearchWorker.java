package id.gia.assistant;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class GiaResearchWorker extends Worker {
    private static final String PREFS = "gia_autonomy_local";
    private static final String KEY_REPORTS = "research_reports_v1";
    private static final String CHANNEL = "gia_research";
    private static final String[] QUERIES = {
        "peluang jasa kelistrikan Cilacap Jawa Tengah instalasi listrik proyek",
        "peluang usaha digital UMKM Indonesia",
        "freelance desain konten digital Indonesia",
        "risiko regulasi aset kripto Indonesia"
    };

    public GiaResearchWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull @Override public Result doWork() {
        try {
            List<JSONObject> found = new ArrayList<>();
            Set<String> links = new HashSet<>();
            for (String query : QUERIES) {
                if (isStopped()) return Result.retry();
                fetchFeed(query, found, links);
            }
            String customQuery = getInputData().getString("custom_query");
            if (customQuery != null && !customQuery.trim().isEmpty()) {
                if (isStopped()) return Result.retry();
                fetchFeed(customQuery.trim(), found, links);
            }
            JSONArray old = new JSONArray(getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_REPORTS, "[]"));
            JSONArray merged = new JSONArray();
            for (int i = 0; i < Math.min(old.length(), 25); i++) {
                JSONObject item = old.optJSONObject(i);
                if (item != null && !links.contains(item.optString("link"))) merged.put(item);
            }
            for (JSONObject item : found) merged.put(item);
            while (merged.length() > 40) {
                JSONArray trimmed = new JSONArray();
                for (int i = 1; i < merged.length(); i++) trimmed.put(merged.get(i));
                merged = trimmed;
            }
            getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_REPORTS, merged.toString())
                .putString("research_last_run", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()))
                .putString("research_last_status", found.isEmpty() ? "Tidak ada artikel baru yang berhasil diambil." : found.size() + " artikel baru tersimpan.")
                .apply();
            GiaLocalAnalysisScheduler.runWhenSafe(getApplicationContext());
            if (!found.isEmpty()) notifyUser(found.size());
            return Result.success();
        } catch (Exception e) {
            getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString("research_last_status", "Riset gagal: " + e.getClass().getSimpleName()).apply();
            return Result.retry();
        }
    }

    private void fetchFeed(String query, List<JSONObject> output, Set<String> links) throws Exception {
        String address = Uri.parse("https://news.google.com/rss/search")
            .buildUpon().appendQueryParameter("q", query)
            .appendQueryParameter("hl", "id").appendQueryParameter("gl", "ID")
            .appendQueryParameter("ceid", "ID:id").build().toString();
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("User-Agent", "GIA-Android/1.0");
        try {
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) return;
            XmlPullParser parser = XmlPullParserFactory.newInstance().newPullParser();
            try (InputStream input = connection.getInputStream()) {
                parser.setInput(input, "UTF-8");
                boolean insideItem = false;
                String title = "", link = "", pubDate = "", source = "", tag = "";
                int event;
                while ((event = parser.next()) != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG) {
                        tag = parser.getName();
                        if ("item".equals(tag)) {
                            insideItem = true; title = ""; link = ""; pubDate = ""; source = "";
                        } else if (insideItem && "source".equals(tag)) {
                            source = parser.nextText();
                        } else if (insideItem && ("title".equals(tag) || "link".equals(tag) || "pubDate".equals(tag))) {
                            String value = parser.nextText();
                            if ("title".equals(tag)) title = value;
                            if ("link".equals(tag)) link = value;
                            if ("pubDate".equals(tag)) pubDate = value;
                        }
                    } else if (event == XmlPullParser.END_TAG && "item".equals(parser.getName()) && insideItem) {
                        insideItem = false;
                        if (!title.trim().isEmpty() && !link.trim().isEmpty() && links.add(link)) {
                            JSONObject item = new JSONObject();
                            item.put("title", title.trim());
                            item.put("link", link.trim());
                            item.put("published", pubDate.trim());
                            item.put("source", source.trim().isEmpty() ? "Google News RSS" : source.trim());
                            item.put("query", query);
                            item.put("savedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()));
                            output.add(item);
                        }
                    }
                }
            }
        } finally {
            connection.disconnect();
        }
    }

    private void notifyUser(int count) {
        Context context = getApplicationContext();
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(new NotificationChannel(CHANNEL, "Riset GIA", NotificationManager.IMPORTANCE_DEFAULT));
        }
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(context.getApplicationInfo().icon)
            .setContentTitle("Riset GIA selesai")
            .setContentText(count + " artikel baru tersimpan untuk dianalisis.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        manager.notify(4102, notification.build());
    }
}
