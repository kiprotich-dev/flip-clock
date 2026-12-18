package com.example.flipclock;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FlipClockView extends View {
    private static final int BACKGROUND = 0xFF111318;
    private static final int TILE = 0xFF292C33;
    private static final int TILE_TOP = 0xFF30343C;
    private static final int TEXT = 0xFFF4F1E8;
    private static final int MUTED = 0xFF9297A2;
    private static final int ACCENT = 0xFFE5AD72;
        private static final String[] FONT_NAMES = {"CONDENSED", "SANS", "SERIF", "MONO"};
        private static final String[] FONT_FAMILIES = {
            "sans-serif-condensed", "sans-serif", "serif", "monospace"
        };
        private static final String[] COLOR_NAMES = {"AMBER", "MINT", "CORAL", "ICE"};
        private static final int[][] COLOR_THEMES = {
            {0xFF111318, 0xFF292C33, 0xFF30343C, 0xFFF4F1E8, 0xFF9297A2, 0xFFE5AD72},
            {0xFF101715, 0xFF24332D, 0xFF2C3C35, 0xFFE6F4E8, 0xFF9AAFA2, 0xFF79D6A3},
            {0xFF1A1213, 0xFF382527, 0xFF432C2E, 0xFFFFEEE9, 0xFFB69A96, 0xFFFF8C78},
            {0xFF11171C, 0xFF26323A, 0xFF2E3B44, 0xFFEAF4FA, 0xFF9BAEB9, 0xFF78C9F0}
        };

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect textBounds = new Rect();
    private final RectF rect = new RectF();
    private final RectF fontButton = new RectF();
    private final RectF colorButton = new RectF();
    private final RectF smallerButton = new RectF();
    private final RectF largerButton = new RectF();
    private final SharedPreferences preferences;
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            invalidate();
            long delay = 1000L - (System.currentTimeMillis() % 1000L);
            postDelayed(this, delay);
        }
    };

    private boolean use24Hour;
    private int fontIndex;
    private int colorIndex;
    private int sizePercent;
    private String timeText = "";
    private String dateText = "";
    private String periodText = "";
    private int second;

    public FlipClockView(Context context) {
        super(context);
        preferences = context.getSharedPreferences("clock-settings", Context.MODE_PRIVATE);
        use24Hour = preferences.getBoolean("24-hour", true);
        fontIndex = preferences.getInt("font", 0);
        colorIndex = preferences.getInt("color", 0);
        sizePercent = preferences.getInt("size", 100);
        setClickable(true);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ticker.run();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(ticker);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        int[] theme = COLOR_THEMES[colorIndex];
        canvas.drawColor(theme[0]);
        updateClockText();

        drawCenteredText(canvas, "FLIP CLOCK", width / 2f, height * 0.19f,
            dp(12), theme[5], Typeface.create("sans-serif-medium", Typeface.NORMAL), 3.2f);
        drawCenteredText(canvas, dateText, width / 2f, height * 0.27f,
            dp(16), theme[4], Typeface.create("sans-serif", Typeface.NORMAL), 0f);

        float gap = dp(4);
        float colonWidth = dp(13);
        float availableTileWidth = (width - dp(32) - colonWidth * 2f - gap * 6f) / 6f;
        float tileWidth = Math.min(dp(62), availableTileWidth) * sizePercent / 100f;
        float tileHeight = Math.min(tileWidth * 1.14f, height * 0.19f);
        float groupWidth = tileWidth * 6f + gap * 6f + colonWidth * 2f;
        float left = (width - groupWidth) / 2f;
        float top = height * 0.36f;
        float digitSize = tileHeight * 0.69f;

        for (int digitIndex = 0; digitIndex < timeText.length(); digitIndex++) {
            float digitX = left + digitIndex * (tileWidth + gap)
                + (digitIndex >= 2 ? colonWidth : 0f)
                + (digitIndex >= 4 ? colonWidth : 0f);
            drawDigit(canvas, timeText.charAt(digitIndex), digitX, top,
                tileWidth, tileHeight, digitSize, theme);
        }
        drawColon(canvas, left + tileWidth * 2f + gap * 2f, top, tileHeight, colonWidth, theme);
        drawColon(canvas, left + tileWidth * 4f + gap * 4f + colonWidth,
            top, tileHeight, colonWidth, theme);

        if (!periodText.isEmpty()) {
            drawCenteredText(canvas, periodText, width / 2f, top + tileHeight + dp(24),
                dp(12), theme[5], Typeface.create("sans-serif-medium", Typeface.NORMAL), 1.5f);
        }

        float controlWidth = (width - dp(44)) / 2f;
        float controlHeight = dp(38);
        float controlTop = height * 0.73f;
        fontButton.set(dp(16), controlTop, dp(16) + controlWidth, controlTop + controlHeight);
        colorButton.set(width / 2f + dp(6), controlTop,
            width - dp(16), controlTop + controlHeight);
        drawControl(canvas, fontButton, "FONT  " + FONT_NAMES[fontIndex], theme);
        drawControl(canvas, colorButton, "COLOR  " + COLOR_NAMES[colorIndex], theme);

        float sizeTop = controlTop + controlHeight + dp(10);
        float sizeButtonWidth = dp(48);
        smallerButton.set(width / 2f - dp(88), sizeTop,
            width / 2f - dp(88) + sizeButtonWidth, sizeTop + controlHeight);
        largerButton.set(width / 2f + dp(40), sizeTop,
            width / 2f + dp(40) + sizeButtonWidth, sizeTop + controlHeight);
        drawControl(canvas, smallerButton, "-", theme);
        drawControl(canvas, largerButton, "+", theme);
        drawCenteredText(canvas, "SIZE  " + sizePercent + "%", width / 2f,
            sizeTop + controlHeight * 0.64f, dp(11), theme[4],
            Typeface.create("sans-serif-medium", Typeface.NORMAL), 0f);
        drawCenteredText(canvas, "TAP CLOCK TO SWITCH 12 / 24 HOUR", width / 2f,
            height * 0.94f, dp(10), theme[4],
            Typeface.create("sans-serif-medium", Typeface.NORMAL), 1.3f);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float x = event.getX();
            float y = event.getY();
            if (fontButton.contains(x, y)) {
                fontIndex = (fontIndex + 1) % FONT_NAMES.length;
                preferences.edit().putInt("font", fontIndex).apply();
            } else if (colorButton.contains(x, y)) {
                colorIndex = (colorIndex + 1) % COLOR_NAMES.length;
                preferences.edit().putInt("color", colorIndex).apply();
            } else if (smallerButton.contains(x, y)) {
                sizePercent = Math.max(70, sizePercent - 10);
                preferences.edit().putInt("size", sizePercent).apply();
            } else if (largerButton.contains(x, y)) {
                sizePercent = Math.min(120, sizePercent + 10);
                preferences.edit().putInt("size", sizePercent).apply();
            } else {
                use24Hour = !use24Hour;
                preferences.edit().putBoolean("24-hour", use24Hour).apply();
            }
            performClick();
            invalidate();
            return true;
        }
        return event.getAction() == MotionEvent.ACTION_DOWN || super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private void updateClockText() {
        Date now = new Date();
        Locale locale = Locale.getDefault();
        timeText = new SimpleDateFormat(use24Hour ? "HH:mm:ss" : "hh:mm:ss", locale).format(now);
        dateText = new SimpleDateFormat("EEEE, MMMM d", locale).format(now);
        periodText = use24Hour
                ? ""
                : new SimpleDateFormat("a", locale).format(now).toUpperCase(locale);
        second = Integer.parseInt(new SimpleDateFormat("ss", Locale.US).format(now));
        setContentDescription(dateText + ", " + timeText
                + (periodText.isEmpty() ? "" : " " + periodText)
                + ". Tap clock to switch 12 or 24 hour time. Font: " + FONT_NAMES[fontIndex]
                + ". Color: " + COLOR_NAMES[colorIndex] + ". Size: " + sizePercent + " percent.");
    }

    private void drawDigit(Canvas canvas, char digit, float x, float y,
                           float width, float height, float textSize, int[] theme) {
        rect.set(x, y, x + width, y + height);
        float radius = dp(9);
        paint.setColor(theme[1]);
        canvas.drawRoundRect(rect, radius, radius, paint);

        float middle = y + height / 2f;
        rect.set(x + 1, y + 1, x + width - 1, middle);
        paint.setColor(theme[2]);
        canvas.drawRoundRect(rect, radius - 1, radius - 1, paint);
        canvas.drawRect(x + 1, middle - radius, x + width - 1, middle, paint);
        paint.setColor(theme[0]);
        canvas.drawRect(x + dp(5), middle - dp(0.5f), x + width - dp(5), middle + dp(0.5f), paint);

        paint.setColor(theme[3]);
        paint.setTypeface(Typeface.create(FONT_FAMILIES[fontIndex], Typeface.BOLD));
        paint.setTextSize(textSize);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.getTextBounds(String.valueOf(digit), 0, 1, textBounds);
        float baseline = y + (height - textBounds.height()) / 2f - textBounds.top;
        int save = canvas.save();
        canvas.clipRect(x, y, x + width, middle);
        canvas.drawText(String.valueOf(digit), x + width / 2f, baseline, paint);
        canvas.restoreToCount(save);
        save = canvas.save();
        canvas.clipRect(x, middle, x + width, y + height);
        canvas.drawText(String.valueOf(digit), x + width / 2f, baseline, paint);
        canvas.restoreToCount(save);
    }

    private void drawColon(Canvas canvas, float x, float y, float height,
                           float width, int[] theme) {
        paint.setColor(second % 2 == 0 ? theme[5] : theme[4]);
        float centerX = x + width / 2f;
        float dotRadius = dp(2.5f);
        canvas.drawCircle(centerX, y + height * 0.38f, dotRadius, paint);
        canvas.drawCircle(centerX, y + height * 0.64f, dotRadius, paint);
    }

    private void drawControl(Canvas canvas, RectF bounds, String label, int[] theme) {
        paint.setColor(theme[1]);
        canvas.drawRoundRect(bounds, dp(6), dp(6), paint);
        drawCenteredText(canvas, label, bounds.centerX(),
                bounds.centerY() + dp(4), dp(10), theme[3],
                Typeface.create("sans-serif-medium", Typeface.NORMAL), 0f);
    }

    private void drawCenteredText(Canvas canvas, String text, float x, float baseline,
                                  float size, int color, Typeface typeface, float letterSpacing) {
        paint.setColor(color);
        paint.setTextSize(size);
        paint.setTypeface(typeface);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setLetterSpacing(letterSpacing);
        canvas.drawText(text, x, baseline, paint);
        paint.setLetterSpacing(0f);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
