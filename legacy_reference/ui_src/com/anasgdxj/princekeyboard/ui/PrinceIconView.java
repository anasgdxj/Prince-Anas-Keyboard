package com.anasgdxj.princekeyboard.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.widget.ImageView;

public final class PrinceIconView extends ImageView {
    public enum Icon {
        HOME, KEYBOARD, SHORTCUTS, PALETTE, SETTINGS, LANGUAGE, SHARE, INFO,
        BACK, ADD, SEARCH, IMPORT, EXPORT, EDIT, DELETE, CHECK, CLOSE, MENU,
        SOUND, VIBRATION, SUGGESTIONS, HEIGHT, CAPS, SPACE, TIMER, RESET, COPY, MORE
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Icon icon;
    private int tint = KeyboardDesignSystem.GOLD;

    public PrinceIconView(Context context, Icon icon) {
        super(context);
        this.icon = icon == null ? Icon.INFO : icon;
        initialize();
    }

    public PrinceIconView(Context context) {
        super(context);
        this.icon = Icon.INFO;
        initialize();
    }


    public static Icon iconForDescription(String description) {
        String value = description == null ? "" : description;
        if (value.contains("قائمة")) return Icon.MENU;
        if (value.contains("إغلاق")) return Icon.CLOSE;
        if (value.contains("قنوات")) return Icon.SHARE;
        if (value.contains("متابعة") || value.contains("التالي")) return Icon.CHECK;
        if (value.contains("مسح")) return Icon.DELETE;
        if (value.contains("رجوع")) return Icon.BACK;
        if (value.contains("اختصار")) return Icon.SHORTCUTS;
        if (value.contains("ثيم") || value.contains("معرض") || value.contains("مظهر")) return Icon.PALETTE;
        if (value.contains("إعداد") || value.contains("تفضيل")) return Icon.SETTINGS;
        if (value.contains("لغة") || value.contains("اللغات") || value.contains("زخرفة")) return Icon.LANGUAGE;
        if (value.contains("مشاركة") || value.contains("شارك")) return Icon.SHARE;
        if (value.contains("بحث")) return Icon.SEARCH;
        if (value.contains("إضافة")) return Icon.ADD;
        if (value.contains("استيراد")) return Icon.IMPORT;
        if (value.contains("تصدير")) return Icon.EXPORT;
        if (value.contains("حذف") || value.contains("مسح")) return Icon.DELETE;
        if (value.contains("تعديل")) return Icon.EDIT;
        if (value.contains("لوحة") || value.contains("كيبورد") || value.contains("مفاتيح")) return Icon.KEYBOARD;
        if (value.contains("حول") || value.contains("معلومات")) return Icon.INFO;
        return Icon.INFO;
    }

    private void initialize() {
        setScaleType(ScaleType.CENTER_INSIDE);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        paint.setColor(tint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.8f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setIcon(Icon value) {
        icon = value == null ? Icon.INFO : value;
        invalidate();
    }

    public void setTint(int color) {
        tint = color;
        paint.setColor(color);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (icon == null) {
            return;
        }
        float size = Math.min(getWidth(), getHeight());
        if (size <= 0f) {
            return;
        }
        int save = canvas.save();
        float inset = Math.max(0f, Math.min(getPaddingLeft(), getPaddingTop()));
        float iconSize = Math.max(1f, size - inset * 2f);
        canvas.translate((getWidth() - iconSize) / 2f, (getHeight() - iconSize) / 2f);
        canvas.scale(iconSize / 24f, iconSize / 24f);
        paint.setColor(tint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.8f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        drawIcon(canvas, icon);
        canvas.restoreToCount(save);
    }

    private void drawIcon(Canvas c, Icon value) {
        switch (value) {
            case HOME:
                path(c, 3, 11, 12, 3, 21, 11);
                path(c, 5, 10, 5, 21, 19, 21, 19, 10);
                path(c, 10, 21, 10, 15, 14, 15, 14, 21);
                break;
            case KEYBOARD:
                roundRect(c, 2.5f, 5, 21.5f, 19, 2.2f);
                for (int row = 0; row < 2; row++) {
                    for (int col = 0; col < 5; col++) {
                        float x = 5f + col * 3.55f;
                        float y = 9f + row * 4.1f;
                        roundRect(c, x, y, x + 1.7f, y + 1.8f, 0.45f);
                    }
                }
                line(c, 8, 16.5f, 16, 16.5f);
                break;
            case SHORTCUTS:
                roundRect(c, 2.5f, 5, 15f, 11, 3f);
                roundRect(c, 9f, 13, 21.5f, 19, 3f);
                path(c, 9, 8, 12, 8, 15, 11, 18, 14);
                break;
            case PALETTE:
                path(c, 12, 3, 5, 5, 2.5f, 11, 4, 17, 9, 21, 16, 21, 20, 18, 21, 14, 18, 12, 15, 12, 13, 10, 12, 7, 11, 5, 8, 5, 6, 7, 7, 10, 10, 10, 12, 8, 14, 6, 12, 3);
                dot(c, 8, 13, 1f);
                dot(c, 12, 17, 1f);
                dot(c, 16, 8, 1f);
                break;
            case SETTINGS:
                circle(c, 12, 12, 3.1f);
                for (int i = 0; i < 8; i++) {
                    double angle = Math.PI * i / 4.0;
                    float sx = (float) (12 + Math.cos(angle) * 5.4);
                    float sy = (float) (12 + Math.sin(angle) * 5.4);
                    float ex = (float) (12 + Math.cos(angle) * 8.2);
                    float ey = (float) (12 + Math.sin(angle) * 8.2);
                    line(c, sx, sy, ex, ey);
                }
                circle(c, 12, 12, 8.2f);
                break;
            case LANGUAGE:
                circle(c, 12, 12, 9);
                path(c, 3.5f, 12, 20.5f, 12);
                path(c, 12, 3, 9, 7, 8, 12, 9, 17, 12, 21);
                path(c, 12, 3, 15, 7, 16, 12, 15, 17, 12, 21);
                break;
            case SHARE:
                line(c, 7, 12, 17, 6);
                line(c, 7, 12, 17, 18);
                circle(c, 5, 12, 2.5f);
                circle(c, 19, 5, 2.5f);
                circle(c, 19, 19, 2.5f);
                break;
            case INFO:
                circle(c, 12, 12, 9);
                line(c, 12, 10.5f, 12, 17);
                dot(c, 12, 7, 0.8f);
                break;
            case BACK:
                path(c, 14.5f, 5, 7.5f, 12, 14.5f, 19);
                line(c, 8, 12, 21, 12);
                break;
            case ADD:
                line(c, 12, 4, 12, 20);
                line(c, 4, 12, 20, 12);
                break;
            case SEARCH:
                circle(c, 10.5f, 10.5f, 6.5f);
                line(c, 15.5f, 15.5f, 21, 21);
                break;
            case IMPORT:
                path(c, 12, 3, 12, 15);
                path(c, 7, 10, 12, 15, 17, 10);
                path(c, 4, 17, 4, 21, 20, 21, 20, 17);
                break;
            case EXPORT:
                path(c, 12, 16, 12, 4);
                path(c, 7, 9, 12, 4, 17, 9);
                path(c, 4, 17, 4, 21, 20, 21, 20, 17);
                break;
            case EDIT:
                path(c, 4, 17, 3, 21, 7, 20, 20, 7, 17, 4, 4, 17);
                line(c, 15.5f, 5.5f, 18.5f, 8.5f);
                break;
            case DELETE:
                path(c, 4, 7, 20, 7);
                path(c, 9, 4, 15, 4);
                path(c, 6, 7, 7, 20, 17, 20, 18, 7);
                line(c, 10, 10, 10, 17);
                line(c, 14, 10, 14, 17);
                break;
            case CHECK:
                path(c, 4, 12, 9, 17, 20, 6);
                break;
            case CLOSE:
                path(c, 5, 5, 19, 19);
                path(c, 19, 5, 5, 19);
                break;
            case MENU:
                line(c, 4, 6, 20, 6);
                line(c, 4, 12, 20, 12);
                line(c, 4, 18, 20, 18);
                break;
            case SOUND:
                path(c, 3, 9, 7, 9, 12, 5, 12, 19, 7, 15, 3, 15, 3, 9);
                path(c, 16, 9, 18, 12, 16, 15);
                path(c, 18, 6, 22, 12, 18, 18);
                break;
            case VIBRATION:
                path(c, 3, 8, 1.5f, 10, 3, 12, 1.5f, 14, 3, 16);
                roundRect(c, 7, 5, 17, 19, 2);
                path(c, 21, 8, 22.5f, 10, 21, 12, 22.5f, 14, 21, 16);
                break;
            case SUGGESTIONS:
                path(c, 12, 2.5f, 14.3f, 9.7f, 21.5f, 12, 14.3f, 14.3f, 12, 21.5f, 9.7f, 14.3f, 2.5f, 12, 9.7f, 9.7f, 14.3f, 12, 2.5f);
                path(c, 19, 17, 20, 19, 22, 20, 20, 21, 19, 23, 18, 21, 16, 20, 18, 19, 19, 17);
                break;
            case HEIGHT:
                path(c, 7, 9, 12, 4, 17, 9);
                path(c, 7, 15, 12, 20, 17, 15);
                line(c, 12, 4, 12, 20);
                break;
            case CAPS:
                path(c, 4, 19, 12, 4, 20, 19);
                line(c, 7, 14, 17, 14);
                line(c, 9, 19, 15, 19);
                break;
            case SPACE:
                roundRect(c, 2.5f, 7, 21.5f, 17, 2);
                line(c, 8, 13.5f, 16, 13.5f);
                break;
            case TIMER:
                circle(c, 12, 13, 8);
                line(c, 12, 13, 12, 8);
                line(c, 12, 13, 16, 15);
                line(c, 9, 3, 15, 3);
                line(c, 12, 3, 12, 5);
                break;
            case RESET:
                path(c, 5, 9, 5, 4, 10, 4);
                path(c, 5, 5, 9, 4, 13, 4, 18, 7, 20, 12, 18, 18, 13, 20, 8, 19, 4, 15);
                break;
            case COPY:
                roundRect(c, 8, 4, 20, 17, 2);
                path(c, 5, 8, 4, 8, 4, 20, 16, 20, 16, 18);
                break;
            case MORE:
                dot(c, 5, 12, 1.45f);
                dot(c, 12, 12, 1.45f);
                dot(c, 19, 12, 1.45f);
                break;
        }
    }

    private void line(Canvas c, float x1, float y1, float x2, float y2) {
        c.drawLine(x1, y1, x2, y2, paint);
    }

    private void path(Canvas c, float... points) {
        if (points.length < 4 || points.length % 2 != 0) {
            return;
        }
        Path path = new Path();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            path.lineTo(points[i], points[i + 1]);
        }
        c.drawPath(path, paint);
    }

    private void circle(Canvas c, float x, float y, float radius) {
        c.drawCircle(x, y, radius, paint);
    }

    private void dot(Canvas c, float x, float y, float radius) {
        Paint.Style before = paint.getStyle();
        paint.setStyle(Paint.Style.FILL);
        c.drawCircle(x, y, radius, paint);
        paint.setStyle(before);
    }

    private void roundRect(Canvas c, float left, float top, float right, float bottom, float radius) {
        c.drawRoundRect(new RectF(left, top, right, bottom), radius, radius, paint);
    }
}
