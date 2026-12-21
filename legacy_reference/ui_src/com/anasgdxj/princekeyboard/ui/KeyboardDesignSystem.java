package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

public final class KeyboardDesignSystem {
    public static final int BACKGROUND = Color.rgb(13, 15, 20);
    public static final int MIDNIGHT = BACKGROUND;
    public static final int SURFACE = Color.rgb(22, 25, 34);
    public static final int RAISED = Color.rgb(29, 34, 45);
    public static final int GOLD = Color.rgb(245, 183, 66);
    public static final int ACCENT = GOLD;
    public static final int IVORY = Color.WHITE;
    public static final int MUTED = Color.rgb(148, 155, 164);
    public static final int BORDER = Color.rgb(42, 48, 59);
    public static final int SUCCESS = Color.rgb(44, 191, 128);
    public static final int PRESSED = Color.rgb(38, 44, 56);

    private KeyboardDesignSystem() {
    }

    public static void applyWindow(Activity activity) {
        if (activity == null || activity.getWindow() == null) {
            return;
        }
        activity.getWindow().setStatusBarColor(BACKGROUND);
        activity.getWindow().setNavigationBarColor(BACKGROUND);
        activity.getWindow().getDecorView().setSystemUiVisibility(0);
    }

    public static GradientDrawable surface(Context context, int fill, int stroke, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, radiusDp));
        drawable.setStroke(dp(context, 1), stroke == Color.TRANSPARENT ? Color.TRANSPARENT : BORDER);
        return drawable;
    }

    public static GradientDrawable card(Context context) {
        return surface(context, SURFACE, BORDER, 16f);
    }

    public static GradientDrawable pill(Context context, int fill, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, 24));
        drawable.setStroke(dp(context, 1), BORDER);
        return drawable;
    }

    public static GradientDrawable primaryAction(Context context) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(GOLD);
        drawable.setCornerRadius(dp(context, 14));
        return drawable;
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static void animateOnEnter(View view) {
        if (view == null) {
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(dp(view.getContext(), 9));
        view.post(() -> {
            if (view.getParent() == null) {
                view.setAlpha(1f);
                view.setTranslationY(0f);
                return;
            }
            view.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(230L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        });
    }

    public static void animateNavigation(Activity activity) {
        if (activity != null) {
            activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }
    }

    public static void animatePress(View view) {
        if (view == null) {
            return;
        }
        view.animate().cancel();
        view.setScaleX(1f);
        view.setScaleY(1f);
        view.animate()
                .scaleX(0.97f)
                .scaleY(0.97f)
                .setDuration(75L)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(110L)
                        .start())
                .start();
    }
}
