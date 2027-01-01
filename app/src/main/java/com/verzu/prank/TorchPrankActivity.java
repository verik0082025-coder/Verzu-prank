package com.verzu.prank;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

public class TorchPrankActivity extends Activity {
    private static final int REQUEST_CAMERA = 4101;
    private static final long MINUTE = 60000L;
    private static final long FLASH_TIME = 550L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CameraManager manager;
    private String cameraId;
    private boolean torchOn;
    private boolean stopped;

    private final Runnable flashOn = new Runnable() {
        @Override public void run() {
            if (stopped) return;
            try {
                manager.setTorchMode(cameraId, true);
                torchOn = true;
                handler.postDelayed(flashOff, FLASH_TIME);
            } catch (Exception e) {
                stopPrank();
                Toast.makeText(TorchPrankActivity.this, "Не удалось включить вспышку", Toast.LENGTH_SHORT).show();
            }
        }
    };

    private final Runnable flashOff = new Runnable() {
        @Override public void run() {
            turnOff();
            if (!stopped) handler.postDelayed(flashOn, MINUTE);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        TextView black = new TextView(this);
        black.setBackgroundColor(0xFF000000);
        black.setTextColor(0xFF000000);
        black.setGravity(Gravity.CENTER);
        setContentView(black);

        manager = (CameraManager) getSystemService(CAMERA_SERVICE);
        try {
            for (String id : manager.getCameraIdList()) {
                Boolean available = manager.getCameraCharacteristics(id).get(
                    android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (Boolean.TRUE.equals(available)) { cameraId = id; break; }
            }
        } catch (Exception ignored) { }
        if (cameraId == null) {
            Toast.makeText(this, "Вспышка на устройстве не найдена", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            schedule();
        } else {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA);
        }
    }

    private void schedule() { handler.postDelayed(flashOn, MINUTE); }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_CAMERA) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) schedule();
            else {
                Toast.makeText(this, "Для вспышки нужно разрешение камеры", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void turnOff() {
        if (torchOn && manager != null && cameraId != null) {
            try { manager.setTorchMode(cameraId, false); } catch (Exception ignored) { }
        }
        torchOn = false;
    }

    private void stopPrank() {
        stopped = true;
        handler.removeCallbacksAndMessages(null);
        turnOff();
        finish();
    }

    private long downAt;
    private float downX, downY;
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            downAt = android.os.SystemClock.elapsedRealtime();
            downX = event.getX(); downY = event.getY();
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            if (android.os.SystemClock.elapsedRealtime() - downAt >= 3500L &&
                Math.abs(event.getX() - downX) < 60 && Math.abs(event.getY() - downY) < 60) stopPrank();
        }
        return true;
    }

    @Override protected void onDestroy() {
        stopped = true;
        handler.removeCallbacksAndMessages(null);
        turnOff();
        super.onDestroy();
    }
}