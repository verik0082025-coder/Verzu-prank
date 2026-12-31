package com.verzu.prank;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.InputStream;

public class PrankActivity extends Activity {
    public static final String EXTRA_PHOTO_1 = "photo_1";
    public static final String EXTRA_PHOTO_2 = "photo_2";

    private static final long FIRST_PHOTO_AT_MS = 60_000L;
    private static final long PHOTO_INTERVAL_MS = 60_000L;
    private static final int PHOTO_COUNT = 10;
    private static final long PHOTO_DURATION_MS = 1_000L;
    private static final long FINAL_BLACK_MS = 600_000L;
    private static final long EMERGENCY_EXIT_MS = 3_500L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ImageView imageView;
    private Bitmap[] photos = new Bitmap[2];
    private Runnable emergencyExitTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        enterImmersiveMode();

        String[] keys = {EXTRA_PHOTO_1, EXTRA_PHOTO_2};
        try {
            for (int i = 0; i < 2; i++) {
                String raw = getIntent().getStringExtra(keys[i]);
                if (raw == null) throw new IllegalStateException("Missing photo");
                photos[i] = decodePhoto(Uri.parse(raw));
                if (photos[i] == null) throw new IllegalStateException("Invalid photo");
            }
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось загрузить оба фото", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        imageView = new ImageView(this);
        imageView.setBackgroundColor(Color.BLACK);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setVisibility(View.INVISIBLE);

        FrameLayout.LayoutParams imageParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        imageParams.gravity = Gravity.CENTER;
        root.addView(imageView, imageParams);

        root.setOnTouchListener(this::handleEmergencyExitGesture);
        root.setClickable(true);
        setContentView(root);

        for (int i = 0; i < PHOTO_COUNT; i++) {
            schedulePhoto(i % 2, FIRST_PHOTO_AT_MS + i * PHOTO_INTERVAL_MS);
        }

        long lastPhotoAt = FIRST_PHOTO_AT_MS + (PHOTO_COUNT - 1L) * PHOTO_INTERVAL_MS;
        handler.postDelayed(this::returnToHome,
                lastPhotoAt + PHOTO_DURATION_MS + FINAL_BLACK_MS);
    }

    private void schedulePhoto(int index, long atMs) {
        handler.postDelayed(() -> {
            imageView.setImageBitmap(photos[index]);
            imageView.setVisibility(View.VISIBLE);
            handler.postDelayed(() -> {
                imageView.setVisibility(View.INVISIBLE);
                imageView.setImageDrawable(null);
            }, PHOTO_DURATION_MS);
        }, atMs);
    }

    private boolean handleEmergencyExitGesture(View view, MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            emergencyExitTask = this::returnToHome;
            handler.postDelayed(emergencyExitTask, EMERGENCY_EXIT_MS);
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_UP
                || event.getAction() == MotionEvent.ACTION_CANCEL) {
            if (emergencyExitTask != null) {
                handler.removeCallbacks(emergencyExitTask);
                emergencyExitTask = null;
            }
            return true;
        }
        return true;
    }

    private Bitmap decodePhoto(Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) return null;
            BitmapFactory.decodeStream(input, null, bounds);
        }

        int sample = 1;
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 2400) sample *= 2;

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) return null;
            return BitmapFactory.decodeStream(input, null, options);
        }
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

    private void returnToHome() {
        handler.removeCallbacksAndMessages(null);
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(home);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        for (int i = 0; i < photos.length; i++) {
            if (photos[i] != null && !photos[i].isRecycled()) photos[i].recycle();
            photos[i] = null;
        }
        super.onDestroy();
    }
}
