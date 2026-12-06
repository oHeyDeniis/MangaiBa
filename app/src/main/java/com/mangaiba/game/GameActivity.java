package com.mangaiba.game;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.mangaiba.game.model.MatchRecord;
import com.mangaiba.game.network.ApiService;
import com.mangaiba.game.storage.ScoreStorage;
import com.mangaiba.game.ui.GameView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class GameActivity extends AppCompatActivity {
    private static final int MATCH_DURATION_SECONDS = 60;
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private GameView gameView;
    private TextView txtCurrentScore;
    private TextView txtTimeRemaining;
    private TextView txtModeStatus;
    private GameView.GameMode gameMode = GameView.GameMode.STANDARD;
    private ScoreStorage scoreStorage;
    private ApiService apiService;
    private long accumulatedMillis;
    private long activeStartedAt;
    private boolean running;
    private boolean foreground;
    private boolean quitDialogOpen;

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            if (!running || activeStartedAt == 0L) return;
            int elapsedSeconds = (int) (elapsedMillis() / 1000L);
            if (gameMode == GameView.GameMode.STANDARD) {
                int secondsLeft = Math.max(0, MATCH_DURATION_SECONDS - elapsedSeconds);
                txtTimeRemaining.setText("Tempo: " + secondsLeft + "s");
                if (secondsLeft == 0) {
                    finishMatch(true, "Tempo encerrado!");
                    return;
                }
            } else {
                txtTimeRemaining.setText("Tempo: " + elapsedSeconds + "s");
            }
            clockHandler.postDelayed(this, 250L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);
        scoreStorage = new ScoreStorage(this);
        apiService = new ApiService();
        gameView = findViewById(R.id.gameView);
        txtCurrentScore = findViewById(R.id.txtCurrentScore);
        txtTimeRemaining = findViewById(R.id.txtTimeRemaining);
        txtModeStatus = findViewById(R.id.txtModeStatus);
        Button btnQuitMatch = findViewById(R.id.btnQuitMatch);

        String difficulty = getIntent().getStringExtra("DIFFICULTY");
        if (difficulty != null) gameView.setDifficulty(GameView.Difficulty.valueOf(difficulty));
        String mode = getIntent().getStringExtra("GAME_MODE");
        if (mode != null) gameMode = GameView.GameMode.valueOf(mode);
        gameView.setGameMode(gameMode);
        gameView.setGameEventListener(new GameView.GameEventListener() {
            @Override
            public void onScoreUpdated(int newScore) {
                txtCurrentScore.setText("Pontos: " + newScore);
            }

            @Override
            public void onFeedbackMessage(String message, int color) {
                // O feedback principal é desenhado no Canvas da GameView
            }

            @Override
            public void onModeStatusChanged(String status) {
                txtModeStatus.setText(status);
            }

            @Override
            public void onGameFinished(boolean won, String reason) {
                finishMatch(won, reason);
            }
        });
        btnQuitMatch.setOnClickListener(v -> showQuitConfirmationDialog());
        startNewMatch();
    }

    private long elapsedMillis() {
        return accumulatedMillis + (activeStartedAt == 0L ? 0L : SystemClock.elapsedRealtime() - activeStartedAt);
    }

    private void pauseClocks() {
        clockHandler.removeCallbacks(clockTick);
        if (activeStartedAt != 0L) {
            accumulatedMillis += SystemClock.elapsedRealtime() - activeStartedAt;
            activeStartedAt = 0L;
        }
        gameView.pauseGame();
    }

    private void resumeClocks() {
        if (!running || !foreground || quitDialogOpen || activeStartedAt != 0L) return;
        activeStartedAt = SystemClock.elapsedRealtime();
        gameView.resumeGame();
        clockHandler.post(clockTick);
    }

    private void startNewMatch() {
        clockHandler.removeCallbacks(clockTick);
        accumulatedMillis = 0L;
        activeStartedAt = 0L;
        running = true;
        txtCurrentScore.setText("Pontos: 0");
        txtTimeRemaining.setText(gameMode == GameView.GameMode.STANDARD ? "Tempo: 60s" : "Tempo: 0s");
        txtModeStatus.setText(gameMode == GameView.GameMode.SPEEDRUN ? "Preparando pedras..." :
                gameMode == GameView.GameMode.THROW_TIMER ? "Tempo para acertar: 5s" : "Modo padrão");
        gameView.startGame();
        if (!foreground) gameView.pauseGame();
        resumeClocks();
    }

    private void finishMatch(boolean won, String reason) {
        if (!running) return;
        pauseClocks();
        running = false;
        gameView.stopGame();
        int elapsedSeconds = (int) (accumulatedMillis / 1000L);
        int finalScore = gameView.getCurrentScore();
        boolean isNewRecord = scoreStorage.updateHighScoreIfGreater(finalScore);
        String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        MatchRecord record = new MatchRecord(scoreStorage.getPlayerNickname(), currentDate,
                finalScore, elapsedSeconds, isNewRecord);

        // Envia partida ao WebService via POST (continua funcionando mesmo offline)
        apiService.postMatchRecord(record, success -> {
            if (!success) Toast.makeText(this, "Sem conexão: recorde salvo no aparelho.", Toast.LENGTH_SHORT).show();
        });

        String message = reason + "\nPontuação final: " + finalScore + " pts";
        if (gameMode != GameView.GameMode.STANDARD) message += "\nTempo: " + elapsedSeconds + "s";
        if (isNewRecord) message += "\nNovo recorde!";
        String title = gameMode == GameView.GameMode.STANDARD ? "Fim de partida!" : won ? "Você venceu!" : "Fim de jogo";
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton("Jogar novamente", (dialog, which) -> startNewMatch())
                .setNegativeButton("Voltar ao início", (dialog, which) -> finish())
                .show();
    }

    private void showQuitConfirmationDialog() {
        if (!running || quitDialogOpen) return;
        quitDialogOpen = true;
        pauseClocks();
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Sair da partida?")
                .setMessage("O progresso desta partida não será salvo.")
                .setPositiveButton("Sim, sair", (d, which) -> {
                    running = false;
                    gameView.stopGame();
                    finish();
                })
                .setNegativeButton("Continuar jogando", null)
                .create();
        dialog.setOnDismissListener(d -> {
            quitDialogOpen = false;
            resumeClocks();
        });
        dialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        foreground = true;
        resumeClocks();
    }

    @Override
    protected void onPause() {
        foreground = false;
        pauseClocks();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        clockHandler.removeCallbacks(clockTick);
        gameView.stopGame();
        super.onDestroy();
    }
}
