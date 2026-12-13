package id.gia.assistant;

import android.content.Context;
import android.content.SharedPreferences;
import android.webkit.JavascriptInterface;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

/** Local-first work queue and source-backed research notebook for GIA. */
public final class GiaControlBridge {
    private static final String PREFS = "gia_control_local";
    private static final String KEY_WORK = "work_items";
    private static final String KEY_RESEARCH = "research_notes";
    private final SharedPreferences prefs;

    public GiaControlBridge(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(new Date());
    }

    private JSONArray readArray(String key) {
        try { return new JSONArray(prefs.getString(key, "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }

    private void saveArray(String key, JSONArray value) {
        prefs.edit().putString(key, value.toString()).apply();
    }

    private String clean(String value, int max) {
        if (value == null) return "";
        String s = value.trim();
        return s.length() > max ? s.substring(0, max) : s;
    }

    @JavascriptInterface
    public synchronized String getWorkItemsJson() {
        return readArray(KEY_WORK).toString();
    }

    @JavascriptInterface
    public synchronized String addWorkItem(String title, String detail, boolean approvalRequired) {
        String t = clean(title, 120);
        String d = clean(detail, 1200);
        if (t.isEmpty()) return "";
        try {
            JSONObject item = new JSONObject();
            String id = UUID.randomUUID().toString();
            item.put("id", id);
            item.put("title", t);
            item.put("detail", d);
            item.put("status", "pending");
            item.put("approvalRequired", approvalRequired);
            item.put("createdAt", now());
            item.put("updatedAt", now());
            JSONArray a = readArray(KEY_WORK);
            a.put(item);
            saveArray(KEY_WORK, a);
            return id;
        } catch (JSONException e) { return ""; }
    }

    @JavascriptInterface
    public synchronized boolean setWorkItemStatus(String id, String status) {
        if (!"pending".equals(status) && !"approved".equals(status)
                && !"done".equals(status) && !"cancelled".equals(status)) return false;
        JSONArray a = readArray(KEY_WORK);
        boolean found = false;
        for (int i = 0; i < a.length(); i++) {
            JSONObject item = a.optJSONObject(i);
            if (item != null && clean(id, 80).equals(item.optString("id"))) {
                if ("done".equals(status) && item.optBoolean("approvalRequired", false)
                        && !"approved".equals(item.optString("status"))) return false;
                try {
                    item.put("status", status);
                    item.put("updatedAt", now());
                    found = true;
                } catch (JSONException ignored) { return false; }
                break;
            }
        }
        if (found) saveArray(KEY_WORK, a);
        return found;
    }

    @JavascriptInterface
    public synchronized String getResearchNotesJson() {
        return readArray(KEY_RESEARCH).toString();
    }

    /** Saves a user-reviewed source note. This method does not fetch the URL or verify its claims. */
    @JavascriptInterface
    public synchronized boolean addResearchNote(String title, String sourceUrl, String summary, String category) {
        String t = clean(title, 160);
        String u = clean(sourceUrl, 1000);
        String s = clean(summary, 3000);
        String c = clean(category, 60);
        if (t.isEmpty() || s.isEmpty() || !(u.startsWith("https://") || u.startsWith("http://"))) return false;
        try {
            JSONObject note = new JSONObject();
            note.put("id", UUID.randomUUID().toString());
            note.put("title", t);
            note.put("sourceUrl", u);
            note.put("summary", s);
            note.put("category", c.isEmpty() ? "Umum" : c);
            note.put("savedAt", now());
            JSONArray a = readArray(KEY_RESEARCH);
            a.put(note);
            saveArray(KEY_RESEARCH, a);
            return true;
        } catch (JSONException e) { return false; }
    }

    @JavascriptInterface
    public synchronized String getControlSummary() {
        JSONArray work = readArray(KEY_WORK);
        JSONArray research = readArray(KEY_RESEARCH);
        int pending = 0, approved = 0, done = 0;
        for (int i = 0; i < work.length(); i++) {
            JSONObject item = work.optJSONObject(i);
            if (item == null) continue;
            String status = item.optString("status");
            if ("pending".equals(status)) pending++;
            else if ("approved".equals(status)) approved++;
            else if ("done".equals(status)) done++;
        }
        try {
            JSONObject out = new JSONObject();
            out.put("pending", pending);
            out.put("approved", approved);
            out.put("done", done);
            out.put("researchNotes", research.length());
            return out.toString();
        } catch (JSONException e) { return "{}"; }
    }
}
