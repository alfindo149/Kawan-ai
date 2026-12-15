package id.gia.assistant;

import android.content.Context;
import android.content.SharedPreferences;
import android.webkit.JavascriptInterface;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;
import java.util.Set;

/** Explicit, offline backup bridge for GIA's local data stores. */
public final class GiaBackupBridge {
    private static final String[] STORE_NAMES = {
        "gia_autonomy_local", "gia_control_local", "gia_local_chat_v1"
    };
    private static final int MAX_BACKUP_CHARS = 5 * 1024 * 1024;
    private final Context context;

    public GiaBackupBridge(Context context) {
        this.context = context.getApplicationContext();
    }

    @JavascriptInterface
    public synchronized String exportBackupJson(String webStorageJson) {
        try {
            JSONObject root = new JSONObject();
            root.put("format", "gia-local-backup");
            root.put("version", 1);
            root.put("createdAt", System.currentTimeMillis());
            JSONObject stores = new JSONObject();
            for (String name : STORE_NAMES) {
                SharedPreferences prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE);
                JSONObject values = new JSONObject();
                for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
                    Object value = entry.getValue();
                    if (value instanceof Set) {
                        JSONArray array = new JSONArray();
                        for (Object item : (Set<?>) value) array.put(String.valueOf(item));
                        values.put(entry.getKey(), array);
                    } else if (value != null) {
                        values.put(entry.getKey(), value);
                    }
                }
                stores.put(name, values);
            }
            root.put("stores", stores);
            JSONObject web = new JSONObject(webStorageJson == null ? "{}" : webStorageJson);
            root.put("webStorage", web);
            String result = root.toString();
            if (result.length() > MAX_BACKUP_CHARS) return "";
            return result;
        } catch (Exception e) {
            return "";
        }
    }

    @JavascriptInterface
    public synchronized boolean importBackupJson(String backupJson) {
        if (backupJson == null || backupJson.length() > MAX_BACKUP_CHARS) return false;
        try {
            JSONObject root = new JSONObject(backupJson);
            if (!"gia-local-backup".equals(root.optString("format"))
                    || root.optInt("version", -1) != 1) return false;
            JSONObject stores = root.getJSONObject("stores");
            // Validate all target stores before changing any local preferences.
            for (String name : STORE_NAMES) {
                if (!stores.has(name) || !(stores.get(name) instanceof JSONObject)) return false;
            }
            // Validate every value in every store before changing any local data.
            for (String name : STORE_NAMES) {
                JSONObject values = stores.getJSONObject(name);
                java.util.Iterator<String> keys = values.keys();
                while (keys.hasNext()) {
                    Object value = values.get(keys.next());
                    if (value == JSONObject.NULL || value instanceof String || value instanceof Boolean
                            || value instanceof Integer || value instanceof Long || value instanceof Double) continue;
                    if (value instanceof JSONArray) {
                        JSONArray array = (JSONArray) value;
                        for (int i = 0; i < array.length(); i++) if (!(array.get(i) instanceof String)) return false;
                        continue;
                    }
                    return false;
                }
            }
            for (String name : STORE_NAMES) {
                JSONObject values = stores.getJSONObject(name);
                SharedPreferences prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE);
                SharedPreferences.Editor editor = prefs.edit().clear();
                java.util.Iterator<String> keys = values.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    Object value = values.get(key);
                    if (value == JSONObject.NULL) continue;
                    if (value instanceof String) editor.putString(key, (String) value);
                    else if (value instanceof Boolean) editor.putBoolean(key, (Boolean) value);
                    else if (value instanceof Integer) editor.putInt(key, (Integer) value);
                    else if (value instanceof Long) editor.putLong(key, (Long) value);
                    else if (value instanceof Double) editor.putFloat(key, ((Double) value).floatValue());
                    else if (value instanceof JSONArray) {
                        java.util.HashSet<String> set = new java.util.HashSet<>();
                        JSONArray array = (JSONArray) value;
                        for (int i = 0; i < array.length(); i++) set.add(array.getString(i));
                        editor.putStringSet(key, set);
                    } else return false;
                }
                if (!editor.commit()) return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
