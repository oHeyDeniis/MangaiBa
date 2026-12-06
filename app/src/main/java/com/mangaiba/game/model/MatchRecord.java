package com.mangaiba.game.model;

public class MatchRecord {
    private String playerNickname;
    private String matchDate;
    private int score;
    private int durationSeconds;
    private boolean isNewRecord;

    public MatchRecord(String playerNickname, String matchDate, int score, int durationSeconds, boolean isNewRecord) {
        this.playerNickname = playerNickname;
        this.matchDate = matchDate;
        this.score = score;
        this.durationSeconds = durationSeconds;
        this.isNewRecord = isNewRecord;
    }

    public String getPlayerNickname() { return playerNickname; }
    public String getMatchDate() { return matchDate; }
    public int getScore() { return score; }
    public int getDurationSeconds() { return durationSeconds; }
    public boolean isNewRecord() { return isNewRecord; }
}
