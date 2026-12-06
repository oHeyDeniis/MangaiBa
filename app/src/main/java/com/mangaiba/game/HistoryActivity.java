package com.mangaiba.game;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.mangaiba.game.model.MatchRecord;
import com.mangaiba.game.network.ApiService;
import com.mangaiba.game.ui.MatchHistoryAdapter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerHistory;
    private MatchHistoryAdapter adapter;
    private ProgressBar progressBar;
    private TextView txtStatusMessage;

    private final List<MatchRecord> allFetchedRecords = new ArrayList<>();
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        apiService = new ApiService();

        recyclerHistory = findViewById(R.id.recyclerHistory);
        progressBar = findViewById(R.id.progressHistory);
        txtStatusMessage = findViewById(R.id.txtStatusMessage);
        Button btnTopTen = findViewById(R.id.btnTopTen);
        Button btnRecentTen = findViewById(R.id.btnRecentTen);
        Button btnBackHome = findViewById(R.id.btnBackHome);

        recyclerHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MatchHistoryAdapter();
        recyclerHistory.setAdapter(adapter);

        btnTopTen.setOnClickListener(v -> showTopTenScores());
        btnRecentTen.setOnClickListener(v -> showRecentTenMatches());
        btnBackHome.setOnClickListener(v -> finish());

        loadHistoryFromWebService();
    }

    private void loadHistoryFromWebService() {
        progressBar.setVisibility(View.VISIBLE);
        txtStatusMessage.setVisibility(View.GONE);

        apiService.fetchMatchRecords(new ApiService.GetCallback() {
            @Override
            public void onSuccess(List<MatchRecord> records) {
                progressBar.setVisibility(View.GONE);
                allFetchedRecords.clear();
                allFetchedRecords.addAll(records);

                if (allFetchedRecords.isEmpty()) {
                    txtStatusMessage.setText("No match records found on the server.");
                    txtStatusMessage.setVisibility(View.VISIBLE);
                } else {
                    showTopTenScores();
                }
            }

            @Override
            public void onError(String errorMessage) {
                progressBar.setVisibility(View.GONE);
                txtStatusMessage.setText("Failed to load history: " + errorMessage);
                txtStatusMessage.setVisibility(View.VISIBLE);
            }
        });
    }


    private void showTopTenScores() {
        if (allFetchedRecords.isEmpty()) return;
        List<MatchRecord> sortedByScore = new ArrayList<>(allFetchedRecords);
        sortedByScore.sort((a, b) -> Integer.compare(b.getScore(), a.getScore()));
        List<MatchRecord> topTen = sortedByScore.subList(0, Math.min(10, sortedByScore.size()));
        adapter.updateRecords(topTen, true);
    }


    private void showRecentTenMatches() {
        if (allFetchedRecords.isEmpty()) return;
        List<MatchRecord> reversedList = new ArrayList<>(allFetchedRecords);
        Collections.reverse(reversedList);
        List<MatchRecord> recentTen = reversedList.subList(0, Math.min(10, reversedList.size()));
        adapter.updateRecords(recentTen, false);
    }
}
