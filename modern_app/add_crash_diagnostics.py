#!/usr/bin/env python3
"""Add a temporary in-app crash recorder to the reconstructed keyboard APK."""
from __future__ import annotations
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
APP_ID = "com.anasgdxj.princekeyboard"
APP_CLASS = APP_ID + ".CrashCaptureApplication"

JAVA = r'''package com.anasgdxj.princekeyboard;

import android.app.Application;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class CrashCaptureApplication extends Application {
    private static volatile String lastStage = "class-loaded";
    private static volatile Thread.UncaughtExceptionHandler previousHandler;

    private static void stage(String value) {
        lastStage = value;
    }

    @Override
    protected void attachBaseContext(Context base) {
        stage("attachBaseContext:begin");
        super.attachBaseContext(base);
        previousHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                writeCrashReport(thread, error);
            } catch (Throwable ignored) {
                // Never let diagnostics replace the original application failure.
            }
            Thread.UncaughtExceptionHandler old = previousHandler;
            if (old != null) {
                old.uncaughtException(thread, error);
            } else {
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(10);
            }
        });
        stage("attachBaseContext:complete");
    }

    @Override
    public void onCreate() {
        stage("Application.onCreate:begin");
        super.onCreate();
        stage("Application.onCreate:complete");
    }

    private void writeCrashReport(Thread thread, Throwable error) throws Exception {
        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));
        String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(new Date());
        String report = "Prince Anas Keyboard diagnostic report\n"
            + "Time: " + stamp + "\n"
            + "Package: " + getPackageName() + "\n"
            + "Android: " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")\n"
            + "Device: " + Build.MANUFACTURER + " " + Build.MODEL + "\n"
            + "Thread: " + thread.getName() + " (id=" + thread.getId() + ")\n"
            + "Last startup stage: " + lastStage + "\n\n"
            + trace.toString();
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, "Prince-Anas-Crash-" + System.currentTimeMillis() + ".txt");
            values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Prince Anas Diagnostics");
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    if (out == null) throw new IllegalStateException("Cannot open diagnostic report");
                    out.write(report.getBytes("UTF-8"));
                    out.flush();
                }
                ContentValues ready = new ContentValues();
                ready.put(MediaStore.MediaColumns.IS_PENDING, 0);
                getContentResolver().update(uri, ready, null, null);
                return;
            }
        }
        File directory = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (directory == null) directory = getFilesDir();
        File target = new File(directory, "Prince-Anas-Crash.txt");
        try (FileOutputStream out = new FileOutputStream(target, false)) {
            out.write(report.getBytes("UTF-8"));
            out.flush();
        }
    }
}
'''

def patch_manifest(path: Path) -> None:
    tree = ET.parse(path)
    root = tree.getroot()
    app = root.find("application")
    if app is None:
        raise SystemExit(f"Manifest has no application element: {path}")
    current = app.get(ANDROID + "name")
    if current and current != APP_CLASS:
        raise SystemExit(f"Refusing to replace existing Application class {current} in {path}")
    app.set(ANDROID + "name", APP_CLASS)
    ET.indent(tree, space="    ")
    tree.write(path, encoding="utf-8", xml_declaration=True)

def main() -> None:
    if len(sys.argv) != 3:
        raise SystemExit("usage: add_crash_diagnostics.py <apktool-project> <bytecode-project>")
    apktool = Path(sys.argv[1])
    bytecode = Path(sys.argv[2])
    for project in (apktool, bytecode):
        manifest = project / "AndroidManifest.xml"
        if not manifest.is_file():
            raise SystemExit(f"Missing manifest: {manifest}")
        patch_manifest(manifest)
    source = Path("modern_app/gradle/app/src/main/java/com/anasgdxj/princekeyboard/CrashCaptureApplication.java")
    source.parent.mkdir(parents=True, exist_ok=True)
    source.write_text(JAVA, encoding="utf-8")
    print(f"Crash recorder added to both manifests; Java source: {source}")

if __name__ == "__main__":
    main()
