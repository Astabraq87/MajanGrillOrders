package com.example.majangrill;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Reads the Omani Rial exchange rate from a public web service so the total can
 * also be shown in Dollars. No order data is sent, only the rate is asked for.
 */
public final class ExchangeRateService {

    /** Rates with the Omani Rial as the base currency. */
    private static final String ENDPOINT = "https://open.er-api.com/v6/latest/OMR";

    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 5000;

    /** Returned to the activity once the background thread has finished. */
    public interface Callback {
        void onRate(double rialsToDollars);

        void onUnavailable(String reason);
    }

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    /** Asks for the rate on a background thread, because Android forbids network work on the main one. */
    public void fetchUsdRate(final Callback callback) {
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final double rate = readUsdRate();
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onRate(rate);
                        }
                    });
                } catch (final Exception e) {
                    final String reason = e.getClass().getSimpleName();
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onUnavailable(reason);
                        }
                    });
                }
            }
        });
    }

    /** Opens the connection, reads the reply and hands the body to the parser. */
    private double readUsdRate() throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(ENDPOINT).openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);

            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IllegalStateException("the service answered " + status);
            }

            StringBuilder body = new StringBuilder();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"));
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            } finally {
                reader.close();
            }
            return usdRateFromJson(body.toString());
        } finally {
            connection.disconnect();
        }
    }

    /** Pulls the Dollar rate out of the reply. Static and Android free, so a test can call it. */
    public static double usdRateFromJson(String json) throws Exception {
        JSONObject root = new JSONObject(json);
        if (!"success".equals(root.optString("result"))) {
            throw new IllegalStateException("the service reported a failure");
        }
        JSONObject rates = root.getJSONObject("rates");
        double rate = rates.getDouble("USD");
        if (rate <= 0) {
            throw new IllegalStateException("the rate was not a positive number");
        }
        return rate;
    }

    /** Converts an amount in Rials using a rate the service supplied. */
    public static double toDollars(double rials, double rialsToDollars) {
        return rials * rialsToDollars;
    }

    /** Lets the activity shut the background thread down in onDestroy. */
    public void shutdown() {
        worker.shutdownNow();
    }
}
