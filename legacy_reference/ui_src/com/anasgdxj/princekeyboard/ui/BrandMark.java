package com.anasgdxj.princekeyboard.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/** Draws the approved gold A emblem without referencing legacy brand artwork. */
public final class BrandMark {
    private static final int SIZE = 256;
    private BrandMark() {}

    public static Bitmap create() {
        Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.rgb(18, 29, 48));
        canvas.drawCircle(SIZE / 2f, SIZE / 2f, 122f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        paint.setColor(Color.rgb(213, 181, 109));
        canvas.drawCircle(SIZE / 2f, SIZE / 2f, 122f, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(164f);
        paint.setColor(Color.rgb(213, 181, 109));
        Paint.FontMetrics metrics = paint.getFontMetrics();
        float baseline = SIZE / 2f - (metrics.ascent + metrics.descent) / 2f;
        canvas.drawText("A", SIZE / 2f, baseline, paint);
        return bitmap;
    }
}
