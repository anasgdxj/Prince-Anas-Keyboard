package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

public final class KeyboardDesignSystem {
    public static final int MIDNIGHT = Color.rgb(11, 18, 32);
    public static final int SURFACE = Color.rgb(18, 29, 48);
    public static final int RAISED = Color.rgb(27, 41, 64);
    public static final int GOLD = Color.rgb(213, 181, 109);
    public static final int IVORY = Color.rgb(244, 240, 230);
    public static final int MUTED = Color.rgb(174, 184, 200);
    public static final int BORDER = Color.rgb(87, 76, 52);

    private KeyboardDesignSystem() {
    }

    public static void applyWindow(Activity activity) {
        if (activity == null || activity.getWindow() == null) {
            return;
        }
        activity.getWindow().setStatusBarColor(MIDNIGHT);
        activity.getWindow().setNavigationBarColor(MIDNIGHT);
        activity.getWindow().getDecorView().setSystemUiVisibility(0);
    }

    public static GradientDrawable surface(Context context, int fill, int stroke, float radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, radiusDp));
        drawable.setStroke(dp(context, 1), stroke);
        return drawable;
    }

    public static GradientDrawable pill(Context context, int fill, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, 24));
        drawable.setStroke(dp(context, 1), stroke);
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
