package com.mangaiba.game.storage;

import android.content.Context;
import android.content.SharedPreferences;


public class ScoreStorage {
    private static final String PREF_NAME = "mangaiba_prefs";
    private static final String KEY_HIGH_SCORE = "high_score";
    private static final String KEY_NICKNAME = "player_nickname";

    private final SharedPreferences sharedPreferences;

    public ScoreStorage(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public int getHighScore() {
        return sharedPreferences.getInt(KEY_HIGH_SCORE, 0);
    }

   public boolean updateHighScoreIfGreater(int newScore) {
        int currentHigh = getHighScore();
        if (newScore > currentHigh) {
            sharedPreferences.edit().putInt(KEY_HIGH_SCORE, newScore).apply();
            return true;
        }
        return false;
    }

    public String getPlayerNickname() {
        return sharedPreferences.getString(KEY_NICKNAME, "Player1");
    }

    public void savePlayerNickname(String nickname) {
        if (nickname != null && !nickname.trim().isEmpty()) {
            sharedPreferences.edit().putString(KEY_NICKNAME, nickname.trim()).apply();
        }
    }
}
