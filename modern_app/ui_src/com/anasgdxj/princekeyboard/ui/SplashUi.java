package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Native branded splash. MainActivity keeps its original timer and routing logic. */
public final class SplashUi {
    private static final int MIDNIGHT = Color.rgb(11, 18, 32);
    private static final int GOLD = Color.rgb(213, 181, 109);
    private static final int TEXT = Color.rgb(244, 240, 230);

    private SplashUi() {}

    public static View create(Activity activity) {
        if (activity == null) throw new IllegalArgumentException("SplashUi requires Activity");

        LinearLayout root = new LinearLayout(activity);
        root.setId(0x7f080069);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(MIDNIGHT);
        root.setPadding(dp(activity, 24), dp(activity, 24), dp(activity, 24), dp(activity, 24));

        // MainActivity.initialize() binds these legacy views before initializeLogic()
        // applies the image tint. Preserve their IDs in the redesigned splash hierarchy.
        ImageView legacyImage = new ImageView(activity);
        legacyImage.setId(0x7f080044); // R.id.imageview1
        legacyImage.setVisibility(View.INVISIBLE);
        root.addView(legacyImage, new LinearLayout.LayoutParams(1, 1));

        TextView legacyText = new TextView(activity);
        legacyText.setId(0x7f08004a); // R.id.textview2
        legacyText.setVisibility(View.INVISIBLE);
        root.addView(legacyText, new LinearLayout.LayoutParams(1, 1));

        TextView mark = new TextView(activity);
        mark.setText("A");
        mark.setTextColor(GOLD);
        mark.setTextSize(68);
        mark.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        mark.setGravity(Gravity.CENTER);
        GradientDrawable emblem = new GradientDrawable();
        emblem.setShape(GradientDrawable.OVAL);
        emblem.setColor(Color.rgb(18, 29, 48));
        emblem.setStroke(dp(activity, 2), GOLD);
        mark.setBackground(emblem);
        mark.setElevation(dp(activity, 8));
        mark.setContentDescription("شعار حرف A الذهبي");
        root.addView(mark, new LinearLayout.LayoutParams(dp(activity, 124), dp(activity, 124)));

        TextView title = new TextView(activity);
        title.setText("كيبورد البرنس أنس");
        title.setTextColor(TEXT);
        title.setTextSize(23);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setGravity(Gravity.CENTER);
        title.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(activity, 20);
        root.addView(title, titleParams);

        TextView subtitle = new TextView(activity);
        subtitle.setText("تجربة كتابة عربية بتفاصيلك");
        subtitle.setTextColor(GOLD);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(activity, 8);
        root.addView(subtitle, subtitleParams);

        KeyboardDesignSystem.animateOnEnter(root);
        return root;
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
