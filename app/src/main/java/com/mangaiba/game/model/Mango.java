package com.mangaiba.game.model;

public class Mango {
    public static final int STATE_HANGING = 0;
    public static final int STATE_FALLING = 1;
    public static final int STATE_SMASHED = 2;
    public static final int STATE_CAUGHT = 3;

    private float posX;
    private float posY;
    private float radius;
    private float velocityY;
    private int state;
    private long smashTimestamp;

    public Mango(float posX, float posY, float radius) {
        this.posX = posX;
        this.posY = posY;
        this.radius = radius;
        this.velocityY = 0f;
        this.state = STATE_HANGING;
        this.smashTimestamp = 0L;
    }

    public float getPosX() { return posX; }
    public void setPosX(float posX) { this.posX = posX; }

    public float getPosY() { return posY; }
    public void setPosY(float posY) { this.posY = posY; }

    public float getRadius() { return radius; }

    public float getVelocityY() { return velocityY; }
    public void setVelocityY(float velocityY) { this.velocityY = velocityY; }

    public int getState() { return state; }
    public void setState(int state) { this.state = state; }

    public long getSmashTimestamp() { return smashTimestamp; }
    public void setSmashTimestamp(long smashTimestamp) { this.smashTimestamp = smashTimestamp; }
}
