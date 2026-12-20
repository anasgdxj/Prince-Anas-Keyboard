package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.content.ComponentName;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** Setup presentation only. SwitchLangActivity remains the owner of all actions and persisted state. */
public final class SetupUi {
    private static final int BG = Color.rgb(13, 15, 20);
    private static final int SURFACE = Color.rgb(22, 25, 34);
    private static final int RAISED = Color.rgb(29, 34, 45);
    private static final int GOLD = Color.rgb(245, 183, 66);
    private static final int FG = Color.WHITE;
    private static final int MUTED = Color.rgb(148, 155, 164);
    private static final int GREEN = Color.rgb(44, 191, 128);
    private static final int BORDER = Color.rgb(42, 48, 59);

    private SetupUi() {
    }

    public static View create(Activity activity) {
        if (activity == null) {
            throw new IllegalArgumentException("SetupUi requires a live Activity");
        }

        KeyboardDesignSystem.applyWindow(activity);

        LinearLayout root = linear(activity, 0x7f080069, LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(activity, 16), dp(activity, 10), dp(activity, 16), dp(activity, 12));

        LinearLayout header = linear(activity, 0x7f08006a, LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(activity, 12), dp(activity, 7), dp(activity, 12), dp(activity, 7));
        header.setBackground(round(SURFACE, dp(activity, 16)));
        ImageView close = image(activity, 0x7f080044, "إغلاق");
        header.addView(close, new LinearLayout.LayoutParams(dp(activity, 38), dp(activity, 38)));
        TextView title = text(activity, 0x7f080062, "إعداد لوحة المفاتيح", 17, FG, true);
        title.setGravity(Gravity.CENTER);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView mark = image(activity, 0x7f080046, "الشعار");
        mark.setImageBitmap(BrandMark.create());
        header.addView(mark, new LinearLayout.LayoutParams(dp(activity, 38), dp(activity, 38)));
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(activity, 54)));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        scrollParams.topMargin = dp(activity, 14);
        root.addView(scroll, scrollParams);

        LinearLayout content = linear(activity, 0x7f08006b, LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(activity, 10));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        LinearLayout intro = linear(activity, 0x7f080064, LinearLayout.VERTICAL);
        intro.setGravity(Gravity.CENTER);
        intro.setPadding(dp(activity, 18), dp(activity, 20), dp(activity, 18), dp(activity, 18));
        intro.setBackground(round(SURFACE, dp(activity, 16)));
        ImageView logo = image(activity, 0x7f080049, "شعار التطبيق");
        logo.setImageBitmap(BrandMark.create());
        intro.addView(logo, new LinearLayout.LayoutParams(dp(activity, 68), dp(activity, 68)));
        TextView headline = text(activity, View.NO_ID, "ابدأ الكتابة بأسلوبك", 20, FG, true);
        headline.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams headlineParams = new LinearLayout.LayoutParams(-1, -2);
        headlineParams.topMargin = dp(activity, 10);
        intro.addView(headline, headlineParams);
        TextView hint = text(activity, View.NO_ID,
                "خطوتان فقط لتفعيل لوحة المفاتيح واختيارها كلوحة افتراضية.",
                12, MUTED, false);
        hint.setGravity(Gravity.CENTER);
        hint.setLineSpacing(dp(activity, 2), 1f);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(activity, 6);
        intro.addView(hint, hintParams);
        content.addView(intro, new LinearLayout.LayoutParams(-1, -2));

        boolean enabled = isKeyboardEnabled(activity);
        boolean selected = isKeyboardDefault(activity);

        LinearLayout firstStep = stepCard(activity, "01", "تفعيل لوحة المفاتيح",
                enabled ? "مفعّلة في إعدادات النظام" : "اسمح للتطبيق بالظهور ضمن لوحات المفاتيح",
                enabled, 0x7f080035, "تفعيل لوحة المفاتيح", true);
        LinearLayout.LayoutParams firstParams = new LinearLayout.LayoutParams(-1, -2);
        firstParams.topMargin = dp(activity, 14);
        content.addView(firstStep, firstParams);

        LinearLayout secondStep = stepCard(activity, "02", "اختيار لوحة المفاتيح الافتراضية",
                selected ? "محددة حالياً للكتابة" : "اختر كيبورد البرنس أنس من قائمة الإدخال",
                selected, 0x7f0800aa, "اختيار لوحة المفاتيح", false);
        LinearLayout.LayoutParams secondParams = new LinearLayout.LayoutParams(-1, -2);
        secondParams.topMargin = dp(activity, 10);
        content.addView(secondStep, secondParams);

        Button help = button(activity, 0x7f0800c6, "دليل الاستخدام والمساعدة", false);
        LinearLayout.LayoutParams helpParams = new LinearLayout.LayoutParams(-1, dp(activity, 48));
        helpParams.topMargin = dp(activity, 12);
        content.addView(help, helpParams);

        CheckBox remember = new CheckBox(activity);
        remember.setId(0x7f0800c7);
        remember.setText("عدم إظهار هذه الصفحة مجدداً");
        remember.setTextColor(MUTED);
        remember.setTextSize(12);
        remember.setButtonTintList(new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{GOLD, MUTED}));
        remember.setPadding(dp(activity, 6), dp(activity, 12), dp(activity, 6), dp(activity, 8));
        content.addView(remember, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout footer = linear(activity, 0x7f080065, LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER);
        footer.addView(text(activity, 0x7f08004a, "إعداد سريع • خطوتان", 11, MUTED, false),
                new LinearLayout.LayoutParams(-2, -2));
        root.addView(footer, new LinearLayout.LayoutParams(-1, dp(activity, 34)));

        KeyboardDesignSystem.animateOnEnter(root);
        return root;
    }

    private static LinearLayout stepCard(Activity activity, String number, String heading,
                                         String status, boolean complete, int actionId,
                                         String actionText, boolean primary) {
        LinearLayout card = linear(activity, View.NO_ID, LinearLayout.VERTICAL);
        card.setPadding(dp(activity, 15), dp(activity, 14), dp(activity, 15), dp(activity, 14));
        card.setBackground(round(SURFACE, dp(activity, 16)));

        LinearLayout top = linear(activity, View.NO_ID, LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView numberView = text(activity, View.NO_ID, number, 11, GOLD, true);
        numberView.setGravity(Gravity.CENTER);
        numberView.setBackground(round(RAISED, dp(activity, 10)));
        top.addView(numberView, new LinearLayout.LayoutParams(dp(activity, 34), dp(activity, 34)));

        LinearLayout copy = linear(activity, View.NO_ID, LinearLayout.VERTICAL);
        copy.setPadding(dp(activity, 10), 0, dp(activity, 8), 0);
        TextView title = text(activity, View.NO_ID, heading, 14, FG, true);
        TextView detail = text(activity, View.NO_ID, status, 11, MUTED, false);
        detail.setMaxLines(2);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(activity, 3);
        copy.addView(title, new LinearLayout.LayoutParams(-1, -2));
        copy.addView(detail, detailParams);
        top.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView state = text(activity, View.NO_ID, complete ? "✓" : "○",
                18, complete ? GREEN : MUTED, true);
        state.setGravity(Gravity.CENTER);
        state.setBackground(round(complete ? Color.rgb(20, 54, 43) : RAISED, dp(activity, 18)));
        top.addView(state, new LinearLayout.LayoutParams(dp(activity, 34), dp(activity, 34)));
        card.addView(top, new LinearLayout.LayoutParams(-1, -2));

        Button action = button(activity, actionId, actionText, primary);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(-1, dp(activity, 48));
        actionParams.topMargin = dp(activity, 12);
        card.addView(action, actionParams);
        return card;
    }

    private static boolean isKeyboardEnabled(Activity activity) {
        Object service = activity.getSystemService(Activity.INPUT_METHOD_SERVICE);
        if (!(service instanceof InputMethodManager)) return false;
        List<InputMethodInfo> enabled = ((InputMethodManager) service).getEnabledInputMethodList();
        if (enabled == null) return false;
        for (InputMethodInfo info : enabled) {
            if (activity.getPackageName().equals(info.getPackageName())) return true;
        }
        return false;
    }

    private static boolean isKeyboardDefault(Activity activity) {
        String current = Settings.Secure.getString(
                activity.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        if (current == null) return false;
        ComponentName component = ComponentName.unflattenFromString(current);
        return component != null && activity.getPackageName().equals(component.getPackageName());
    }

    private static LinearLayout linear(Activity activity, int id, int orientation) {
        LinearLayout view = new LinearLayout(activity);
        if (id != View.NO_ID) view.setId(id);
        view.setOrientation(orientation);
        view.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return view;
    }

    private static TextView text(Activity activity, int id, String value, float size,
                                 int color, boolean bold) {
        TextView view = new TextView(activity);
        if (id != View.NO_ID) view.setId(id);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setTextDirection(View.TEXT_DIRECTION_RTL);
        view.setIncludeFontPadding(true);
        return view;
    }

    private static ImageView image(Activity activity, int id, String description) {
        ImageView view = new PrinceIconView(activity,
                PrinceIconView.iconForDescription(description));
        view.setId(id);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setContentDescription(description);
        return view;
    }

    private static Button button(Activity activity, int id, String label, boolean primary) {
        Button view = new Button(activity);
        view.setId(id);
        view.setText(label);
        view.setAllCaps(false);
        view.setTextSize(13);
        view.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        view.setTextColor(primary ? BG : FG);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(activity, 48));
        view.setPadding(dp(activity, 12), dp(activity, 8), dp(activity, 12), dp(activity, 8));
        view.setBackground(primary ? KeyboardDesignSystem.primaryAction(activity)
                : round(RAISED, dp(activity, 13)));
        view.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_UP) {
                KeyboardDesignSystem.animatePress(v);
            }
            return false;
        });
        return view;
    }

    private static GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        drawable.setStroke(dpRaw(1), BORDER);
        return drawable;
    }

    private static int dp(Activity activity, int value) {
        return KeyboardDesignSystem.dp(activity, value);
    }

    private static int dpRaw(int value) {
        return value;
    }
}
