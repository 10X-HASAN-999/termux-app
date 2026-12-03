package com.termux.app.terminal;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/** Fixed banner above the terminal. Characters are drawn on a grid so the box stays aligned. */
public class BannerView extends View {

    private static final String[] ROWS = {
        "╔═════════════════════════════════════════════════════════════════╗",
        "║   █████╗  █████╗ ██╗  ██╗    ██╗  ██╗ █████╗ ██╗   ██╗ █████╗   ║",
        "║  ██╔══██╗██╔══██╗╚██╗██╔╝    ██║  ██║██╔══██╗╚██╗ ██╔╝██╔══██╗  ║",
        "║  ███████║╚██████║ ╚███╔╝     ███████║███████║ ╚████╔╝ ███████║  ║",
        "║  ██╔══██║ ╚═══██║ ██╔██╗     ██╔══██║██╔══██║  ╚██╔╝  ██╔══██║  ║",
        "║  ██║  ██║ █████╔╝██╔╝ ██╗    ██║  ██║██║  ██║   ██║   ██║  ██║  ║",
        "║  ╚═╝  ╚═╝ ╚════╝ ╚═╝  ╚═╝    ╚═╝  ╚═╝╚═╝  ╚═╝   ╚═╝   ╚═╝  ╚═╝  ║",
        "╠═════════════════════════════════════════════════════════════════╣",
        "║                    DEVELOPER Hᴀʏᴀʙᴅ OFFICIAL                    ║",
        "╚═════════════════════════════════════════════════════════════════╝"
    };

    private static final int PINK = 0xFFFF5FD7;
    private static final int LIME = 0xFF87FF00;
    private static final int TITLE_ROW = ROWS.length - 2;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float cellWidth;
    private float cellHeight;

    public BannerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        // Limit the size so the banner does not fill the screen in landscape.
        float maxCell = 6.5f * getResources().getDisplayMetrics().density;
        cellWidth = Math.min((float) width / ROWS[0].length(), maxCell);
        cellHeight = cellWidth * 1.9f;
        setMeasuredDimension(width, (int) Math.ceil(cellHeight * ROWS.length));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paint.setTextSize(cellWidth / 0.6f);
        float left = (getWidth() - cellWidth * ROWS[0].length()) / 2;
        for (int row = 0; row < ROWS.length; row++) {
            String line = ROWS[row];
            float baseline = row * cellHeight - paint.ascent();
            for (int col = 0; col < line.length(); col++) {
                boolean title = row == TITLE_ROW && col > 0 && col < line.length() - 1;
                paint.setColor(title ? LIME : PINK);
                paint.setTextScaleX(1f);
                String ch = line.substring(col, col + 1);
                float w = paint.measureText(ch);
                if (w > 0) paint.setTextScaleX(cellWidth / w);
                canvas.drawText(ch, left + col * cellWidth, baseline, paint);
            }
        }
    }
}
