package com.mangaiba.game.network;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.mangaiba.game.model.MatchRecord;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class ApiService {
    private static final String TAG = "MangaibaApiService";

    private static final String BASE_URL = "http://192.168.0.6:3000/api/v1/matches";

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface PostCallback {
        void onComplete(boolean success);
    }

    public interface GetCallback {
        void onSuccess(List<MatchRecord> records);
        void onError(String errorMessage);
    }


    public void postMatchRecord(MatchRecord record, PostCallback callback) {
        executorService.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(BASE_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                connection.setRequestProperty("Accept", "application/json");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setDoOutput(true);

                // Monta o objeto JSON da partida
                JSONObject jsonPayload = new JSONObject();
                jsonPayload.put("playerNickname", record.getPlayerNickname());
                jsonPayload.put("matchDate", record.getMatchDate());
                jsonPayload.put("score", record.getScore());
                jsonPayload.put("durationSeconds", record.getDurationSeconds());
                jsonPayload.put("isNewRecord", record.isNewRecord());

                String jsonString = jsonPayload.toString();
                Log.d(TAG, "POST Request JSON: " + jsonString);

                try (OutputStream os = connection.getOutputStream()) {
                    byte[] input = jsonString.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int responseCode = connection.getResponseCode();
                Log.d(TAG, "POST Response Code: " + responseCode);

                boolean isSuccess = (responseCode >= 200 && responseCode < 300);
                mainHandler.post(() -> {
                    if (callback != null) callback.onComplete(isSuccess);
                });

            } catch (Exception e) {
                Log.e(TAG, "Error sending POST request", e);
                mainHandler.post(() -> {
                    if (callback != null) callback.onComplete(false);
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }


    public void fetchMatchRecords(GetCallback callback) {
        executorService.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(BASE_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setRequestProperty("Accept", "application/json");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                int responseCode = connection.getResponseCode();
                Log.d(TAG, "GET Response Code: " + responseCode);

                if (responseCode >= 200 && responseCode < 300) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)
                    );
                    StringBuilder responseBuilder = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        responseBuilder.append(line);
                    }
                    reader.close();

                    String rawJson = responseBuilder.toString();
                    Log.d(TAG, "GET Response JSON: " + rawJson);

                    JSONArray jsonArray = new JSONArray(rawJson);
                    List<MatchRecord> parsedList = new ArrayList<>();

                    for (int i = 0; i < jsonArray.length(); i++) {
                        JSONObject obj = jsonArray.getJSONObject(i);
                        String nickname = obj.optString("playerNickname", "Unknown");
                        String date = obj.optString("matchDate", "-");
                        int score = obj.optInt("score", 0);
                        int duration = obj.optInt("durationSeconds", 0);
                        boolean newRecord = obj.optBoolean("isNewRecord", false);

                        parsedList.add(new MatchRecord(nickname, date, score, duration, newRecord));
                    }

                    mainHandler.post(() -> callback.onSuccess(parsedList));
                } else {
                    mainHandler.post(() -> callback.onError("Server error: HTTP " + responseCode));
                }

            } catch (Exception e) {
                Log.e(TAG, "Error fetching GET records", e);
                mainHandler.post(() -> callback.onError("Connection failed. Check internet access."));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }
}
