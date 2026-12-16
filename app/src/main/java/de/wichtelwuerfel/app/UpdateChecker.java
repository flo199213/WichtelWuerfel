package de.wichtelwuerfel.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Optional update check against the public GitHub releases of this project.
 * Everything runs on a background thread and every failure (no internet, timeout, GitHub down,
 * unexpected JSON) is swallowed silently – the app never depends on the network.
 * Installation uses the framework PackageInstaller API (no FileProvider / AndroidX needed).
 */
public final class UpdateChecker {

    /** Latest release of the public repository. */
    static final String LATEST_URL = "https://api.github.com/repos/flo199213/WichtelWuerfel/releases/latest";
    private static final int TIMEOUT_MS = 6000;
    private static final String APK_NAME = "update.apk";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    /** Automatic check only once per app process. */
    private static boolean checkedThisLaunch;
    /** Downloaded APK waiting for the "install unknown apps" permission (API 26+). */
    private static File pendingApk;

    /** Information about the newest release. */
    static final class Release {
        String tag, title, notes, apkUrl;
        long apkSize;
    }

    private UpdateChecker() {
    }

    // ---------------------------------------------------------------- public entry points

    /** Called on app start: silent unless a newer version exists. */
    public static void checkOnStart(Activity a) {
        if (checkedThisLaunch || !Store.get(a).updateCheckOn()) return;
        checkedThisLaunch = true;
        check(a, false);
    }

    /** Manual check from the options screen: always gives feedback. */
    public static void checkNow(Activity a) {
        check(a, true);
    }

    /** Continue a pending installation after the user granted the install permission. */
    public static void resumePendingInstall(Activity a) {
        if (pendingApk != null && pendingApk.exists() && canInstall(a)) {
            File f = pendingApk;
            pendingApk = null;
            install(a, f);
        }
    }

    public static String installedVersion(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    // ------------------------------------------------------------------------ checking

    private static void check(final Activity a, final boolean manual) {
        final Context app = a.getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                Release r = null;
                try {
                    r = fetchLatest();
                } catch (Throwable ignored) {
                    // no network or unexpected answer -> silently ignore
                }
                final Release rel = r;
                final String current = installedVersion(app);
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!alive(a)) return;
                        if (rel == null) {
                            if (manual) Dialogs.toast(a, "Update-Prüfung nicht möglich (keine Verbindung?).");
                            return;
                        }
                        boolean newer = compareVersions(rel.tag, current) > 0;
                        boolean skipped = rel.tag.equals(Store.get(a).skippedUpdate());
                        if (newer && (manual || !skipped)) {
                            offer(a, rel, current);
                        } else if (manual) {
                            Dialogs.toast(a, "Du hast die neueste Version (" + current + ").");
                        }
                    }
                });
            }
        }, "UpdateCheck").start();
    }

    private static Release fetchLatest() throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(LATEST_URL).openConnection();
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setRequestProperty("User-Agent", "WichtelWuerfel-App");
        try {
            if (c.getResponseCode() != 200) return null;
            JSONObject o = new JSONObject(readAll(c.getInputStream()));
            Release r = new Release();
            r.tag = o.optString("tag_name", "");
            r.title = o.optString("name", r.tag);
            r.notes = o.optString("body", "");
            JSONArray assets = o.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject as = assets.optJSONObject(i);
                    if (as != null && as.optString("name", "").toLowerCase().endsWith(".apk")) {
                        r.apkUrl = as.optString("browser_download_url", null);
                        r.apkSize = as.optLong("size", 0);
                        break;
                    }
                }
            }
            return r.tag.length() > 0 && r.apkUrl != null ? r : null;
        } finally {
            c.disconnect();
        }
    }

    private static String readAll(InputStream in) throws Exception {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), "UTF-8");
        } finally {
            in.close();
        }
    }

    /** Compares versions like "v1.11.0" and "1.10.0"; > 0 if a is newer. */
    static int compareVersions(String a, String b) {
        int[] x = parse(a), y = parse(b);
        for (int i = 0; i < 3; i++) {
            if (x[i] != y[i]) return x[i] - y[i];
        }
        return 0;
    }

    private static int[] parse(String v) {
        int[] out = new int[3];
        if (v == null) return out;
        String[] parts = v.replaceAll("[^0-9.]", "").split("\\.");
        for (int i = 0; i < 3 && i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    private static boolean alive(Activity a) {
        return a != null && !a.isFinishing() && !(Build.VERSION.SDK_INT >= 17 && a.isDestroyed());
    }

    // --------------------------------------------------------------------- dialogs

    private static void offer(final Activity a, final Release r, String current) {
        String notes = r.notes.replace("\r", "").replace("**", "").replace("`", "").replace("## ", "");
        if (notes.length() > 900) notes = notes.substring(0, 900) + " …";
        new AlertDialog.Builder(a)
                .setTitle("Neue Version " + r.tag + " verfügbar")
                .setMessage("Installiert: " + current + "\n\n" + notes + "\n\nJetzt aktualisieren? Deine Spiele bleiben erhalten.")
                .setPositiveButton("Aktualisieren", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        download(a, r);
                    }
                })
                .setNegativeButton("Später", null)
                .setNeutralButton("Überspringen", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        Store.get(a).setSkippedUpdate(r.tag);
                    }
                })
                .show();
    }

    private static void download(final Activity a, final Release r) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 22);
        box.setPadding(p, Ui.dp(a, 12), p, 0);
        final ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        box.addView(bar);
        final TextView label = new TextView(a);
        label.setText("Wird heruntergeladen …");
        box.addView(label);
        final boolean[] cancelled = {false};
        final AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle("Update " + r.tag)
                .setView(box)
                .setCancelable(false)
                .setNegativeButton("Abbrechen", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        cancelled[0] = true;
                    }
                })
                .show();
        final File target = new File(a.getCacheDir(), APK_NAME);
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                try {
                    ok = fetchFile(r, target, bar, label, cancelled);
                } catch (Throwable ignored) {
                }
                final boolean success = ok && !cancelled[0];
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            dlg.dismiss();
                        } catch (Exception ignored) {
                        }
                        if (!alive(a) || cancelled[0]) return;
                        if (!success) {
                            Dialogs.toast(a, "Download fehlgeschlagen. Bitte später erneut versuchen.");
                            return;
                        }
                        if (!canInstall(a)) {
                            askInstallPermission(a, target);
                        } else {
                            install(a, target);
                        }
                    }
                });
            }
        }, "UpdateDownload").start();
    }

    private static boolean fetchFile(Release r, File target, final ProgressBar bar, final TextView label,
                                     boolean[] cancelled) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(r.apkUrl).openConnection();
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(15000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "WichtelWuerfel-App");
        try {
            if (c.getResponseCode() != 200) return false;
            long total = c.getContentLength() > 0 ? c.getContentLength() : r.apkSize;
            InputStream in = c.getInputStream();
            OutputStream out = new FileOutputStream(target);
            long done = 0;
            try {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (cancelled[0]) return false;
                    out.write(buf, 0, n);
                    done += n;
                    final int prog = total > 0 ? (int) (done * 1000 / total) : 0;
                    final long kb = done / 1024;
                    MAIN.post(new Runnable() {
                        @Override
                        public void run() {
                            bar.setProgress(prog);
                            label.setText(kb + " KB");
                        }
                    });
                }
            } finally {
                out.close();
                in.close();
            }
            return total <= 0 || done == total;
        } finally {
            c.disconnect();
        }
    }

    // -------------------------------------------------------------------- installing

    private static boolean canInstall(Context c) {
        return Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls();
    }

    private static void askInstallPermission(final Activity a, File apk) {
        pendingApk = apk;
        new AlertDialog.Builder(a)
                .setTitle("Erlaubnis nötig")
                .setMessage("Damit Wichtel Würfel sich selbst aktualisieren darf, erlaube auf der nächsten Seite "
                        + "„Apps aus dieser Quelle zulassen“ und kehre dann zur App zurück.")
                .setPositiveButton("Weiter", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        try {
                            a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + a.getPackageName())));
                        } catch (Exception e) {
                            Dialogs.toast(a, "Einstellung konnte nicht geöffnet werden.");
                        }
                    }
                })
                .setNegativeButton("Abbrechen", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        pendingApk = null;
                    }
                })
                .show();
    }

    /** Streams the APK into a PackageInstaller session; the system then asks the user to confirm. */
    private static void install(Activity a, File apk) {
        try {
            PackageInstaller pi = a.getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params =
                    new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(a.getPackageName());
            int id = pi.createSession(params);
            PackageInstaller.Session s = pi.openSession(id);
            try {
                InputStream in = new FileInputStream(apk);
                OutputStream out = s.openWrite(APK_NAME, 0, apk.length());
                try {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    s.fsync(out);
                } finally {
                    out.close();
                    in.close();
                }
                Intent cb = new Intent(a, InstallReceiver.class);
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE; // system adds status extras
                PendingIntent pend = PendingIntent.getBroadcast(a, id, cb, flags);
                s.commit(pend.getIntentSender());
            } finally {
                s.close();
            }
        } catch (Throwable e) {
            Dialogs.toast(a, "Installation fehlgeschlagen: " + e.getMessage());
        }
    }
}
