package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.webkit.WebView;

/**
 * Native presentation for the legacy theme catalogue.
 * ThemesHomeActivity remains the owner of all search, list, preview, download,
 * permission and navigation behavior. Every view it binds is recreated here
 * using the original resource ID and widget type.
 */
public final class ThemesHomeUi {
    private static final int MIDNIGHT = Color.rgb(11, 18, 32);
    private static final int SURFACE = Color.rgb(18, 29, 48);
    private static final int RAISED = Color.rgb(27, 41, 64);
    private static final int GOLD = Color.rgb(213, 181, 109);
    private static final int IVORY = Color.rgb(244, 240, 230);
    private static final int MUTED = Color.rgb(174, 184, 200);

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
        list.setDivider(new android.graphics.drawable.ColorDrawable(Color.rgb(48, 62, 84)));
        list.setDividerHeight(dp(activity, 1));
        list.setPadding(dp(activity, 4), dp(activity, 8), dp(activity, 4), dp(activity, 12));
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
        d.setStroke(1, Color.rgb(87, 76, 52));
        return d;
    }

    private static int dp(Activity a, int value) {
        return Math.round(value * a.getResources().getDisplayMetrics().density);
    }
}
