package com.anasgdxj.princekeyboard.ui;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Typeface;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Native shortcut manager backed by the existing LatinIME autotext.db database. */
public final class AutoTextEditorUi {
    private static final int REQUEST_IMPORT = 7101;
    private static final int REQUEST_EXPORT_JSON = 7102;
    private static final int REQUEST_EXPORT_CSV = 7103;
    private static final int MAX_IMPORT_BYTES = 2 * 1024 * 1024;
    private static final int MAX_KEY_LENGTH = 128;
    private static final int MAX_VALUE_LENGTH = 4096;
    private static final String DATABASE_NAME = "autotext.db";
    private static final String TABLE_NAME = "autotext";

    private AutoTextEditorUi() {
    }

    public static View create(Activity activity) {
        if (activity == null) {
            throw new IllegalArgumentException("Shortcut editor requires a live Activity");
        }
        KeyboardDesignSystem.applyWindow(activity);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(KeyboardDesignSystem.MIDNIGHT);
        root.setPadding(KeyboardDesignSystem.dp(activity, 12),
                KeyboardDesignSystem.dp(activity, 10),
                KeyboardDesignSystem.dp(activity, 12),
                KeyboardDesignSystem.dp(activity, 10));

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(KeyboardDesignSystem.dp(activity, 14),
                KeyboardDesignSystem.dp(activity, 9),
                KeyboardDesignSystem.dp(activity, 14),
                KeyboardDesignSystem.dp(activity, 9));
        header.setBackground(KeyboardDesignSystem.surface(activity,
                KeyboardDesignSystem.SURFACE, KeyboardDesignSystem.BORDER, 20));

        PrinceIconView emblem = new PrinceIconView(activity, PrinceIconView.Icon.SHORTCUTS);
        header.addView(emblem, new LinearLayout.LayoutParams(
                KeyboardDesignSystem.dp(activity, 34), KeyboardDesignSystem.dp(activity, 34)));

        LinearLayout heading = new LinearLayout(activity);
        heading.setOrientation(LinearLayout.VERTICAL);
        heading.setPadding(KeyboardDesignSystem.dp(activity, 11), 0,
                KeyboardDesignSystem.dp(activity, 4), 0);
        TextView title = text(activity, "اختصاراتك", 18, KeyboardDesignSystem.IVORY, true);
        TextView subtitle = text(activity, "تُحفظ مباشرة في قاموس لوحة المفاتيح", 11,
                KeyboardDesignSystem.MUTED, false);
        heading.addView(title, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = KeyboardDesignSystem.dp(activity, 2);
        heading.addView(subtitle, subtitleParams);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1f));

        Button back = actionButton(activity, "رجوع", PrinceIconView.Icon.BACK);
        back.setOnClickListener(v -> {
            KeyboardDesignSystem.animatePress(v);
            activity.finish();
        });
        header.addView(back, new LinearLayout.LayoutParams(-2,
                KeyboardDesignSystem.dp(activity, 42)));
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        addAction(actions, actionButton(activity, "إضافة", PrinceIconView.Icon.ADD),
                activity, 1f, v -> invokeAdd(activity));
        addAction(actions, actionButton(activity, "استيراد", PrinceIconView.Icon.IMPORT),
                activity, 1f, v -> launchImport(activity));
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-1, -2);
        actionsParams.topMargin = KeyboardDesignSystem.dp(activity, 10);
        root.addView(actions, actionsParams);

        LinearLayout exportActions = new LinearLayout(activity);
        exportActions.setOrientation(LinearLayout.HORIZONTAL);
        exportActions.setGravity(Gravity.CENTER_VERTICAL);
        addAction(exportActions, actionButton(activity, "تصدير JSON", PrinceIconView.Icon.EXPORT),
                activity, 1f, v -> launchExport(activity, REQUEST_EXPORT_JSON));
        addAction(exportActions, actionButton(activity, "تصدير CSV", PrinceIconView.Icon.COPY),
                activity, 1f, v -> launchExport(activity, REQUEST_EXPORT_CSV));
        LinearLayout.LayoutParams exportParams = new LinearLayout.LayoutParams(-1, -2);
        exportParams.topMargin = KeyboardDesignSystem.dp(activity, 7);
        root.addView(exportActions, exportParams);

        TextView help = text(activity,
                "اضغط مطولاً على الاختصار لتعديله أو حذفه. الاستيراد يحدّث الكلمات المطابقة ولا يمسح بقية قاموسك.",
                11, KeyboardDesignSystem.MUTED, false);
        help.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        help.setPadding(KeyboardDesignSystem.dp(activity, 5),
                KeyboardDesignSystem.dp(activity, 10),
                KeyboardDesignSystem.dp(activity, 5),
                KeyboardDesignSystem.dp(activity, 8));
        root.addView(help, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout listFrame = new FrameLayout(activity);
        LinearLayout.LayoutParams listFrameParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        listFrameParams.topMargin = KeyboardDesignSystem.dp(activity, 3);
        root.addView(listFrame, listFrameParams);

        ListView list = new ListView(activity);
        list.setId(android.R.id.list);
        list.setDivider(KeyboardDesignSystem.surface(activity,
                KeyboardDesignSystem.BORDER, KeyboardDesignSystem.BORDER, 1));
        list.setDividerHeight(KeyboardDesignSystem.dp(activity, 1));
        list.setSelector(android.R.color.transparent);
        list.setCacheColorHint(android.graphics.Color.TRANSPARENT);
        list.setPadding(0, KeyboardDesignSystem.dp(activity, 3), 0,
                KeyboardDesignSystem.dp(activity, 5));
        list.setClipToPadding(false);
        list.setVerticalScrollBarEnabled(false);
        listFrame.addView(list, new FrameLayout.LayoutParams(-1, -1));

        TextView empty = text(activity,
                "لا توجد اختصارات بعد\nأضف اختصاراً جديداً ليظهر هنا وفي اقتراحات لوحة المفاتيح.",
                14, KeyboardDesignSystem.MUTED, false);
        empty.setId(android.R.id.empty);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(KeyboardDesignSystem.dp(activity, 24),
                KeyboardDesignSystem.dp(activity, 24),
                KeyboardDesignSystem.dp(activity, 24),
                KeyboardDesignSystem.dp(activity, 24));
        listFrame.addView(empty, new FrameLayout.LayoutParams(-1, -1));

        KeyboardDesignSystem.animateOnEnter(root);
        return root;
    }

    private static void addAction(LinearLayout row, Button button, Activity activity,
                                  float weight, View.OnClickListener listener) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                KeyboardDesignSystem.dp(activity, 46), weight);
        params.setMargins(KeyboardDesignSystem.dp(activity, 3), 0,
                KeyboardDesignSystem.dp(activity, 3), 0);
        row.addView(button, params);
        button.setOnClickListener(v -> {
            KeyboardDesignSystem.animatePress(v);
            listener.onClick(v);
        });
    }

    private static Button actionButton(Activity activity, String label, PrinceIconView.Icon icon) {
        Button button = new Button(activity);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(11);
        button.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        button.setTextColor(KeyboardDesignSystem.IVORY);
        button.setMinHeight(KeyboardDesignSystem.dp(activity, 40));
        button.setPadding(KeyboardDesignSystem.dp(activity, 6), 0,
                KeyboardDesignSystem.dp(activity, 6), 0);
        button.setCompoundDrawablePadding(KeyboardDesignSystem.dp(activity, 5));
        button.setBackground(KeyboardDesignSystem.surface(activity,
                KeyboardDesignSystem.RAISED, KeyboardDesignSystem.BORDER, 13));
        PrinceIconView iconView = new PrinceIconView(activity, icon);
        iconView.setTint(KeyboardDesignSystem.GOLD);
        int iconSize = KeyboardDesignSystem.dp(activity, 18);
        iconView.measure(View.MeasureSpec.makeMeasureSpec(iconSize, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(iconSize, View.MeasureSpec.EXACTLY));
        iconView.layout(0, 0, iconSize, iconSize);
        Bitmap bitmap = Bitmap.createBitmap(iconSize, iconSize, Bitmap.Config.ARGB_8888);
        iconView.draw(new Canvas(bitmap));
        BitmapDrawable iconDrawable = new BitmapDrawable(activity.getResources(), bitmap);
        iconDrawable.setBounds(0, 0, iconSize, iconSize);
        button.setCompoundDrawablesRelative(iconDrawable, null, null, null);
        button.setContentDescription(label);
        button.setTag(icon);
        return button;
    }

    private static TextView text(Activity activity, String value, float size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setTextDirection(View.TEXT_DIRECTION_RTL);
        view.setIncludeFontPadding(true);
        return view;
    }

    private static void invokeAdd(Activity activity) {
        try {
            java.lang.reflect.Method method = activity.getClass().getDeclaredMethod("add");
            method.setAccessible(true);
            method.invoke(activity);
        } catch (ReflectiveOperationException | RuntimeException error) {
            Toast.makeText(activity, "تعذر فتح محرر الاختصار.", Toast.LENGTH_LONG).show();
        }
    }

    private static void launchImport(Activity activity) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/csv", "text/plain"});
        try {
            activity.startActivityForResult(intent, REQUEST_IMPORT);
        } catch (Exception error) {
            Toast.makeText(activity, "لم يتم العثور على منتقي ملفات متاح.", Toast.LENGTH_LONG).show();
        }
    }

    private static void launchExport(Activity activity, int requestCode) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        if (requestCode == REQUEST_EXPORT_JSON) {
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "prince-anas-shortcuts.json");
        } else {
            intent.setType("text/csv");
            intent.putExtra(Intent.EXTRA_TITLE, "prince-anas-shortcuts.csv");
        }
        try {
            activity.startActivityForResult(intent, requestCode);
        } catch (Exception error) {
            Toast.makeText(activity, "تعذر فتح نافذة حفظ الملف.", Toast.LENGTH_LONG).show();
        }
    }

    /** Returns true when the result belongs to this screen's document workflow. */
    public static boolean onActivityResult(Activity activity, int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_IMPORT && requestCode != REQUEST_EXPORT_JSON
                && requestCode != REQUEST_EXPORT_CSV) {
            return false;
        }
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return true;
        }
        Uri uri = data.getData();
        try {
            if (requestCode == REQUEST_IMPORT) {
                String content = readText(activity.getContentResolver(), uri);
                List<Shortcut> shortcuts = content.trim().startsWith("[") || content.trim().startsWith("{")
                        ? parseJson(content) : parseCsv(content);
                int changed = importShortcuts(activity, shortcuts);
                Toast.makeText(activity, "تم استيراد " + changed + " اختصاراً.", Toast.LENGTH_LONG).show();
                activity.recreate();
            } else {
                boolean json = requestCode == REQUEST_EXPORT_JSON;
                String content = json ? exportJson(activity) : exportCsv(activity);
                writeText(activity.getContentResolver(), uri, content);
                Toast.makeText(activity, json ? "تم تصدير ملف JSON." : "تم تصدير ملف CSV.",
                        Toast.LENGTH_LONG).show();
            }
        } catch (Exception error) {
            String message = error.getMessage();
            if (message == null || message.trim().isEmpty()) {
                message = "تحقق من الملف والصلاحيات ثم حاول مجدداً.";
            }
            Toast.makeText(activity, "تعذرت العملية: " + message, Toast.LENGTH_LONG).show();
        }
        return true;
    }

    private static String readText(ContentResolver resolver, Uri uri) throws IOException {
        try (InputStream input = resolver.openInputStream(uri);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (input == null) throw new IOException("تعذر قراءة الملف المحدد");
            byte[] buffer = new byte[8192];
            int total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > MAX_IMPORT_BYTES) throw new IOException("حجم الملف يتجاوز 2 ميغابايت");
                output.write(buffer, 0, read);
            }
            String value = new String(output.toByteArray(), StandardCharsets.UTF_8);
            return value.startsWith("\uFEFF") ? value.substring(1) : value;
        }
    }

    private static void writeText(ContentResolver resolver, Uri uri, String content) throws IOException {
        try (OutputStream output = resolver.openOutputStream(uri, "wt")) {
            if (output == null) throw new IOException("تعذر فتح الملف للكتابة");
            output.write(content.getBytes(StandardCharsets.UTF_8));
            output.flush();
        }
    }

    private static List<Shortcut> parseJson(String source) throws JSONException, IOException {
        Object root = new org.json.JSONTokener(source).nextValue();
        JSONArray array;
        if (root instanceof JSONArray) {
            array = (JSONArray) root;
        } else if (root instanceof JSONObject) {
            JSONObject object = (JSONObject) root;
            if (object.has("format") && !"prince-anas-shortcuts".equals(object.optString("format"))) {
                throw new IOException("صيغة JSON غير معروفة");
            }
            array = object.optJSONArray("shortcuts");
            if (array == null) throw new IOException("ملف JSON لا يحتوي قائمة shortcuts");
        } else {
            throw new IOException("محتوى JSON غير صالح");
        }
        List<Shortcut> result = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) continue;
            String key = firstNonEmpty(item.optString("key", null), item.optString("trigger", null));
            String value = firstNonEmpty(item.optString("value", null), item.optString("expansion", null));
            addValidated(result, key, value);
        }
        validateNotEmpty(result);
        return result;
    }

    private static List<Shortcut> parseCsv(String source) throws IOException {
        List<List<String>> rows = parseCsvRows(source);
        List<Shortcut> result = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.size() < 2) continue;
            if (i == 0) {
                String first = row.get(0).trim().toLowerCase(Locale.ROOT);
                String second = row.get(1).trim().toLowerCase(Locale.ROOT);
                if (("key".equals(first) || "shortcut".equals(first) || "trigger".equals(first))
                        && ("value".equals(second) || "expansion".equals(second) || "text".equals(second))) {
                    continue;
                }
            }
            addValidated(result, row.get(0), row.get(1));
        }
        validateNotEmpty(result);
        return result;
    }

    private static List<List<String>> parseCsvRows(String input) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < input.length() && input.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                if (cell.length() != 0) throw new IOException("تنسيق CSV غير صالح: علامة اقتباس غير متوقعة");
                quoted = true;
            } else if (c == ',') {
                row.add(cell.toString());
                cell.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < input.length() && input.charAt(i + 1) == '\n') i++;
                row.add(cell.toString());
                cell.setLength(0);
                if (!row.isEmpty()) rows.add(row);
                row = new ArrayList<>();
            } else {
                cell.append(c);
            }
        }
        if (quoted) throw new IOException("ملف CSV يحتوي اقتباساً غير مكتمل");
        if (cell.length() > 0 || !row.isEmpty()) {
            row.add(cell.toString());
            rows.add(row);
        }
        return rows;
    }

    private static void addValidated(List<Shortcut> target, String key, String value) throws IOException {
        if (key == null || value == null) return;
        key = key.trim();
        value = value.trim();
        if (key.isEmpty() || value.isEmpty()) return;
        if (key.length() > MAX_KEY_LENGTH || value.length() > MAX_VALUE_LENGTH) {
            throw new IOException("يوجد اختصار يتجاوز الحد المسموح لطول النص");
        }
        for (Shortcut item : target) {
            if (item.key.equals(key)) {
                item.value = value;
                return;
            }
        }
        target.add(new Shortcut(key, value));
    }

    private static void validateNotEmpty(List<Shortcut> list) throws IOException {
        if (list.isEmpty()) throw new IOException("لم يتم العثور على اختصارات صالحة في الملف");
        if (list.size() > 5000) throw new IOException("الملف يحتوي عدداً كبيراً من الاختصارات");
    }

    private static String firstNonEmpty(String first, String second) {
        return first == null || first.trim().isEmpty() || "null".equals(first) ? second : first;
    }

    private static int importShortcuts(Activity activity, List<Shortcut> shortcuts) throws Exception {
        SQLiteDatabase db = editorDatabase(activity);
        int changed = 0;
        db.beginTransaction();
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS autotext (_id INTEGER PRIMARY KEY AUTOINCREMENT, key TEXT, value TEXT)");
            for (Shortcut shortcut : shortcuts) {
                ContentValues update = new ContentValues();
                update.put("value", shortcut.value);
                int updated = db.update(TABLE_NAME, update, "key = ?", new String[]{shortcut.key});
                if (updated == 0) {
                    ContentValues insert = new ContentValues();
                    insert.put("key", shortcut.key);
                    insert.put("value", shortcut.value);
                    db.insertOrThrow(TABLE_NAME, null, insert);
                }
                changed++;
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        markDatabaseChanged();
        return changed;
    }

    /**
     * Reuse AutoTextEditor's SQLiteOpenHelper connection. The legacy cursor is open
     * while this Activity is visible, so opening a second connection can contend
     * with its read transaction during import.
     */
    private static SQLiteDatabase editorDatabase(Activity activity) throws Exception {
        java.lang.reflect.Field field = activity.getClass().getDeclaredField("db");
        field.setAccessible(true);
        Object helper = field.get(activity);
        if (helper == null) {
            throw new IOException("قاعدة اختصارات لوحة المفاتيح غير مهيأة");
        }
        java.lang.reflect.Method method = helper.getClass().getMethod("getWritableDatabase");
        return (SQLiteDatabase) method.invoke(helper);
    }

    private static void markDatabaseChanged() {
        try {
            Class<?> editor = Class.forName("com.android.inputmethod.latin.AutoTextEditor");
            editor.getField("DataBaseChanged").setBoolean(null, true);
        } catch (ReflectiveOperationException ignored) {
            // The activity is recreated after import; the keyboard will reload its database.
        }
    }

    private static String exportJson(Activity activity) throws Exception {
        JSONArray shortcuts = readShortcuts(activity);
        JSONObject root = new JSONObject();
        root.put("format", "prince-anas-shortcuts");
        root.put("version", 1);
        root.put("shortcuts", shortcuts);
        return root.toString(2) + "\n";
    }

    private static String exportCsv(Activity activity) throws Exception {
        JSONArray rows = readShortcuts(activity);
        StringBuilder csv = new StringBuilder("key,value\r\n");
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            csv.append(csvCell(row.optString("key"))).append(',')
                    .append(csvCell(row.optString("value"))).append("\r\n");
        }
        return csv.toString();
    }

    private static JSONArray readShortcuts(Activity activity) throws Exception {
        SQLiteDatabase db = editorDatabase(activity);
        JSONArray result = new JSONArray();
        try (Cursor cursor = db.rawQuery("SELECT key, value FROM autotext ORDER BY key COLLATE NOCASE", null)) {
            while (cursor.moveToNext()) {
                JSONObject item = new JSONObject();
                item.put("key", cursor.getString(0));
                item.put("value", cursor.getString(1));
                result.put(item);
            }
        }
        return result;
    }

    private static String csvCell(String value) {
        if (value == null) value = "";
        boolean quote = value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0;
        String escaped = value.replace("\"", "\"\"");
        return quote ? "\"" + escaped + "\"" : escaped;
    }

    private static final class Shortcut {
        final String key;
        String value;

        Shortcut(String key, String value) {
            this.key = key;
            this.value = value;
        }
    }
}
