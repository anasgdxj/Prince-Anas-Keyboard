package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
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
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Native Prince Anas launcher presentation.
 *
 * BackupPro remains the owner of the actual enable/share/picker listeners.
 * Its five XML onClick callbacks are rebound to the same public methods here.
 * All legacy IDs and the original view types are recreated so its onCreate()
 * logic can continue to find and configure the original controls.
 */
public final class LauncherUi {
    private static final int MIDNIGHT = Color.rgb(13, 15, 20);
    private static final int SURFACE = Color.rgb(22, 25, 34);
    private static final int RAISED = Color.rgb(29, 34, 45);
    private static final int GOLD = Color.rgb(245, 183, 66);
    private static final int IVORY = Color.WHITE;
    private static final int MUTED = Color.rgb(148, 155, 164);
    private static final int BORDER = Color.rgb(42, 48, 59);

    private static final int ID_TITLE = 0x7f080015;
    private static final int ID_SCROLL = 0x7f080040;
    private static final int ID_HEADER = 0x7f080065;
    private static final int ID_CONTENT = 0x7f080064;

    private static final int ID_ENABLE = 0x7f080017;
    private static final int ID_ENABLE_TEXT = 0x7f08004e;
    private static final int ID_ENABLE_IMAGE = 0x7f080046;

    private static final int ID_PICKER = 0x7f080018;
    private static final int ID_PICKER_IMAGE = 0x7f08004d;
    private static final int ID_PICKER_TEXT = 0x7f080052;

    private static final int ID_SETTINGS = 0x7f080042;
    private static final int ID_SETTINGS_TEXT = 0x7f08005e;
    private static final int ID_SETTINGS_IMAGE = 0x7f080059;

    private static final int ID_THEMES = 0x7f080041;
    private static final int ID_THEMES_IMAGE = 0x7f080055;
    private static final int ID_THEMES_TEXT = 0x7f08005a;

    private static final int ID_SHORTCUTS = 0x7f08006c;
    private static final int ID_SHORTCUTS_TEXT = 0x7f080056;
    private static final int ID_SHORTCUTS_IMAGE = 0x7f080051;

    private static final int ID_SHARE = 0x7f080019;
    private static final int ID_SHARE_IMAGE = 0x7f080068;
    private static final int ID_SHARE_TEXT = 0x7f080061;

    private static final int ID_LANGUAGES = 0x7f08006e;
    private static final int ID_LANGUAGES_TEXT = 0x7f080071;
    private static final int ID_LANGUAGES_IMAGE = 0x7f080060;

    private static final int ID_ABOUT = 0x7f08006d;
    private static final int ID_ABOUT_IMAGE = 0x7f08006f;
    private static final int ID_ABOUT_TEXT = 0x7f080070;

    private LauncherUi() {}

    public static View create(Activity activity) {
        if (activity == null) throw new IllegalArgumentException("LauncherUi requires Activity");

        if (activity.getWindow() != null) {
            activity.getWindow().setStatusBarColor(MIDNIGHT);
            activity.getWindow().setNavigationBarColor(MIDNIGHT);
        }

        LinearLayout root = linear(activity, View.NO_ID, LinearLayout.VERTICAL);
        root.setBackgroundColor(MIDNIGHT);

        LinearLayout header = linear(activity, ID_HEADER, LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(activity, 18), dp(activity, 8), dp(activity, 18), dp(activity, 8));
        header.setBackgroundColor(SURFACE);

        ImageView smallMark = new ImageView(activity);
        smallMark.setImageBitmap(BrandMark.create());
        smallMark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        smallMark.setContentDescription("شعار كيبورد البرنس أنس");
        header.addView(smallMark, new LinearLayout.LayoutParams(dp(activity, 46), dp(activity, 46)));

        TextView title = text(activity, ID_TITLE, "كيبورد البرنس أنس", 18, IVORY, true);
        title.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, -1, 1f);
        titleParams.rightMargin = dp(activity, 12);
        header.addView(title, titleParams);

        TextView version = text(activity, View.NO_ID, "لوحة كتابة عربية", 10, MUTED, false);
        version.setGravity(Gravity.CENTER);
        version.setPadding(dp(activity, 9), dp(activity, 6), dp(activity, 9), dp(activity, 6));
        version.setBackground(round(RAISED, dp(activity, 12)));
        header.addView(version, new LinearLayout.LayoutParams(-2, -2));

        root.addView(header, new LinearLayout.LayoutParams(-1, dp(activity, 66)));

        ScrollView scroll = new ScrollView(activity);
        scroll.setId(ID_SCROLL);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout content = linear(activity, ID_CONTENT, LinearLayout.VERTICAL);
        content.setPadding(dp(activity, 16), dp(activity, 16), dp(activity, 16), dp(activity, 26));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        LinearLayout hero = linear(activity, View.NO_ID, LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER);
        hero.setPadding(dp(activity, 18), dp(activity, 18), dp(activity, 18), dp(activity, 18));
        hero.setBackground(round(SURFACE, dp(activity, 24)));

        TextView welcome = text(activity, View.NO_ID, "ابدأ تجربة كتابة أكثر سلاسة", 19, IVORY, true);
        welcome.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams welcomeParams = new LinearLayout.LayoutParams(-1, -2);
        welcomeParams.topMargin = dp(activity, 2);
        hero.addView(welcome, welcomeParams);

        TextView hint = text(activity, View.NO_ID,
                "فعّل لوحة المفاتيح واخترها للبدء، ثم خصّص تجربة الكتابة كما تحب.",
                12, MUTED, false);
        hint.setGravity(Gravity.CENTER);
        hint.setLineSpacing(dp(activity, 2), 1f);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(activity, 7);
        hero.addView(hint, hintParams);

        LinearLayout accent = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        accent.setBackground(round(GOLD, dp(activity, 8)));
        LinearLayout.LayoutParams accentParams = new LinearLayout.LayoutParams(dp(activity, 54), dp(activity, 3));
        accentParams.topMargin = dp(activity, 14);
        hero.addView(accent, accentParams);
        content.addView(hero, new LinearLayout.LayoutParams(-1, -2));

        TextView section = text(activity, View.NO_ID, "ابدأ من هنا", 14, GOLD, true);
        section.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams sectionParams = new LinearLayout.LayoutParams(-1, -2);
        sectionParams.topMargin = dp(activity, 20);
        sectionParams.bottomMargin = dp(activity, 8);
        content.addView(section, sectionParams);

        LinearLayout setupRow = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        setupRow.setGravity(Gravity.CENTER_VERTICAL);
        addHalf(setupRow, setupCard(activity, ID_ENABLE, ID_ENABLE_IMAGE, android.R.drawable.ic_menu_manage,
                ID_ENABLE_TEXT, "تفعيل الكيبورد", "السماح باستخدام لوحة المفاتيح"), activity);
        addHalf(setupRow, setupCard(activity, ID_PICKER, ID_PICKER_IMAGE, android.R.drawable.ic_menu_view,
                ID_PICKER_TEXT, "اختيار الكيبورد", "اجعلها لوحة الكتابة الافتراضية"), activity);
        content.addView(setupRow, rowParams(activity, 0));

        TextView customize = text(activity, View.NO_ID, "خصّص لوحة المفاتيح", 14, GOLD, true);
        customize.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams customizeParams = new LinearLayout.LayoutParams(-1, -2);
        customizeParams.topMargin = dp(activity, 20);
        customizeParams.bottomMargin = dp(activity, 8);
        content.addView(customize, customizeParams);

        LinearLayout rowOne = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        addHalf(rowOne, actionCard(activity, ID_SETTINGS, ID_SETTINGS_IMAGE, android.R.drawable.ic_menu_preferences,
                ID_SETTINGS_TEXT, "الإعدادات", "الصوت والتخطيط والسلوك"), activity);
        addHalf(rowOne, actionCard(activity, ID_THEMES, ID_THEMES_IMAGE, android.R.drawable.ic_menu_gallery,
                ID_THEMES_TEXT, "الثيمات", "اختر مظهر الأزرار"), activity);
        content.addView(rowOne, rowParams(activity, 0));

        LinearLayout rowTwo = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        addHalf(rowTwo, actionCard(activity, ID_SHORTCUTS, ID_SHORTCUTS_IMAGE, android.R.drawable.ic_menu_edit,
                ID_SHORTCUTS_TEXT, "الاختصارات", "كلماتك واختصاراتك"), activity);
        addHalf(rowTwo, setupCard(activity, ID_SHARE, ID_SHARE_IMAGE, android.R.drawable.ic_menu_share,
                ID_SHARE_TEXT, "مشاركة التطبيق", "أرسل التطبيق للآخرين"), activity);
        LinearLayout.LayoutParams rowTwoParams = rowParams(activity, 9);
        content.addView(rowTwo, rowTwoParams);

        LinearLayout rowThree = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        addHalf(rowThree, actionCard(activity, ID_LANGUAGES, ID_LANGUAGES_IMAGE, android.R.drawable.ic_menu_sort_by_size,
                ID_LANGUAGES_TEXT, "اللغات والزخرفة", "اللغات وأشكال الحروف"), activity);
        addHalf(rowThree, actionCard(activity, ID_ABOUT, ID_ABOUT_IMAGE, android.R.drawable.ic_menu_info_details,
                ID_ABOUT_TEXT, "حول التطبيق", "الإصدار والقنوات الرسمية"), activity);
        LinearLayout.LayoutParams rowThreeParams = rowParams(activity, 9);
        rowThreeParams.bottomMargin = dp(activity, 2);
        content.addView(rowThree, rowThreeParams);

        LinearLayout updates = actionCard(activity, View.NO_ID, View.NO_ID,
                android.R.drawable.ic_menu_upload, View.NO_ID,
                "التحديثات والاختصارات", "فحص إصدار جديد ومتابعة القناة الرسمية");
        LinearLayout.LayoutParams updatesParams = new LinearLayout.LayoutParams(-1, -2);
        updatesParams.topMargin = dp(activity, 9);
        content.addView(updates, updatesParams);
        updates.setOnClickListener(view -> {
            UpdateCenterUi.show(activity);
            KeyboardDesignSystem.animateNavigation(activity);
        });

        // These are the exact XML onClick methods which the original launcher
        // used. Binding them explicitly preserves the navigation targets.
        bind(activity, findById(rowOne, ID_SETTINGS), "Abo_Smhan_Settings");
        bind(activity, findById(rowOne, ID_THEMES), "Abo_Smhan_Themes");
        bind(activity, findById(rowTwo, ID_SHORTCUTS), "Abo_Smhan_Shortcuts");
        bind(activity, findById(rowThree, ID_LANGUAGES), "Abo_Smhan_Language");
        bind(activity, findById(rowThree, ID_ABOUT), "Abo_Smhan_About");

        KeyboardDesignSystem.animateOnEnter(root);
        return root;
    }

    private static View findById(View parent, int id) {
        return parent.findViewById(id);
    }

    private static void bind(Activity activity, View target, String methodName) {
        if (target == null) throw new IllegalStateException("Launcher callback target missing: " + methodName);
        final Method method;
        try {
            method = activity.getClass().getMethod(methodName, View.class);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Original launcher callback is missing: " + methodName, e);
        }
        target.setOnClickListener(view -> {
            try {
                method.invoke(activity, view);
                KeyboardDesignSystem.animateNavigation(activity);
            } catch (IllegalAccessException | InvocationTargetException e) {
                Throwable cause = e instanceof InvocationTargetException && e.getCause() != null
                        ? e.getCause() : e;
                throw new IllegalStateException("Launcher navigation failed: " + methodName, cause);
            }
        });
    }

    private static LinearLayout setupCard(Activity a, int containerId, int imageId, int drawable,
                                          int textId, String label, String detail) {
        return card(a, containerId, imageId, drawable, textId, label, detail, false);
    }

    private static LinearLayout actionCard(Activity a, int containerId, int imageId, int drawable,
                                           int textId, String label, String detail) {
        return card(a, containerId, imageId, drawable, textId, label, detail, true);
    }

    private static LinearLayout card(Activity a, int containerId, int imageId, int drawable,
                                     int textId, String label, String detail, boolean compact) {
        LinearLayout card = linear(a, containerId, LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(a, 9), dp(a, compact ? 12 : 14), dp(a, 9), dp(a, compact ? 12 : 14));
        card.setBackground(round(SURFACE, dp(a, 16)));
        card.setMinimumHeight(dp(a, compact ? 118 : 128));
        card.setClickable(true);
        card.setFocusable(true);

        PrinceIconView icon = new PrinceIconView(a, PrinceIconView.iconForDescription(label));
        icon.setId(imageId);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setPadding(dp(a, 5), dp(a, 5), dp(a, 5), dp(a, 5));
        icon.setContentDescription(label);
        card.addView(icon, new LinearLayout.LayoutParams(dp(a, 38), dp(a, 38)));

        TextView heading = text(a, textId, label, 13, IVORY, true);
        heading.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.topMargin = dp(a, 7);
        card.addView(heading, headingParams);

        TextView subtitle = text(a, View.NO_ID, detail, 10, MUTED, false);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setMaxLines(2);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(a, 4);
        card.addView(subtitle, subtitleParams);

        return card;
    }

    private static void addHalf(LinearLayout row, View card, Activity a) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1f);
        params.setMargins(dp(a, 4), dp(a, 3), dp(a, 4), dp(a, 3));
        row.addView(card, params);
    }

    private static LinearLayout.LayoutParams rowParams(Activity a, int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        if (topMargin > 0) params.topMargin = dp(a, topMargin);
        return params;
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

    private static GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        drawable.setStroke(dpStatic(1), Color.rgb(42, 48, 59));
        return drawable;
    }

    private static int dp(Activity a, int value) {
        return Math.round(value * a.getResources().getDisplayMetrics().density);
    }

    private static int dpStatic(int value) {
        return value;
    }
}
