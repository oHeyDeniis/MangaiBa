package com.mangaiba.game.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.mangaiba.game.R;
import com.mangaiba.game.model.Mango;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

// View customizada responsável por renderizar e atualizar a física do jogo MANGAiBA
public class GameView extends View {

    public enum Difficulty {
        EASY(12, 450f, 680f),
        MEDIUM(7, 600f, 500f),
        HARD(3, 780f, 350f),
        EXTREME(1, 950f, 230f);

        public final int trajectoryDots;
        public final float fallSpeed;
        public final float playerSpeed;

        Difficulty(int trajectoryDots, float fallSpeed, float playerSpeed) {
            this.trajectoryDots = trajectoryDots;
            this.fallSpeed = fallSpeed;
            this.playerSpeed = playerSpeed;
        }
    }

    public enum GameMode { STANDARD, SPEEDRUN, THROW_TIMER }

    public interface GameEventListener {
        void onScoreUpdated(int newScore);
        void onFeedbackMessage(String message, int color);
        void onModeStatusChanged(String status);
        void onGameFinished(boolean won, String reason);
    }

    private static final int MANGOES_PER_ROUND = 6;
    private static final int MAX_MANGOES_PER_STONE = 2;
    private static final float STONE_SPEED_AFTER_HIT = 0.45f;
    private static final long THROW_LIMIT_MS = 5000L;

    private Paint skyPaint, groundPaint, trunkPaint, canopyPaint;
    private Paint mangoPaint, smashedMangoPaint, stonePaint, dotPaint;
    private Paint playerBodyPaint, basketPaint, textFeedbackPaint;
    private Bitmap orchardScene, playerCharacter;
    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    private Difficulty currentDifficulty = Difficulty.MEDIUM;
    private GameMode gameMode = GameMode.STANDARD;
    private GameEventListener eventListener;
    private GameSounds gameSounds;
    private int stonesRemaining;
    private long throwDeadline;
    private long pausedAt;
    private String lastStatus = "";

    private final List<Mango> mangoList = new ArrayList<>();
    private final Random random = new Random();

    // Estado do jogador (boneco com cesta no chão)
    private float playerX;
    private float targetPlayerX;
    private float playerY;
    private final float playerWidth = 130f;
    private final float playerHeight = 140f;
    private float groundTopY;

    private static class Stone {
        float x, y, velocityX, velocityY;
        int hits;

        Stone(float x, float y, float velocityX, float velocityY) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
        }
    }

    private final List<Stone> flyingStones = new ArrayList<>();
    private float stoneX, stoneY;
    private final float stoneRadius = 22f;
    private final float gravity = 1600f;

    // Controle de mira (estilingue / arraste)
    private boolean isAiming = false;
    private float aimStartX, aimStartY;
    private float launchVelX, launchVelY;

    // Controle de movimentação do boneco
    private boolean isMovingPlayer = false;

    // Pontuação e feedback visual flutuante
    private int currentScore = 0;
    private String floatingText = "";
    private float floatingTextX, floatingTextY;
    private long floatingTextExpireTime = 0L;
    private int floatingTextColor = Color.WHITE;

    private long lastFrameTime = 0L;
    private boolean isGameRunning = false;

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initPaints();
        orchardScene = BitmapFactory.decodeResource(getResources(), R.drawable.orchard_scene);
        playerCharacter = BitmapFactory.decodeResource(getResources(), R.drawable.player_character);
    }

    private void initPaints() {
        skyPaint = new Paint();
        skyPaint.setColor(Color.parseColor("#87CEEB"));

        groundPaint = new Paint();
        groundPaint.setColor(Color.parseColor("#4CAF50"));

        trunkPaint = new Paint();
        trunkPaint.setColor(Color.parseColor("#6D4C41"));

        canopyPaint = new Paint();
        canopyPaint.setColor(Color.parseColor("#2E7D32"));

        mangoPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mangoPaint.setColor(Color.parseColor("#FFB300")); // Amarelo/Laranja manga madura

        smashedMangoPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        smashedMangoPaint.setColor(Color.parseColor("#E65100")); // Manga espatifada

        stonePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        stonePaint.setColor(Color.parseColor("#546E7A"));

        dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotPaint.setColor(Color.WHITE);

        playerBodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        playerBodyPaint.setColor(Color.parseColor("#1565C0"));

        basketPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        basketPaint.setColor(Color.parseColor("#8D6E63"));

        textFeedbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textFeedbackPaint.setTextSize(48f);
        textFeedbackPaint.setFakeBoldText(true);
        textFeedbackPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setDifficulty(Difficulty difficulty) {
        this.currentDifficulty = difficulty;
    }

    public void setGameMode(GameMode mode) {
        this.gameMode = mode;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        gameSounds = new GameSounds(getContext());
    }

    @Override
    protected void onDetachedFromWindow() {
        if (gameSounds != null) {
            gameSounds.release();
            gameSounds = null;
        }
        super.onDetachedFromWindow();
    }

    private void playSound(int sound) {
        if (gameSounds != null) gameSounds.play(sound);
    }

    public void setGameEventListener(GameEventListener listener) {
        this.eventListener = listener;
    }

    public int getCurrentScore() {
        return currentScore;
    }

    public void startGame() {
        currentScore = 0;
        stonesRemaining = MANGOES_PER_ROUND + 1;
        lastStatus = "";
        pausedAt = 0L;
        throwDeadline = android.os.SystemClock.elapsedRealtime() + THROW_LIMIT_MS;
        flyingStones.clear();
        isAiming = false;
        isMovingPlayer = false;
        isGameRunning = true;
        lastFrameTime = System.nanoTime();
        if (getWidth() > 0 && getHeight() > 0) {
            setupWorld(getWidth(), getHeight());
        }
        invalidate();
    }

    public void stopGame() {
        isGameRunning = false;
        pausedAt = 0L;
    }

    public void pauseGame() {
        if (isGameRunning && pausedAt == 0L) {
            pausedAt = android.os.SystemClock.elapsedRealtime();
            isAiming = false;
            isMovingPlayer = false;
        }
    }

    public void resumeGame() {
        if (isGameRunning && pausedAt != 0L) {
            throwDeadline += android.os.SystemClock.elapsedRealtime() - pausedAt;
            pausedAt = 0L;
            lastFrameTime = System.nanoTime();
            invalidate();
        }
    }

    private void finishGame(boolean won, String reason) {
        if (!isGameRunning) return;
        isGameRunning = false;
        if (eventListener != null) post(() -> eventListener.onGameFinished(won, reason));
    }

    private void updateModeStatus(String status) {
        if (!status.equals(lastStatus)) {
            lastStatus = status;
            if (eventListener != null) eventListener.onModeStatusChanged(status);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        setupWorld(w, h);
    }

    private void setupWorld(int width, int height) {
        groundTopY = height * 0.85f;
        playerX = width * 0.25f;
        targetPlayerX = playerX;
        playerY = groundTopY - playerHeight;
        stoneX = playerX + playerWidth / 2f;
        stoneY = playerY + 30f;
        flyingStones.clear();
        mangoList.clear();
        spawnMangoes(width, height, MANGOES_PER_ROUND);
    }

    private void spawnMangoes(int width, int height, int count) {
        float canopyCenterX = width * 0.75f;
        float canopyCenterY = height * 0.46f;
        float canopyRadiusX = width * 0.22f;
        float canopyRadiusY = height * 0.13f;

        for (int i = 0; i < count; i++) {
            float offsetX = (random.nextFloat() * 2f - 1f) * canopyRadiusX * 0.8f;
            float offsetY = (random.nextFloat() * 2f - 1f) * canopyRadiusY * 0.8f;
            mangoList.add(new Mango(canopyCenterX + offsetX, canopyCenterY + offsetY, 34f));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();

        // A imagem ocupa o mesmo espaço lógico usado pela física e pelos controles.
        canvas.drawBitmap(orchardScene, null, new RectF(0, 0, width, height), imagePaint);

        // 3. Mangas (Penduradas, Caindo ou Espatifadas no chão)
        for (Mango mango : mangoList) {
            if (mango.getState() == Mango.STATE_SMASHED) {
                RectF smashRect = new RectF(
                        mango.getPosX() - 48f,
                        groundTopY - 16f,
                        mango.getPosX() + 48f,
                        groundTopY + 6f
                );
                canvas.drawOval(smashRect, smashedMangoPaint);
            } else if (mango.getState() != Mango.STATE_CAUGHT) {
                float x = mango.getPosX();
                float y = mango.getPosY();
                float r = mango.getRadius();
                mangoPaint.setColor(Color.parseColor("#C9692C"));
                canvas.drawOval(x - r, y - r * 1.12f, x + r, y + r * 1.12f, mangoPaint);
                mangoPaint.setColor(Color.parseColor("#F9B943"));
                canvas.drawOval(x - r * .84f, y - r, x + r * .82f, y + r, mangoPaint);
                mangoPaint.setColor(Color.parseColor("#FFE29A"));
                canvas.drawOval(x - r * .55f, y - r * .7f, x - r * .25f, y - r * .2f, mangoPaint);
                mangoPaint.setColor(Color.parseColor("#47723A"));
                canvas.drawOval(x, y - r * 1.35f, x + r * .6f, y - r * 1.05f, mangoPaint);
            }
        }

        // A cesta acompanha a área original de captura.
        canvas.drawBitmap(playerCharacter, null,
                new RectF(playerX, playerY - 12f, playerX + playerWidth, groundTopY), imagePaint);

        stoneX = playerX + playerWidth / 2f;
        stoneY = playerY + 30f;
        if (isAiming) drawTrajectoryDots(canvas);
        if (gameMode == GameMode.THROW_TIMER || flyingStones.isEmpty()) {
            canvas.drawCircle(stoneX, stoneY, stoneRadius, stonePaint);
        }
        for (Stone stone : flyingStones) {
            canvas.drawCircle(stone.x, stone.y, stoneRadius, stonePaint);
        }

        // 7. Feedback Visual Flutuante (+100, SMASHED!)
        if (System.currentTimeMillis() < floatingTextExpireTime) {
            textFeedbackPaint.setColor(floatingTextColor);
            canvas.drawText(floatingText, floatingTextX, floatingTextY, textFeedbackPaint);
        }

        // Loop de atualização contínua a 60 FPS
        if (isGameRunning && pausedAt == 0L) {
            long now = System.nanoTime();
            float deltaTime = (now - lastFrameTime) / 1_000_000_000f;
            lastFrameTime = now;
            if (deltaTime > 0.05f) deltaTime = 0.05f;

            updatePhysics(deltaTime);
            postInvalidateOnAnimation();
        }
    }

    private void drawTrajectoryDots(Canvas canvas) {
        int dotsCount = currentDifficulty.trajectoryDots;
        float timeStep = 0.045f;

        for (int i = 1; i <= dotsCount; i++) {
            float t = i * timeStep;
            float dotX = stoneX + launchVelX * t;
            float dotY = stoneY + launchVelY * t + 0.5f * gravity * t * t;
            float dotRadius = Math.max(5f, 11f - (i * 0.35f));
            canvas.drawCircle(dotX, dotY, dotRadius, dotPaint);
        }
    }

    private void updatePhysics(float dt) {
        int width = getWidth();
        int height = getHeight();

        float distance = targetPlayerX - playerX;
        float step = currentDifficulty.playerSpeed * dt;
        playerX += Math.max(-step, Math.min(step, distance));

        if (gameMode == GameMode.THROW_TIMER) {
            long remaining = throwDeadline - android.os.SystemClock.elapsedRealtime();
            if (remaining <= 0 && flyingStones.isEmpty()) {
                finishGame(false, "O tempo acabou sem acertar uma manga.");
                return;
            }
            updateModeStatus(remaining > 0
                    ? "Tempo para acertar: " + ((remaining + 999) / 1000) + "s"
                    : "Aguardando pedras em voo");
        } else if (gameMode == GameMode.SPEEDRUN) {
            updateModeStatus("Pedras restantes: " + stonesRemaining);
        } else {
            updateModeStatus("Modo padrão");
        }

        Iterator<Stone> stoneIterator = flyingStones.iterator();
        while (stoneIterator.hasNext()) {
            Stone stone = stoneIterator.next();
            float previousX = stone.x;
            float previousY = stone.y;
            stone.x += stone.velocityX * dt;
            stone.velocityY += gravity * dt;
            stone.y += stone.velocityY * dt;

            float segmentX = stone.x - previousX;
            float segmentY = stone.y - previousY;
            float segmentLengthSquared = segmentX * segmentX + segmentY * segmentY;
            Mango nearest = null;
            float nearestT = Float.MAX_VALUE;
            for (Mango mango : mangoList) {
                if (mango.getState() != Mango.STATE_HANGING) continue;
                float t = segmentLengthSquared == 0f ? 0f :
                        ((mango.getPosX() - previousX) * segmentX +
                         (mango.getPosY() - previousY) * segmentY) / segmentLengthSquared;
                t = Math.max(0f, Math.min(1f, t));
                float dx = previousX + segmentX * t - mango.getPosX();
                float dy = previousY + segmentY * t - mango.getPosY();
                if (Math.hypot(dx, dy) <= stoneRadius + mango.getRadius() && t < nearestT) {
                    nearest = mango;
                    nearestT = t;
                }
            }
            if (nearest != null) {
                nearest.setState(Mango.STATE_FALLING);
                nearest.setVelocityY(currentDifficulty.fallSpeed * 0.4f);
                playSound(GameSounds.HIT);
                showFloatingFeedback("PEGUE A MANGA!", Color.YELLOW, nearest.getPosX(), nearest.getPosY());
                if (gameMode == GameMode.THROW_TIMER) {
                    throwDeadline = android.os.SystemClock.elapsedRealtime() + THROW_LIMIT_MS;
                }
                stone.hits++;
                stone.velocityX *= STONE_SPEED_AFTER_HIT;
                stone.velocityY *= STONE_SPEED_AFTER_HIT;
            }
            if (stone.hits >= MAX_MANGOES_PER_STONE ||
                    stone.x < 0 || stone.x > width || stone.y > groundTopY) {
                stoneIterator.remove();
            }
        }

        // Atualiza mangas em queda e verifica se foram aparadas ou espatifadas
        int activeHangingCount = 0;
        Iterator<Mango> iterator = mangoList.iterator();
        while (iterator.hasNext()) {
            Mango mango = iterator.next();

            if (mango.getState() == Mango.STATE_HANGING) {
                activeHangingCount++;
            } else if (mango.getState() == Mango.STATE_FALLING) {
                mango.setVelocityY(mango.getVelocityY() + (gravity * 0.65f) * dt);
                mango.setPosY(mango.getPosY() + mango.getVelocityY() * dt);

                // Verifica se o boneco aparou a manga com a cesta
                boolean caughtHorizontally = mango.getPosX() >= (playerX - 20f)
                        && mango.getPosX() <= (playerX + playerWidth + 20f);
                boolean caughtVertically = (mango.getPosY() + mango.getRadius()) >= (playerY - 15f)
                        && (mango.getPosY() - mango.getRadius()) <= (playerY + 45f);

                if (caughtHorizontally && caughtVertically) {
                    mango.setState(Mango.STATE_CAUGHT);
                    playSound(GameSounds.CATCH);
                    currentScore += 100;
                    if (eventListener != null) {
                        eventListener.onScoreUpdated(currentScore);
                    }
                    showFloatingFeedback("+100 PONTOS!", Color.parseColor("#1B5E20"), playerX + playerWidth / 2f, playerY - 40f);
                    iterator.remove();
                } else if (mango.getPosY() + mango.getRadius() >= groundTopY) {
                    // Manga caiu no chão e espatifou
                    mango.setState(Mango.STATE_SMASHED);
                    playSound(GameSounds.SPLAT);
                    mango.setPosY(groundTopY);
                    mango.setSmashTimestamp(System.currentTimeMillis());
                    currentScore = Math.max(0, currentScore - 25);
                    if (eventListener != null) {
                        eventListener.onScoreUpdated(currentScore);
                    }
                    showFloatingFeedback("CAIU! -25", Color.RED, mango.getPosX(), groundTopY - 40f);
                }
            } else if (mango.getState() == Mango.STATE_SMASHED) {
                // Remove manga espatifada após 1.2 segundos
                if (System.currentTimeMillis() - mango.getSmashTimestamp() > 1200L) {
                    iterator.remove();
                }
            }
        }

        boolean hasFallingMango = false;
        for (Mango mango : mangoList) {
            if (mango.getState() == Mango.STATE_FALLING) {
                hasFallingMango = true;
                break;
            }
        }
        if (gameMode == GameMode.SPEEDRUN) {
            if (activeHangingCount == 0) {
                spawnMangoes(width, height, MANGOES_PER_ROUND);
                stonesRemaining = MANGOES_PER_ROUND + 1;
                updateModeStatus("Pedras restantes: " + stonesRemaining);
            } else if (stonesRemaining == 0 && flyingStones.isEmpty() && !hasFallingMango) {
                finishGame(false, "As pedras acabaram.");
            }
        } else if (activeHangingCount == 0 && mangoList.isEmpty()) {
            spawnMangoes(width, height, MANGOES_PER_ROUND);
        }
    }

    private void showFloatingFeedback(String text, int color, float x, float y) {
        this.floatingText = text;
        this.floatingTextColor = color;
        this.floatingTextX = Math.max(140f, Math.min(getWidth() - 140f, x));
        this.floatingTextY = Math.max(100f, y);
        this.floatingTextExpireTime = System.currentTimeMillis() + 900L;
        if (eventListener != null) {
            eventListener.onFeedbackMessage(text, color);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isGameRunning || pausedAt != 0L) return false;
        float touchX = event.getX();
        float touchY = event.getY();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                // Toque na área inferior (chão/boneco) move o jogador horizontalmente
                if (touchY >= groundTopY - playerHeight - 40f) {
                    isMovingPlayer = true;
                    isAiming = false;
                    movePlayerTo(touchX);
                } else if (canThrowStone()) {
                    // Toque na área superior inicia a mira da pedra
                    isAiming = true;
                    isMovingPlayer = false;
                    aimStartX = touchX;
                    aimStartY = touchY;
                    calculateLaunchVelocity(touchX, touchY);
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                if (isMovingPlayer) {
                    movePlayerTo(touchX);
                } else if (isAiming && canThrowStone()) {
                    calculateLaunchVelocity(touchX, touchY);
                }
                return true;

            case MotionEvent.ACTION_UP:
                if (isAiming && canThrowStone()) {
                    if (gameMode == GameMode.SPEEDRUN) stonesRemaining--;
                    flyingStones.add(new Stone(playerX + playerWidth / 2f, playerY + 30f,
                            launchVelX, launchVelY));
                    playSound(GameSounds.THROW);
                }
                isAiming = false;
                isMovingPlayer = false;
                return true;

            case MotionEvent.ACTION_CANCEL:
                isAiming = false;
                isMovingPlayer = false;
                return true;
        }
        return super.onTouchEvent(event);
    }

    private boolean canThrowStone() {
        if (gameMode == GameMode.THROW_TIMER) {
            return android.os.SystemClock.elapsedRealtime() < throwDeadline;
        }
        return flyingStones.isEmpty() && (gameMode != GameMode.SPEEDRUN || stonesRemaining > 0);
    }

    private void movePlayerTo(float targetCenterX) {
        float newX = targetCenterX - (playerWidth / 2f);
        targetPlayerX = Math.max(16f, Math.min(getWidth() - playerWidth - 16f, newX));
    }

    private void calculateLaunchVelocity(float currentTouchX, float currentTouchY) {
        // Mecânica de estilingue: puxar para trás/baixo lança para frente/cima
        float pullX = aimStartX - currentTouchX;
        float pullY = aimStartY - currentTouchY;

        float powerMultiplier = 6.5f;
        launchVelX = Math.max(150f, Math.min(1800f, pullX * powerMultiplier));
        launchVelY = Math.min(-350f, Math.max(-2400f, pullY * powerMultiplier));
    }
}
