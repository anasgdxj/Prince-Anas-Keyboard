package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Native About screen retaining the three legacy social ImageView click targets. */
public final class AboutUi {
    private static final int MIDNIGHT = Color.rgb(13, 15, 20);
    private static final int SURFACE = Color.rgb(22, 25, 34);
    private static final int RAISED = Color.rgb(29, 34, 45);
    private static final int GOLD = Color.rgb(245, 183, 66);
    private static final int IVORY = Color.WHITE;
    private static final int MUTED = Color.rgb(148, 155, 164);

    private static final int ID_SCROLL = 0x7f080040;
    private static final int ID_LINEAR1 = 0x7f080069;
    private static final int ID_LINEAR2 = 0x7f08006a;
    private static final int ID_LINEAR3 = 0x7f08006b;
    private static final int ID_LINEAR4 = 0x7f080045;
    private static final int ID_LINEAR5 = 0x7f080063;
    private static final int ID_LINEAR6 = 0x7f080065;
    private static final int ID_LINEAR7 = 0x7f080064;
    private static final int ID_LINEAR8 = 0x7f080066;
    private static final int ID_LINEAR9 = 0x7f080067;
    private static final int ID_IMAGE2 = 0x7f080049;
    private static final int ID_IMAGE3 = 0x7f080046;
    private static final int ID_IMAGE4 = 0x7f08004d;
    private static final int ID_IMAGE5 = 0x7f080051;
    private static final int ID_IMAGE6 = 0x7f080055;
    private static final int ID_IMAGE7 = 0x7f080059;
    private static final int ID_IMAGE8 = 0x7f080068;
    private static final int ID_TEXT1 = 0x7f080062;
    private static final int ID_TEXT2 = 0x7f08004a;
    private static final int ID_TEXT3 = 0x7f080047;
    private static final int ID_TEXT4 = 0x7f08004e;

    private AboutUi() {}

    public static View create(Activity activity) {
        if (activity == null) throw new IllegalArgumentException("AboutUi requires Activity");
        if (activity.getWindow() != null) {
            activity.getWindow().setStatusBarColor(MIDNIGHT);
            activity.getWindow().setNavigationBarColor(MIDNIGHT);
        }

        LinearLayout root = linear(activity, View.NO_ID, LinearLayout.VERTICAL);
        root.setBackgroundColor(MIDNIGHT);

        LinearLayout header = linear(activity, ID_LINEAR1, LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(activity, 18), dp(activity, 8), dp(activity, 18), dp(activity, 8));
        header.setBackgroundColor(SURFACE);
        TextView brand = text(activity, ID_TEXT1, "Prince Anas Keyboard", 19, GOLD, true);
        brand.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        header.addView(brand, new LinearLayout.LayoutParams(-1, dp(activity, 48)));
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(activity, 64)));

        ScrollView scroll = new ScrollView(activity);
        scroll.setId(ID_SCROLL);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout content = linear(activity, ID_LINEAR2, LinearLayout.VERTICAL);
        content.setPadding(dp(activity, 18), dp(activity, 18), dp(activity, 18), dp(activity, 26));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        LinearLayout hero = linear(activity, ID_LINEAR3, LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER);
        hero.setPadding(dp(activity, 18), dp(activity, 22), dp(activity, 18), dp(activity, 22));
        hero.setBackground(round(SURFACE, dp(activity, 24)));
        ImageView logo = new ImageView(activity);
        logo.setId(ID_IMAGE2);
        logo.setImageBitmap(BrandMark.create());
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setContentDescription("شعار كيبورد البرنس أنس");
        hero.addView(logo, new LinearLayout.LayoutParams(dp(activity, 112), dp(activity, 112)));
        TextView productTitle = text(activity, View.NO_ID, "كيبورد البرنس أنس", 20, IVORY, true);
        productTitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(activity, 12);
        hero.addView(productTitle, titleParams);
        TextView subtitle = text(activity, View.NO_ID,
                "تجربة كتابة عربية بتفاصيل أنيقة", 13, MUTED, false);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(activity, 5);
        hero.addView(subtitle, subtitleParams);
        content.addView(hero, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout versionCard = infoCard(activity, ID_LINEAR4, ID_IMAGE3, ID_TEXT2,
                android.R.drawable.ic_menu_info_details, "الإصدار الحالي", "Version: " + currentVersion(activity));
        addCard(content, versionCard, activity, 14);

        LinearLayout packageCard = infoCard(activity, ID_LINEAR5, ID_IMAGE4, ID_TEXT3,
                android.R.drawable.ic_menu_manage, "معرّف التطبيق", "com.anasgdxj.princekeyboard");
        addCard(content, packageCard, activity, 10);

        LinearLayout followTitle = linear(activity, ID_LINEAR7, LinearLayout.HORIZONTAL);
        followTitle.setGravity(Gravity.CENTER_VERTICAL);
        followTitle.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        followTitle.setBackground(round(RAISED, dp(activity, 16)));
        ImageView followIcon = image(activity, ID_IMAGE5, android.R.drawable.ic_menu_share, "متابعة القنوات");
        followTitle.addView(followIcon, new LinearLayout.LayoutParams(dp(activity, 42), dp(activity, 42)));
        TextView followText = text(activity, ID_TEXT4,
                "تابع القنوات الرسمية لتصلك التحديثات", 15, IVORY, true);
        followText.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        LinearLayout.LayoutParams followTextParams = new LinearLayout.LayoutParams(0, -2, 1f);
        followTextParams.rightMargin = dp(activity, 10);
        followTitle.addView(followText, followTextParams);
        addCard(content, followTitle, activity, 16);

        LinearLayout socials = linear(activity, ID_LINEAR6, LinearLayout.HORIZONTAL);
        socials.setGravity(Gravity.CENTER);
        socials.setPadding(dp(activity, 12), dp(activity, 16), dp(activity, 12), dp(activity, 16));
        socials.setBackground(round(SURFACE, dp(activity, 20)));
        socials.addView(social(activity, ID_IMAGE6, android.R.drawable.ic_menu_camera, "Instagram"),
                socialParams(activity));
        socials.addView(linear(activity, ID_LINEAR8, LinearLayout.VERTICAL),
                new LinearLayout.LayoutParams(0, 1, 1f));
        socials.addView(social(activity, ID_IMAGE7, android.R.drawable.ic_menu_send, "Telegram"),
                socialParams(activity));
        socials.addView(linear(activity, ID_LINEAR9, LinearLayout.VERTICAL),
                new LinearLayout.LayoutParams(0, 1, 1f));
        socials.addView(social(activity, ID_IMAGE8, android.R.drawable.ic_media_play, "YouTube"),
                socialParams(activity));
        addCard(content, socials, activity, 10);

        TextView credit = text(activity, View.NO_ID, "تطوير ANAS GDXJ", 12, MUTED, false);
        credit.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams creditParams = new LinearLayout.LayoutParams(-1, -2);
        creditParams.topMargin = dp(activity, 18);
        content.addView(credit, creditParams);
        KeyboardDesignSystem.animateOnEnter(root);
        return root;
    }

    private static LinearLayout infoCard(Activity a, int containerId, int iconId, int titleId,
                                         int icon, String title, String value) {
        LinearLayout card = linear(a, containerId, LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
        card.setBackground(round(SURFACE, dp(a, 16)));
        card.addView(image(a, iconId, icon, title),
                new LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)));
        LinearLayout texts = linear(a, View.NO_ID, LinearLayout.VERTICAL);
        TextView heading = text(a, titleId, title, 13, MUTED, false);
        TextView detail = text(a, View.NO_ID, value, 15, IVORY, true);
        detail.setTextDirection(View.TEXT_DIRECTION_LTR);
        texts.addView(heading, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(a, 3);
        texts.addView(detail, detailParams);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, -2, 1f);
        textParams.rightMargin = dp(a, 12);
        card.addView(texts, textParams);
        return card;
    }

    private static void addCard(LinearLayout parent, View card, Activity a, int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(a, topMargin);
        parent.addView(card, params);
    }

    private static LinearLayout linear(Activity a, int id, int orientation) {
        LinearLayout v = new LinearLayout(a);
        if (id != View.NO_ID) v.setId(id);
        v.setOrientation(orientation);
        v.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return v;
    }

    private static TextView text(Activity a, int id, String value, float size, int color, boolean bold) {
        TextView v = new TextView(a);
        if (id != View.NO_ID) v.setId(id);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        v.setTextDirection(View.TEXT_DIRECTION_RTL);
        v.setIncludeFontPadding(true);
        return v;
    }

    private static ImageView image(Activity a, int id, int drawable, String description) {
        PrinceIconView v = new PrinceIconView(a, PrinceIconView.iconForDescription(description));
        v.setId(id);
        v.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        v.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 8));
        v.setBackground(round(RAISED, dp(a, 12)));
        v.setContentDescription(description);
        return v;
    }

    private static ImageView social(Activity a, int id, int drawable, String description) {
        ImageView v = image(a, id, drawable, description);
        v.setBackground(round(RAISED, dp(a, 18)));
        v.setClickable(true);
        v.setFocusable(true);
        return v;
    }

    private static LinearLayout.LayoutParams socialParams(Activity a) {
        return new LinearLayout.LayoutParams(dp(a, 58), dp(a, 58));
    }

    private static GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        d.setStroke(1, Color.rgb(87, 76, 52));
        return d;
    }

    private static String currentVersion(Activity activity) {
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            return info.versionName == null || info.versionName.trim().isEmpty() ? "1.0.1" : info.versionName;
        } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
            return "1.0.1";
        }
    }

    private static int dp(Activity a, int value) {
        return Math.round(value * a.getResources().getDisplayMetrics().density);
    }
}
