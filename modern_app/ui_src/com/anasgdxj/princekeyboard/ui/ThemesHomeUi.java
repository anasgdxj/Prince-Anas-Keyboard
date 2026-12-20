package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.webkit.WebView;
import android.preference.PreferenceManager;
import android.widget.Toast;

/**
 * Native presentation for the legacy theme catalogue.
 * ThemesHomeActivity remains the owner of all search, list, preview, download,
 * permission and navigation behavior. Every view it binds is recreated here
 * using the original resource ID and widget type.
 */
public final class ThemesHomeUi {
    private static final int MIDNIGHT = Color.rgb(13, 15, 20);
    private static final int SURFACE = Color.rgb(22, 25, 34);
    private static final int RAISED = Color.rgb(29, 34, 45);
    private static final int GOLD = Color.rgb(245, 183, 66);
    private static final int IVORY = Color.WHITE;
    private static final int MUTED = Color.rgb(148, 155, 164);

    private static final int ID_LINEAR1 = 0x7f080069;
    private static final int ID_LINEAR2 = 0x7f08006a;
    private static final int ID_LINEAR3 = 0x7f08006b;
    private static final int ID_LINEAR4 = 0x7f080045;
    private static final int ID_LINEAR5 = 0x7f080063;
    private static final int ID_BACK = 0x7f080044;
    private static final int ID_SEARCH = 0x7f0800af;
    private static final int ID_TITLE = 0x7f080062;
    private static final int ID_CLEAR = 0x7f080049;
    private static final int ID_SEARCH_ACTION = 0x7f080046;
    private static final int ID_WEB = 0x7f0800c8;
    private static final int ID_LIST = 0x7f0800ad;
    private static final int ID_PROGRESS = 0x7f0800ae;

    private ThemesHomeUi() {}

    public static View create(Activity activity) {
        if (activity == null) throw new IllegalArgumentException("ThemesHomeUi requires Activity");
        if (activity.getWindow() != null) {
            activity.getWindow().setStatusBarColor(MIDNIGHT);
            activity.getWindow().setNavigationBarColor(MIDNIGHT);
        }

        LinearLayout root = linear(activity, View.NO_ID, LinearLayout.VERTICAL);
        root.setBackgroundColor(MIDNIGHT);

        // These IDs are directly recolored and toggled by the legacy Activity.
        LinearLayout headerFrame = linear(activity, ID_LINEAR4, LinearLayout.VERTICAL);
        headerFrame.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        headerFrame.setBackground(round(SURFACE, dp(activity, 18)));
        LinearLayout.LayoutParams frameParams = new LinearLayout.LayoutParams(-1, -2);
        frameParams.setMargins(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 8));
        root.addView(headerFrame, frameParams);

        // Two-level responsive header: title/navigation above, search controls below.
        // Keep every legacy view ID and widget type so ThemesHomeActivity callbacks remain intact.
        LinearLayout header = linear(activity, ID_LINEAR1, LinearLayout.VERTICAL);
        header.setPadding(dp(activity, 4), dp(activity, 3), dp(activity, 4), dp(activity, 3));
        header.setBackgroundColor(SURFACE);

        LinearLayout titleRow = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView back = image(activity, ID_BACK, android.R.drawable.ic_media_previous, "رجوع");
        titleRow.addView(back, iconParams(activity));

        TextView title = text(activity, ID_TITLE, "معرض الثيمات", 19, GOLD, true);
        title.setGravity(Gravity.CENTER);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, dp(activity, 44), 1f));
        header.addView(titleRow, new LinearLayout.LayoutParams(-1, dp(activity, 46)));

        LinearLayout searchRow = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText search = new EditText(activity);
        search.setId(ID_SEARCH);
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setTextColor(IVORY);
        search.setHintTextColor(MUTED);
        search.setHint("ابحث عن ثيم...");
        search.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        search.setTextDirection(View.TEXT_DIRECTION_RTL);
        search.setPadding(dp(activity, 12), dp(activity, 8), dp(activity, 12), dp(activity, 8));
        search.setBackground(round(RAISED, dp(activity, 12)));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(0, dp(activity, 46), 1f);
        searchParams.setMargins(dp(activity, 5), dp(activity, 5), dp(activity, 5), dp(activity, 3));
        searchRow.addView(search, searchParams);

        ImageView clear = image(activity, ID_CLEAR,
                android.R.drawable.ic_menu_close_clear_cancel, "مسح البحث");
        searchRow.addView(clear, iconParams(activity));
        ImageView searchAction = image(activity, ID_SEARCH_ACTION,
                android.R.drawable.ic_menu_search, "بحث في الثيمات");
        LinearLayout.LayoutParams actionParams = iconParams(activity);
        actionParams.leftMargin = dp(activity, 5);
        searchRow.addView(searchAction, actionParams);
        header.addView(searchRow, new LinearLayout.LayoutParams(-1, dp(activity, 52)));
        headerFrame.addView(header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout divider = linear(activity, ID_LINEAR2, LinearLayout.HORIZONTAL);
        divider.setBackgroundColor(GOLD);
        root.addView(divider, new LinearLayout.LayoutParams(-1, dp(activity, 1)));

        LinearLayout content = linear(activity, ID_LINEAR3, LinearLayout.VERTICAL);
        content.setBackgroundColor(MIDNIGHT);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        contentParams.setMargins(dp(activity, 12), dp(activity, 8), dp(activity, 12), 0);
        root.addView(content, contentParams);

        LinearLayout themeHeader = linear(activity, View.NO_ID, LinearLayout.VERTICAL);
        TextView themeTitle = text(activity, View.NO_ID, "مظاهر لوحة المفاتيح", 15, IVORY, true);
        themeTitle.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        themeHeader.addView(themeTitle, new LinearLayout.LayoutParams(-1, dp(activity, 26)));
        TextView themeHint = text(activity, View.NO_ID, "معاينة سريعة وتطبيق فوري", 11, MUTED, false);
        themeHint.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        themeHeader.addView(themeHint, new LinearLayout.LayoutParams(-1, dp(activity, 20)));
        HorizontalScrollView themeScroll = new HorizontalScrollView(activity);
        themeScroll.setHorizontalScrollBarEnabled(false);
        themeScroll.setClipToPadding(false);
        themeScroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout themeChoices = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        themeChoices.setPadding(0, dp(activity, 6), 0, dp(activity, 8));
        themeScroll.addView(themeChoices, new HorizontalScrollView.LayoutParams(-2, -2));
        addThemeChoice(activity, themeChoices, "أسود كربوني", "15",
                Color.rgb(13, 15, 20), Color.rgb(22, 25, 34),
                Color.rgb(245, 183, 66), Color.WHITE);
        addThemeChoice(activity, themeChoices, "أبيض خزفي", "16",
                Color.rgb(240, 241, 244), Color.WHITE,
                Color.rgb(91, 103, 119), Color.rgb(32, 36, 43));
        addThemeChoice(activity, themeChoices, "ألوان الشفق", "17",
                Color.rgb(16, 26, 38), Color.rgb(38, 54, 75),
                Color.rgb(65, 108, 114), Color.WHITE);
        addThemeChoice(activity, themeChoices, "أبيض وأسود", "18",
                Color.BLACK, Color.WHITE, Color.rgb(191, 196, 204), Color.BLACK);
        addThemeChoice(activity, themeChoices, "وردي هادئ", "19",
                Color.rgb(33, 19, 29), Color.rgb(73, 39, 56),
                Color.rgb(139, 82, 107), Color.rgb(255, 244, 250));
        content.addView(themeHeader, new LinearLayout.LayoutParams(-1, -2));
        content.addView(themeScroll, new LinearLayout.LayoutParams(-1, -2));

        // Keep the original WebView available for its clients and download
        // callbacks, but prevent it from covering the live ListView catalogue.
        WebView web = new WebView(activity);
        web.setId(ID_WEB);
        web.setVisibility(View.GONE);
        content.addView(web, new LinearLayout.LayoutParams(1, 1));

        ListView list = new ListView(activity);
        list.setId(ID_LIST);
        list.setBackgroundColor(MIDNIGHT);
        list.setCacheColorHint(Color.TRANSPARENT);
        list.setDivider(new android.graphics.drawable.ColorDrawable(Color.rgb(42, 48, 59)));
        list.setDividerHeight(dp(activity, 1));
        list.setPadding(dp(activity, 4), dp(activity, 4), dp(activity, 4), dp(activity, 12));
        list.setClipToPadding(false);
        list.setVerticalScrollBarEnabled(false);
        content.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout progressPanel = linear(activity, ID_LINEAR5, LinearLayout.VERTICAL);
        progressPanel.setGravity(Gravity.CENTER);
        progressPanel.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 12));
        progressPanel.setBackgroundColor(MIDNIGHT);
        ProgressBar progress = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progress.setId(ID_PROGRESS);
        progress.setIndeterminate(true);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(GOLD));
        progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(GOLD));
        progressPanel.addView(progress, new LinearLayout.LayoutParams(dp(activity, 112), dp(activity, 4)));
        root.addView(progressPanel, new LinearLayout.LayoutParams(-1, dp(activity, 36)));
        KeyboardDesignSystem.animateOnEnter(root);
        return root;
    }

    private static void addThemeChoice(Activity activity, LinearLayout row, String label,
                                       String skinIndex, int background, int keyColor,
                                       int accent, int textColor) {
        LinearLayout tile = linear(activity, View.NO_ID, LinearLayout.VERTICAL);
        tile.setPadding(dp(activity, 11), dp(activity, 10), dp(activity, 11), dp(activity, 10));
        tile.setBackground(round(SURFACE, dp(activity, 16)));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setContentDescription("تطبيق ثيم " + label);
        LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(dp(activity, 142), dp(activity, 126));
        tileParams.leftMargin = dp(activity, 5);
        tileParams.rightMargin = dp(activity, 5);
        row.addView(tile, tileParams);

        LinearLayout preview = linear(activity, View.NO_ID, LinearLayout.VERTICAL);
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(dp(activity, 8), dp(activity, 7), dp(activity, 8), dp(activity, 7));
        preview.setBackground(round(background, dp(activity, 12)));
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1, dp(activity, 65));
        tile.addView(preview, previewParams);

        LinearLayout keys = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        keys.setGravity(Gravity.CENTER);
        preview.addView(keys, new LinearLayout.LayoutParams(-1, -1));
        String[] glyphs = {"Q", "W", "E"};
        for (int i = 0; i < glyphs.length; i++) {
            TextView key = text(activity, View.NO_ID, glyphs[i], 12,
                    i == 1 ? accent : textColor, true);
            key.setGravity(Gravity.CENTER);
            key.setBackground(round(keyColor, dp(activity, 7)));
            LinearLayout.LayoutParams keyParams = new LinearLayout.LayoutParams(0, dp(activity, 34), 1f);
            keyParams.setMargins(dp(activity, 3), 0, dp(activity, 3), 0);
            keys.addView(key, keyParams);
        }

        TextView name = text(activity, View.NO_ID, label, 12, IVORY, true);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, dp(activity, 22));
        nameParams.topMargin = dp(activity, 5);
        tile.addView(name, nameParams);

        TextView action = text(activity, View.NO_ID, "اضغط للتفعيل", 10, MUTED, false);
        action.setGravity(Gravity.CENTER);
        tile.addView(action, new LinearLayout.LayoutParams(-1, dp(activity, 18)));

        tile.setOnClickListener(view -> {
            KeyboardDesignSystem.animatePress(view);
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
            boolean saved = preferences.edit()
                    .putString("pref_keyboard_layout_20100902", skinIndex)
                    .putString("external_skin", "")
                    .commit();
            if (saved) {
                Toast.makeText(activity, "تم تطبيق مظهر " + label, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(activity, "تعذر حفظ المظهر، حاول مجدداً", Toast.LENGTH_SHORT).show();
            }
        });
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
        v.setPadding(dp(a, 9), dp(a, 9), dp(a, 9), dp(a, 9));
        v.setBackground(round(RAISED, dp(a, 12)));
        v.setContentDescription(description);
        v.setClickable(true);
        v.setFocusable(true);
        return v;
    }

    private static LinearLayout.LayoutParams iconParams(Activity a) {
        return new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44));
    }

    private static GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        d.setStroke(1, Color.rgb(42, 48, 59));
        return d;
    }

    private static int dp(Activity a, int value) {
        return Math.round(value * a.getResources().getDisplayMetrics().density);
    }
}
