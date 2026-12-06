package com.mangaiba.game.ui;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import com.mangaiba.game.R;

import java.util.HashSet;
import java.util.Set;

public class GameSounds {
    public static final int THROW = 0;
    public static final int HIT = 1;
    public static final int CATCH = 2;
    public static final int SPLAT = 3;

    private final SoundPool soundPool;
    private final int[] soundIds = new int[4];
    private final Set<Integer> loadedSounds = new HashSet<>();

    public GameSounds(Context context) {
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder().setAudioAttributes(attributes).setMaxStreams(4).build();
        soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
            if (status == 0) loadedSounds.add(sampleId);
        });
        soundIds[THROW] = soundPool.load(context, R.raw.stone_throw, 1);
        soundIds[HIT] = soundPool.load(context, R.raw.mango_hit, 1);
        soundIds[CATCH] = soundPool.load(context, R.raw.mango_catch, 1);
        soundIds[SPLAT] = soundPool.load(context, R.raw.mango_splat, 1);
    }

    public void play(int sound) {
        int id = soundIds[sound];
        if (loadedSounds.contains(id)) soundPool.play(id, 0.8f, 0.8f, 1, 0, 1f);
    }

    public void release() {
        soundPool.release();
        loadedSounds.clear();
    }
}
