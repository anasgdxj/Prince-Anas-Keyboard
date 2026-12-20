package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.provider.Settings;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * First redesigned native app screen.
 *
 * All legacy IDs consumed by HomeActivity are intentionally recreated with
 * their original widget types. HomeActivity remains responsible for click
 * listeners, preferences, network callbacks, dialogs and navigation.
 */
public final class HomeUi {
    private static final int ID_LINEAR1 = 0x7f080069;
    private static final int ID_LINEAR6 = 0x7f080065;
    private static final int ID_LINEAR8 = 0x7f080066;
    private static final int ID_LINEAR9 = 0x7f080067;
    private static final int ID_LINEAR13 = 0x7f080043;
    private static final int ID_LINEAR14 = 0x7f08006d;
    private static final int ID_LINEAR15 = 0x7f08006e;
    private static final int ID_LINEAR16 = 0x7f080048;
    private static final int ID_LINEAR17 = 0x7f0800b3;
    private static final int ID_LINEAR18 = 0x7f0800b4;
    private static final int ID_LINEAR19 = 0x7f08004b;
    private static final int ID_LINEAR20 = 0x7f08004f;
    private static final int ID_VSCROLL = 0x7f080040;

    private static final int ID_TEXT1 = 0x7f080062;
    private static final int ID_TEXT3 = 0x7f080047;
    private static final int ID_TEXT4 = 0x7f08004e;
    private static final int ID_TEXT5 = 0x7f080052;
    private static final int ID_TEXT6 = 0x7f080056;
    private static final int ID_TEXT7 = 0x7f08005a;

    private static final int ID_IMAGE1 = 0x7f080044;
    private static final int ID_IMAGE3 = 0x7f080046;
    private static final int ID_IMAGE4 = 0x7f08004d;
    private static final int ID_IMAGE5 = 0x7f080051;
    private static final int ID_IMAGE6 = 0x7f080055;
    private static final int ID_IMAGE7 = 0x7f080059;

    private static final int ID_BUTTON1 = 0x7f080035;
    private static final int ID_BUTTON2 = 0x7f0800aa;

    private static final int COLOR_MIDNIGHT = Color.rgb(13, 15, 20);
    private static final int COLOR_SURFACE = Color.rgb(22, 25, 34);
    private static final int COLOR_RAISED = Color.rgb(29, 34, 45);
    private static final int COLOR_GOLD = Color.rgb(245, 183, 66);
    private static final int COLOR_TEXT = Color.WHITE;
    private static final int COLOR_MUTED = Color.rgb(148, 155, 164);

    private HomeUi() {}

    public static View create(Activity activity) {
        if (activity == null) {
            throw new IllegalArgumentException("HomeUi requires a live Activity");
        }

        installDefaultPalette(activity);
        Window window = activity.getWindow();
        if (window != null) {
            window.setStatusBarColor(COLOR_MIDNIGHT);
            window.setNavigationBarColor(COLOR_MIDNIGHT);
        }

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(COLOR_MIDNIGHT);
        root.setClipToPadding(false);

        // Legacy header ID; HomeActivity calls setSystemUiVisibility on it.
        LinearLayout header = linear(activity, ID_LINEAR1, LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(activity, 18), dp(activity, 6), dp(activity, 14), dp(activity, 6));
        header.setBackgroundColor(COLOR_SURFACE);

        ImageView brandMark = new ImageView(activity);
        brandMark.setImageBitmap(BrandMark.create());
        brandMark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        brandMark.setContentDescription("شعار A");
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(dp(activity, 34), dp(activity, 34));
        markParams.leftMargin = dp(activity, 8);
        header.addView(brandMark, markParams);

        TextView brand = text(activity, ID_TEXT1, "كيبورد البرنس أنس", 18, COLOR_TEXT, true);
        brand.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        header.addView(brand, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        ImageView menu = image(activity, ID_IMAGE3, 0x7f0204a6, "قائمة التطبيق");
        LinearLayout.LayoutParams menuParams = new LinearLayout.LayoutParams(dp(activity, 44), dp(activity, 44));
        menuParams.leftMargin = dp(activity, 4);
        PrinceIconView settingsAction = new PrinceIconView(activity,
                PrinceIconView.iconForDescription("الإعدادات"));
        settingsAction.setContentDescription("الإعدادات");
        settingsAction.setBackground(round(COLOR_RAISED, dp(activity, 12)));
        settingsAction.setPadding(dp(activity, 10), dp(activity, 10), dp(activity, 10), dp(activity, 10));
        LinearLayout.LayoutParams settingsParams = new LinearLayout.LayoutParams(dp(activity, 40), dp(activity, 40));
        settingsParams.leftMargin = dp(activity, 6);
        header.addView(settingsAction, settingsParams);
        settingsAction.setOnClickListener(v -> {
            KeyboardDesignSystem.animatePress(v);
            View destination = activity.findViewById(ID_LINEAR19);
            if (destination != null) destination.performClick();
        });

        header.addView(menu, menuParams);
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 62)));

        LinearLayout body = linear(activity, ID_LINEAR6, LinearLayout.VERTICAL);
        body.setBackgroundColor(COLOR_MIDNIGHT);
        root.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Gold signature bar. The old Activity intentionally styles this ID.
        LinearLayout accent = linear(activity, ID_LINEAR8, LinearLayout.HORIZONTAL);
        accent.setBackground(round(Color.rgb(42, 48, 59), dp(activity, 36)));
        body.addView(accent, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 5)));

        LinearLayout hero = linear(activity, ID_LINEAR13, LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER);
        hero.setPadding(dp(activity, 18), dp(activity, 16), dp(activity, 18), dp(activity, 12));
        hero.setBackground(round(COLOR_SURFACE, dp(activity, 16)));
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroParams.setMargins(dp(activity, 16), dp(activity, 14), dp(activity, 16), dp(activity, 12));
        body.addView(hero, heroParams);

        ImageView setup = image(activity, ID_IMAGE1, 0, "إعداد لوحة المفاتيح");
        setup.setImageResource(android.R.drawable.ic_menu_edit);
        hero.addView(setup, new LinearLayout.LayoutParams(dp(activity, 76), dp(activity, 76)));

        TextView setupTitle = text(activity, View.NO_ID,
                "لوحة مفاتيحك، بطريقتك", 18, COLOR_TEXT, true);
        setupTitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams setupTitleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        setupTitleParams.topMargin = dp(activity, 7);
        hero.addView(setupTitle, setupTitleParams);

        LinearLayout statusRow = linear(activity, ID_LINEAR9, LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER);
        statusRow.setPadding(dp(activity, 8), dp(activity, 7), dp(activity, 8), dp(activity, 7));
        statusRow.setBackground(round(COLOR_RAISED, dp(activity, 12)));
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = dp(activity, 10);
        hero.addView(statusRow, statusParams);

        TextView status = text(activity, ID_TEXT3,
                activationSummary(activity), 12, isInputMethodDefault(activity) ? KeyboardDesignSystem.SUCCESS : COLOR_MUTED, true);
        status.setSingleLine(true);
        status.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
        status.setMarqueeRepeatLimit(-1);
        status.setSelected(true);
        status.setGravity(Gravity.CENTER);
        statusRow.addView(status, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(activity);
        scroll.setId(ID_VSCROLL);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setHorizontalScrollBarEnabled(false);
        body.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout content = linear(activity, ID_LINEAR14, LinearLayout.VERTICAL);
        content.setPadding(dp(activity, 16), dp(activity, 5), dp(activity, 16), dp(activity, 22));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView testLabel = text(activity, View.NO_ID, "تجربة كتابة مباشرة", 13, COLOR_MUTED, true);
        testLabel.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams testLabelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        testLabelParams.bottomMargin = dp(activity, 6);
        content.addView(testLabel, testLabelParams);

        EditText quickTest = new EditText(activity);
        quickTest.setHint("اكتب هنا لتجربة لوحة المفاتيح...");
        quickTest.setTextColor(COLOR_TEXT);
        quickTest.setHintTextColor(COLOR_MUTED);
        quickTest.setTextSize(15);
        quickTest.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        quickTest.setTextDirection(View.TEXT_DIRECTION_RTL);
        quickTest.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        quickTest.setSingleLine(false);
        quickTest.setMinLines(1);
        quickTest.setMaxLines(3);
        quickTest.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        quickTest.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));
        quickTest.setBackground(round(COLOR_SURFACE, dp(activity, 14)));
        LinearLayout.LayoutParams quickTestParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 54));
        quickTestParams.bottomMargin = dp(activity, 9);
        content.addView(quickTest, quickTestParams);

        Button tryKeyboard = button(activity, ID_BUTTON1, "تجربة الكيبورد الآن");
        tryKeyboard.setTextColor(COLOR_MIDNIGHT);
        tryKeyboard.setBackground(KeyboardDesignSystem.primaryAction(activity));
        content.addView(tryKeyboard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 54)));

        LinearLayout firstRow = linear(activity, ID_LINEAR15, LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = dp(activity, 14);
        content.addView(firstRow, rowParams);

        LinearLayout shortcuts = tile(activity, ID_LINEAR16, ID_IMAGE4, 0x7f0204ba,
                ID_TEXT4, "اختصارات الكلمات", "اختصاراتك اليومية");
        LinearLayout themes = tile(activity, ID_LINEAR17, ID_IMAGE5, 0x7f020411,
                ID_TEXT5, "الثيمات", "غيّر مظهر لوحة المفاتيح");
        addTile(firstRow, shortcuts, activity);
        addTile(firstRow, themes, activity);

        LinearLayout secondRow = linear(activity, ID_LINEAR18, LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams secondRowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        secondRowParams.topMargin = dp(activity, 10);
        content.addView(secondRow, secondRowParams);

        LinearLayout settings = tile(activity, ID_LINEAR19, ID_IMAGE6, 0x7f0204b9,
                ID_TEXT6, "الإعدادات", "خصّص تجربة الكتابة");
        LinearLayout languages = tile(activity, ID_LINEAR20, ID_IMAGE7, 0x7f0204bb,
                ID_TEXT7, "اللغات والزخرفة", "إدارة اللغات");
        addTile(secondRow, settings, activity);
        addTile(secondRow, languages, activity);

        Button follow = button(activity, ID_BUTTON2,
                "التحديثات والاختصارات");
        LinearLayout.LayoutParams followParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 54));
        followParams.topMargin = dp(activity, 14);
        followParams.bottomMargin = dp(activity, 3);
        content.addView(follow, followParams);
        follow.setOnClickListener(v -> {
            KeyboardDesignSystem.animatePress(v);
            UpdateCenterUi.show(activity);
        });

        // Return a native view hierarchy; all click listeners remain in HomeActivity.
        KeyboardDesignSystem.animateOnEnter(root);
        return root;
    }

    private static void installDefaultPalette(Activity activity) {
        SharedPreferences prefs = activity.getSharedPreferences("color", Activity.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        boolean changed = false;
        if (prefs.getString("colour", "").isEmpty() || "#D5B56D".equalsIgnoreCase(prefs.getString("colour", "")) || "#C9A227".equalsIgnoreCase(prefs.getString("colour", ""))) {
            editor.putString("colour", "#F5B742");
            changed = true;
        }
        if (prefs.getString("colourBackgrund", "").isEmpty() || "#121D30".equalsIgnoreCase(prefs.getString("colourBackgrund", "")) || "#0B1220".equalsIgnoreCase(prefs.getString("colourBackgrund", "")) || "#0B1F44".equalsIgnoreCase(prefs.getString("colourBackgrund", ""))) {
            editor.putString("colourBackgrund", "#161922");
            changed = true;
        }
        if (prefs.getString("colourText", "").isEmpty() || "#F4F0E6".equalsIgnoreCase(prefs.getString("colourText", ""))) {
            editor.putString("colourText", "#FFFFFF");
            changed = true;
        }
        if (changed) {
            editor.commit();
        }
    }

    private static LinearLayout tile(Activity a, int containerId, int imageId, int drawableId,
                                     int textId, String label, String description) {
        LinearLayout tile = linear(a, containerId, LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(a, 10), dp(a, 13), dp(a, 10), dp(a, 12));
        tile.setBackground(round(COLOR_SURFACE, dp(a, 16)));
        tile.setMinimumHeight(dp(a, 132));
        ImageView icon = image(a, imageId, drawableId, label);
        tile.addView(icon, new LinearLayout.LayoutParams(dp(a, 46), dp(a, 46)));
        TextView title = text(a, textId, label, 15, COLOR_TEXT, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(a, 7);
        tile.addView(title, titleParams);
        TextView subtitle = text(a, View.NO_ID, description, 11, COLOR_MUTED, false);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(a, 4);
        tile.addView(subtitle, subtitleParams);
        tile.setContentDescription(label + ". " + description);
        return tile;
    }

    private static void addTile(LinearLayout row, LinearLayout tile, Activity a) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        params.setMargins(dp(a, 5), dp(a, 2), dp(a, 5), dp(a, 2));
        row.addView(tile, params);
    }

    private static LinearLayout linear(Activity a, int id, int orientation) {
        LinearLayout view = new LinearLayout(a);
        if (id != View.NO_ID) view.setId(id);
        view.setOrientation(orientation);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return view;
    }

    private static TextView text(Activity a, int id, String value, float size, int color, boolean bold) {
        TextView view = new TextView(a);
        if (id != View.NO_ID) view.setId(id);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setTextDirection(View.TEXT_DIRECTION_RTL);
        view.setIncludeFontPadding(true);
        return view;
    }

    private static ImageView image(Activity a, int id, int drawable, String description) {
        PrinceIconView view = new PrinceIconView(a, PrinceIconView.iconForDescription(description));
        view.setId(id);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setContentDescription(description);
        return view;
    }

    private static Button button(Activity a, int id, String label) {
        Button view = new Button(a);
        view.setId(id);
        view.setText(label);
        view.setAllCaps(false);
        view.setTextSize(14);
        view.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        view.setTextColor(COLOR_TEXT);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(a, 48));
        view.setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8));
        view.setBackground(round(COLOR_RAISED, dp(a, 14)));
        return view;
    }

    private static GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        drawable.setStroke(dpStatic(1), Color.rgb(42, 48, 59));
        return drawable;
    }

    private static boolean isInputMethodEnabled(Activity activity) {
        Object service = activity.getSystemService(Activity.INPUT_METHOD_SERVICE);
        if (!(service instanceof InputMethodManager)) return false;
        java.util.List<InputMethodInfo> methods =
                ((InputMethodManager) service).getEnabledInputMethodList();
        if (methods == null) return false;
        for (InputMethodInfo info : methods) {
            if (activity.getPackageName().equals(info.getPackageName())) return true;
        }
        return false;
    }

    private static boolean isInputMethodDefault(Activity activity) {
        String current = Settings.Secure.getString(
                activity.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        if (current == null) return false;
        android.content.ComponentName component =
                android.content.ComponentName.unflattenFromString(current);
        return component != null && activity.getPackageName().equals(component.getPackageName());
    }

    private static String activationSummary(Activity activity) {
        if (!isInputMethodEnabled(activity)) return "لوحة المفاتيح غير مفعّلة بعد";
        if (isInputMethodDefault(activity)) return "لوحة المفاتيح مفعّلة والاختيار الافتراضي جاهز";
        return "مفعّلة — اخترها كلوحة مفاتيح افتراضية";
    }

    private static int dp(Activity a, int value) {
        return Math.round(value * a.getResources().getDisplayMetrics().density);
    }

    private static int dpStatic(int value) {
        return value;
    }
}
