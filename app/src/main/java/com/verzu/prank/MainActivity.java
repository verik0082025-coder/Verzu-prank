package com.verzu.prank;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;

public class MainActivity extends Activity {
    private static final int REQUEST_PHOTO_1 = 1001;
    private static final int REQUEST_PHOTO_2 = 1002;
    private static final int REQUEST_PHOTO_3 = 1003;
    private static final String PREFS = "verzu_prank";
    private static final String[] KEYS = {"photo_1", "photo_2", "photo_3"};

    private final Uri[] photos = new Uri[3];
    private final ImageView[] previews = new ImageView[3];
    private final TextView[] statuses = new TextView[3];
    private Button startButton;
    private long lastTitleTap = 0L;

    private final int background = Color.rgb(8, 9, 16);
    private final int panel = Color.rgb(22, 23, 35);
    private final int accent = Color.rgb(167, 139, 250);
    private final int secondaryText = Color.rgb(174, 177, 194);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        for (int i = 0; i < 3; i++) {
            String saved = prefs.getString(KEYS[i], null);
            if (saved != null) photos[i] = Uri.parse(saved);
        }

        buildInterface();
        for (int i = 0; i < 3; i++) {
            if (photos[i] != null) showPreview(i);
        }
        updateStartButton();
    }

    private void buildInterface() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(28), dp(24), dp(28));
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText("VERZU");
        title.setTextColor(Color.WHITE);
        title.setTextSize(34);
        title.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        page.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("P R A N K");
        subtitle.setTextColor(accent);
        subtitle.setTextSize(13);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setLetterSpacing(0.18f);
        LinearLayout.LayoutParams subtitleParams = matchWrap();
        subtitleParams.bottomMargin = dp(10);
        page.addView(subtitle, subtitleParams);

        title.setOnClickListener(v -> {
            long now = SystemClock.elapsedRealtime();
            if (now - lastTitleTap <= 420L) startPrank();
            lastTitleTap = now;
        });

        TextView description = new TextView(this);
        description.setText("Выбери три фотографии для последовательности.");
        description.setTextColor(secondaryText);
        description.setTextSize(15);
        description.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams descParams = matchWrap();
        descParams.bottomMargin = dp(18);
        page.addView(description, descParams);

        addPhotoCard(page, 0, "ФОТО №1", "Появится через 30 секунд", REQUEST_PHOTO_1);
        addPhotoCard(page, 1, "ФОТО №2", "Появится на отметке 4:00", REQUEST_PHOTO_2);
        addPhotoCard(page, 2, "ФОТО №3", "Появится на отметке 9:00", REQUEST_PHOTO_3);

        startButton = makeButton("ЗАПУСТИТЬ РОЗЫГРЫШ", Color.rgb(44, 37, 67), Color.WHITE);
        startButton.setEnabled(false);
        startButton.setAlpha(0.48f);
        page.addView(startButton, matchWrap());
        startButton.setOnClickListener(v -> startPrank());

        TextView timing = new TextView(this);
        timing.setText("0:30–0:38 — фото №1\n4:00–4:08 — фото №2\n9:00–9:08 — фото №3\nПосле этого — чёрный экран 3 минуты");
        timing.setTextColor(secondaryText);
        timing.setTextSize(13);
        timing.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams timingParams = matchWrap();
        timingParams.topMargin = dp(22);
        page.addView(timing, timingParams);

        TextView hint = new TextView(this);
        hint.setText("Секретный запуск: два быстрых нажатия на VERZU.\nАварийный выход: удерживай экран 3,5 секунды.");
        hint.setTextColor(Color.rgb(125, 128, 145));
        hint.setTextSize(12);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintParams = matchWrap();
        hintParams.topMargin = dp(18);
        page.addView(hint, hintParams);

        setContentView(scroll);
    }

    private void addPhotoCard(LinearLayout page, int index, String title, String subtitle, int requestCode) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackgroundColor(panel);
        LinearLayout.LayoutParams cardParams = matchWrap();
        cardParams.bottomMargin = dp(14);
        page.addView(card, cardParams);

        TextView heading = new TextView(this);
        heading.setText(title + " · " + subtitle);
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(13);
        heading.setGravity(Gravity.CENTER);
        card.addView(heading, matchWrap());

        previews[index] = new ImageView(this);
        previews[index].setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        previews[index].setBackgroundColor(Color.rgb(4, 5, 9));
        LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(135));
        imageParams.topMargin = dp(10);
        card.addView(previews[index], imageParams);

        statuses[index] = new TextView(this);
        statuses[index].setText("Фотография не выбрана");
        statuses[index].setTextColor(secondaryText);
        statuses[index].setTextSize(12);
        statuses[index].setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(8);
        card.addView(statuses[index], statusParams);

        Button choose = makeButton("ВЫБРАТЬ ИЗ ГАЛЕРЕИ", accent, Color.rgb(20, 16, 34));
        LinearLayout.LayoutParams chooseParams = matchWrap();
        chooseParams.topMargin = dp(8);
        card.addView(choose, chooseParams);
        choose.setOnClickListener(v -> choosePhoto(requestCode));
    }

    private void choosePhoto(int requestCode) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;

        int index = requestCode - REQUEST_PHOTO_1;
        if (index < 0 || index > 2) return;

        Uri uri = data.getData();
        try {
            int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
            getContentResolver().takePersistableUriPermission(uri, flags);
            Bitmap bitmap = decodeSampled(uri, 600, 800);
            if (bitmap == null) throw new IllegalStateException("Image decode failed");

            photos[index] = uri;
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString(KEYS[index], uri.toString()).apply();
            previews[index].setImageBitmap(bitmap);
            statuses[index].setText("Фото выбрано");
            updateStartButton();
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть фото. Выбери другое.", Toast.LENGTH_LONG).show();
        }
    }

    private void showPreview(int index) {
        try {
            Bitmap bitmap = decodeSampled(photos[index], 600, 800);
            if (bitmap != null) {
                previews[index].setImageBitmap(bitmap);
                statuses[index].setText("Фото выбрано");
            } else {
                statuses[index].setText("Выбери фото заново");
                photos[index] = null;
            }
        } catch (Exception e) {
            statuses[index].setText("Выбери фото заново");
            photos[index] = null;
        }
    }

    private void updateStartButton() {
        boolean ready = photos[0] != null && photos[1] != null && photos[2] != null;
        startButton.setEnabled(ready);
        startButton.setAlpha(ready ? 1f : 0.48f);
    }

    private Bitmap decodeSampled(Uri uri, int targetWidth, int targetHeight) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) return null;
            BitmapFactory.decodeStream(input, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / sample > targetWidth * 2
                || bounds.outHeight / sample > targetHeight * 2) sample *= 2;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) return null;
            return BitmapFactory.decodeStream(input, null, options);
        }
    }

    private void startPrank() {
        if (photos[0] == null || photos[1] == null || photos[2] == null) {
            Toast.makeText(this, "Сначала выбери все три фото", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, PrankActivity.class);
        intent.putExtra(PrankActivity.EXTRA_PHOTO_1, photos[0].toString());
        intent.putExtra(PrankActivity.EXTRA_PHOTO_2, photos[1].toString());
        intent.putExtra(PrankActivity.EXTRA_PHOTO_3, photos[2].toString());
        startActivity(intent);
    }

    private Button makeButton(String text, int color, int textColor) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(textColor);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        button.setPadding(dp(14), dp(8), dp(14), dp(8));
        return button;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
