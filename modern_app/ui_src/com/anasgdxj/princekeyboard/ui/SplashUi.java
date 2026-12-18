package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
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

        ImageView mark = new ImageView(activity);
        mark.setId(0x7f080044);
        mark.setImageResource(0x7f0204ac);
        mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mark.setContentDescription("شعار كيبورد البرنس أنس");
        root.addView(mark, new LinearLayout.LayoutParams(dp(activity, 124), dp(activity, 124)));

        TextView title = new TextView(activity);
        title.setId(0x7f08004a);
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

        return root;
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
