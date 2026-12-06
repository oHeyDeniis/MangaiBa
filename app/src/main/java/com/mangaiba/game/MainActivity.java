package com.mangaiba.game;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.view.View;
import android.widget.AdapterView;

import androidx.appcompat.app.AppCompatActivity;

import com.mangaiba.game.storage.ScoreStorage;
public class MainActivity extends AppCompatActivity {

    private ScoreStorage scoreStorage;
    private TextView txtHighScore;
    private EditText edtNickname;
    private Spinner spinnerDifficulty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        scoreStorage = new ScoreStorage(this);

        txtHighScore = findViewById(R.id.txtHighScore);
        edtNickname = findViewById(R.id.edtNickname);
        spinnerDifficulty = findViewById(R.id.spinnerDifficulty);
        Button btnStartGame = findViewById(R.id.btnStartGame);
        Button btnHistory = findViewById(R.id.btnHistory);

        edtNickname.setText(scoreStorage.getPlayerNickname());

        String[] difficulties = {"Fácil", "Médio", "Difícil", "Extremo"};
        String[] difficultyValues = {"EASY", "MEDIUM", "HARD", "EXTREME"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, difficulties
        );
        spinnerDifficulty.setAdapter(adapter);
        spinnerDifficulty.setSelection(1); // MEDIUM por padrão

        Spinner spinnerGameMode = findViewById(R.id.spinnerGameMode);
        TextView modeDescription = findViewById(R.id.txtModeDescription);
        String[] modes = {"Padrão", "Speedrun", "Tempo de arremesso"};
        String[] modeValues = {"STANDARD", "SPEEDRUN", "THROW_TIMER"};
        String[] descriptions = {
                "Faça o máximo de pontos em 60 segundos.",
                "Derrube todas as mangas para renovar as pedras. A partida termina quando elas acabarem.",
                "Acerte uma manga a cada 5 segundos. Pedras lançadas antes do fim do tempo continuam em voo."
        };
        spinnerGameMode.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, modes));
        spinnerGameMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                modeDescription.setText(descriptions[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        btnStartGame.setOnClickListener(v -> {
            String nickname = edtNickname.getText().toString().trim();
            scoreStorage.savePlayerNickname(nickname);

            Intent intent = new Intent(MainActivity.this, GameActivity.class);
            intent.putExtra("DIFFICULTY", difficultyValues[spinnerDifficulty.getSelectedItemPosition()]);
            intent.putExtra("GAME_MODE", modeValues[spinnerGameMode.getSelectedItemPosition()]);
            startActivity(intent);
        });

        btnHistory.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        int highScore = scoreStorage.getHighScore();
        txtHighScore.setText(getString(R.string.high_score_label, highScore));
    }
}
