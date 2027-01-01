package com.verzu.prank;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.Toast;

public class AudioPrankActivity extends Activity {
    public static final String EXTRA_AUDIO = "audio_uri";
    public static final String EXTRA_VOLUME = "audio_volume";
    private static final long REPEAT_DELAY_MS = 60_000L;
    private static final long EMERGENCY_EXIT_MS = 3_500L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Uri audioUri;
    private float volume = 0.7f;
    private MediaPlayer player;
    private Runnable emergencyExitTask;
    private boolean stopped = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        enterImmersiveMode();

        String raw = getIntent().getStringExtra(EXTRA_AUDIO);
        if (raw == null) {
            finish();
            return;
        }
        audioUri = Uri.parse(raw);
        volume = Math.max(0f, Math.min(1f, getIntent().getFloatExtra(EXTRA_VOLUME, 0.7f)));

        FrameLayout blackScreen = new FrameLayout(this);
        blackScreen.setBackgroundColor(Color.BLACK);
        blackScreen.setOnTouchListener(this::handleEmergencyExitGesture);
        blackScreen.setClickable(true);
        setContentView(blackScreen);

        // First playback begins after one minute; subsequent playbacks repeat after each clip ends.
        handler.postDelayed(this::playAudio, REPEAT_DELAY_MS);
    }

    private void playAudio() {
        if (stopped || isFinishing()) return;
        releasePlayer();
        try {
            player = new MediaPlayer();
            player.setDataSource(this, audioUri);
            player.setVolume(volume, volume);
            player.setOnCompletionListener(mp -> {
                releasePlayer();
                if (!stopped) handler.postDelayed(this::playAudio, REPEAT_DELAY_MS);
            });
            player.setOnErrorListener((mp, what, extra) -> {
                stopAndReturn();
                Toast.makeText(this, "Не удалось воспроизвести аудиозапись", Toast.LENGTH_LONG).show();
                return true;
            });
            player.setOnPreparedListener(MediaPlayer::start);
            player.prepareAsync();
        } catch (Exception e) {
            stopAndReturn();
            Toast.makeText(this, "Не удалось открыть аудиозапись", Toast.LENGTH_LONG).show();
        }
    }

    private boolean handleEmergencyExitGesture(View view, MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            emergencyExitTask = this::stopAndReturn;
            handler.postDelayed(emergencyExitTask, EMERGENCY_EXIT_MS);
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
            if (emergencyExitTask != null) {
                handler.removeCallbacks(emergencyExitTask);
                emergencyExitTask = null;
            }
            return true;
        }
        return true;
    }

    private void enterImmersiveMode() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private void stopAndReturn() {
        if (stopped) return;
        stopped = true;
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(home);
        finish();
    }

    private void releasePlayer() {
        if (player != null) {
            try { player.setOnCompletionListener(null); player.setOnErrorListener(null); player.release(); }
            catch (Exception ignored) {}
            player = null;
        }
    }

    @Override
    protected void onDestroy() {
        stopped = true;
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
        super.onDestroy();
    }
}
