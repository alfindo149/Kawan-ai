package id.gia.assistant;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Read-only public market snapshot. No wallet, keys, or trading capability. */
public final class GiaCryptoMarketWorker extends Worker {
    private static final String PREFS = "gia_autonomy_local";
    private static final String[] IDS = {"bitcoin","ethereum","solana","binancecoin"};
    public GiaCryptoMarketWorker(@NonNull Context context, @NonNull WorkerParameters params) { super(context, params); }

    @NonNull @Override public Result doWork() {
        HttpURLConnection connection = null;
        try {
            String address = "https://api.coingecko.com/api/v3/simple/price"
                + "?ids=bitcoin%2Cethereum%2Csolana%2Cbinancecoin"
                + "&vs_currencies=idr%2Cusd&include_24hr_change=true";
            connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "GIA-Android/1.2");
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) throw new IllegalStateException("Sumber harga merespons HTTP " + code);
            StringBuilder body = new StringBuilder();
            try (InputStream input = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (body.length() + line.length() > 100000) throw new IllegalStateException("Data pasar terlalu besar");
                    body.append(line);
                }
            }
            JSONObject parsed = new JSONObject(body.toString());
            JSONObject snapshot = new JSONObject();
            snapshot.put("provider", "CoinGecko");
            snapshot.put("updatedAt", System.currentTimeMillis());
            JSONObject coins = new JSONObject();
            for (String id : IDS) {
                JSONObject coin = parsed.optJSONObject(id);
                if (coin == null || !coin.has("idr") || !coin.has("usd")) continue;
                JSONObject value = new JSONObject();
                value.put("idr", coin.optDouble("idr", 0));
                value.put("usd", coin.optDouble("usd", 0));
                value.put("change24h", coin.isNull("idr_24h_change") ? JSONObject.NULL : coin.optDouble("idr_24h_change"));
                coins.put(id, value);
            }
            if (coins.length() == 0) throw new IllegalStateException("Data harga kosong atau format berubah");
            snapshot.put("coins", coins);
            SharedPreferences prefs = getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            prefs.edit().putString("crypto_market_snapshot_v1", snapshot.toString())
                .putString("crypto_market_status", "Harga berhasil diperbarui.")
                .apply();
            return Result.success();
        } catch (Exception error) {
            getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString("crypto_market_status", "Pembaruan gagal: " + error.getClass().getSimpleName() + ". Data terakhir tetap disimpan.")
                .apply();
            return Result.retry();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
