package de.wichtelwuerfel.app;

import android.app.Application;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Application: fängt Abstürze ab und speichert den Fehlerbericht lokal (crash.txt),
 * damit er beim nächsten Start angezeigt und weitergegeben werden kann. Keine Internetverbindung.
 */
public class App extends Application {

    static final String CRASH_FILE = "crash.txt";

    @Override
    public void onCreate() {
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringWriter sw = new StringWriter();
                    PrintWriter pw = new PrintWriter(sw);
                    pw.println("Wichtel Würfel – Absturzbericht");
                    pw.println("Zeit: " + new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.GERMANY).format(new Date()));
                    pw.println("Gerät: " + Build.MANUFACTURER + " " + Build.MODEL + " (" + Build.DEVICE + ")");
                    pw.println("Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
                    try {
                        pw.println("App-Version: " + getPackageManager().getPackageInfo(getPackageName(), 0).versionName);
                    } catch (Throwable ignored) {
                    }
                    pw.println("Thread: " + t.getName());
                    pw.println();
                    e.printStackTrace(pw);
                    pw.flush();
                    FileOutputStream out = new FileOutputStream(new File(getFilesDir(), CRASH_FILE));
                    out.write(sw.toString().getBytes("UTF-8"));
                    out.close();
                } catch (Throwable ignored) {
                }
                if (previous != null) previous.uncaughtException(t, e);
                else System.exit(2);
            }
        });
        super.onCreate();
    }
}
