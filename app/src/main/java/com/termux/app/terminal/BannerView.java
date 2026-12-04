package com.termux.app.terminal;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/** Fixed rainbow banner above the terminal. Big letters are drawn as blocks, so no font is needed. */
public class BannerView extends View {

    private static final String LINE_ONE = "10X HASAN";
    private static final String LINE_TWO = "OFFICIAL";
    private static final String SUBTITLE = "DEVELOPER HASAN OFFICIAL";

    private static final String LETTERS = "10XHASNOFICL";
    private static final String[][] GLYPHS = {
        {"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."}, // 1
        {".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."}, // 0
        {"#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"}, // X
        {"#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"}, // H
        {".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"}, // A
        {".####", "#....", "#....", ".###.", "....#", "....#", "####."}, // S
        {"#...#", "##..#", "##..#", "#.#.#", "#..##", "#..##", "#...#"}, // N
        {".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."}, // O
        {"#####", "#....", "#....", "####.", "#....", "#....", "#...."}, // F
        {"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"}, // I
        {".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."}, // C
        {"#....", "#....", "#....", "#....", "#....", "#....", "#####"}  // L
    };

    private static final int[] RAINBOW = {
        0xFFFF3B30, 0xFFFF9500, 0xFFFFE600, 0xFF34E04A, 0xFF00D5FF, 0xFF4D7CFF, 0xFFD85BFF
    };

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public BannerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        // In landscape, do not let the banner take over the screen.
        float limit = getResources().getDisplayMetrics().heightPixels * 0.35f;
        setMeasuredDimension(width, (int) Math.min(width * 0.42f, limit));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        paint.setShader(new LinearGradient(0, 0, w, 0, RAINBOW, null, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float stroke = Math.max(2f, h * 0.012f);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        canvas.drawRect(stroke, stroke, w - stroke, h - stroke, paint);
        canvas.drawLine(stroke, h * 0.74f, w - stroke, h * 0.74f, paint);

        paint.setStyle(Paint.Style.FILL);
        float unit = Math.min(w * 0.90f / columns(LINE_ONE), h * 0.27f / 7);
        float first = columns(LINE_ONE) * unit;
        float left = (w - first) / 2;
        drawWord(canvas, LINE_ONE, left, h * 0.07f, unit);
        // Second line is aligned to the right edge of the first line.
        drawWord(canvas, LINE_TWO, left + first - columns(LINE_TWO) * unit, h * 0.40f, unit);

        paint.setTextSize(h * 0.11f);
        float textWidth = paint.measureText(SUBTITLE);
        if (textWidth > w * 0.92f) paint.setTextSize(h * 0.11f * w * 0.92f / textWidth);
        canvas.drawText(SUBTITLE, w / 2, h * 0.87f - (paint.ascent() + paint.descent()) / 2, paint);
    }

    private static int columns(String word) {
        int total = -1;
        for (int i = 0; i < word.length(); i++) total += word.charAt(i) == ' ' ? 3 : 6;
        return total;
    }

    private void drawWord(Canvas canvas, String word, float x, float y, float unit) {
        for (int i = 0; i < word.length(); i++) {
            int index = LETTERS.indexOf(word.charAt(i));
            if (index < 0) {
                x += 3 * unit;
                continue;
            }
            for (int row = 0; row < 7; row++) {
                for (int col = 0; col < 5; col++) {
                    if (GLYPHS[index][row].charAt(col) == '#') {
                        canvas.drawRect(x + col * unit, y + row * unit,
                            x + (col + 1) * unit + 0.5f, y + (row + 1) * unit + 0.5f, paint);
                    }
                }
            }
            x += 6 * unit;
        }
    }
}
