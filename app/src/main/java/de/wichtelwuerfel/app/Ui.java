package de.wichtelwuerfel.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

/** Kleine UI-Helfer: Schriften, Maße, Systemleisten-Abstände. */
public final class Ui {

    private static Typeface display;
    private static Typeface body;
    private static Typeface bodyBold;
    private static String displayKey;

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static void resetFonts() {
        display = null;
        displayKey = null;
    }

    public static Typeface fontFor(Context c, String key) {
        String file;
        if (Store.FONT_COMIC.equals(key)) file = "fonts/comic_relief_bold.ttf";
        else if (Store.FONT_ANTON.equals(key)) file = "fonts/anton.ttf";
        else file = "fonts/archivo_black.ttf";
        try {
            return Typeface.createFromAsset(c.getAssets(), file);
        } catch (Exception e) {
            return Typeface.DEFAULT_BOLD;
        }
    }

    /** Verspielte Displayschrift für Überschriften (in den Optionen wählbar). */
    public static Typeface display(Context c) {
        String key = Store.get(c).displayFont();
        if (display == null || !key.equals(displayKey)) {
            display = fontFor(c, key);
            displayKey = key;
        }
        return display;
    }

    public static Typeface body(Context c) {
        if (body == null) {
            try {
                body = Typeface.createFromAsset(c.getAssets(), "fonts/poppins_medium.ttf");
            } catch (Exception e) {
                body = Typeface.DEFAULT;
            }
        }
        return body;
    }

    public static Typeface bodyBold(Context c) {
        if (bodyBold == null) {
            try {
                bodyBold = Typeface.createFromAsset(c.getAssets(), "fonts/poppins_bold.ttf");
            } catch (Exception e) {
                bodyBold = Typeface.DEFAULT_BOLD;
            }
        }
        return bodyBold;
    }

    /**
     * Wendet die App-Schriften rekursiv an. Views mit tag="display" erhalten die Displayschrift,
     * tag="bold" die fette Fließtextschrift, alle anderen TextViews die normale Fließtextschrift.
     */
    public static void applyFonts(View v) {
        Context c = v.getContext();
        if (v instanceof TextView) {
            Object tag = v.getTag();
            TextView tv = (TextView) v;
            if ("display".equals(tag)) tv.setTypeface(display(c));
            else if ("bold".equals(tag)) tv.setTypeface(bodyBold(c));
            else if ("keep".equals(tag)) { /* unverändert */ }
            else tv.setTypeface(body(c));
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            // Schatten (elevation) nicht am Rand der Eltern-View eckig abschneiden.
            // Ausnahme: Scroll-Container selbst und deren direkte Eltern. Android begrenzt eine
            // Scroll-Liste nur dann auf ihren Bereich, wenn die Eltern-View clipChildren=true hat –
            // sonst läuft der gescrollte Inhalt über die Grenzen hinaus.
            if (!isScroller(g) && !hasScrollerChild(g)) {
                g.setClipChildren(false);
                g.setClipToPadding(false);
            }
            for (int i = 0; i < g.getChildCount(); i++) applyFonts(g.getChildAt(i));
        }
    }

    private static boolean isScroller(View v) {
        return v instanceof ScrollView || v instanceof AbsListView || v instanceof Spinner;
    }

    private static boolean hasScrollerChild(ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) if (isScroller(g.getChildAt(i))) return true;
        return false;
    }

    /**
     * Setzt das Layout einer Activity, wendet die Schriften an und sorgt dafür, dass Inhalte
     * nicht unter Status-/Navigationsleiste oder Tastatur liegen (auch bei Edge-to-Edge ab Android 15).
     */
    public static View setup(Activity a, int layoutRes) {
        // Erst das Layout setzen (legt die DecorView an), dann die Systemleisten konfigurieren.
        // Umgekehrt stürzt z. B. ColorOS 15 (OPPO) mit einer NullPointerException ab.
        a.setContentView(layoutRes);
        enableEdgeToEdge(a);
        View root = ((ViewGroup) a.findViewById(android.R.id.content)).getChildAt(0);
        applyFonts(root);
        applySystemBarPadding(root);
        return root;
    }

    /** Einheitliches Edge-to-Edge auf allen Android-Versionen (ab 5.0). */
    @SuppressWarnings("deprecation")
    public static void enableEdgeToEdge(Activity a) {
        Window w = a.getWindow();
        w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        if (Build.VERSION.SDK_INT < 35) {
            w.setStatusBarColor(Build.VERSION.SDK_INT >= 23 ? Color.TRANSPARENT : 0x40000000);
            w.setNavigationBarColor(Build.VERSION.SDK_INT >= 26 ? Color.TRANSPARENT : 0xFF2B2540);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            try {
                WindowInsetsController c = w.getDecorView().getWindowInsetsController();
                if (c != null) {
                    int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    c.setSystemBarsAppearance(light, light);
                }
            } catch (Exception ignored) {
                // Herstellerspezifische Eigenheiten: dann bleiben die Standard-Symbolfarben
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (Build.VERSION.SDK_INT >= 23) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            w.getDecorView().setSystemUiVisibility(flags);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            w.setNavigationBarContrastEnforced(false);
        }
    }

    public static void applySystemBarPadding(final View root) {
        final int l = root.getPaddingLeft(), t = root.getPaddingTop(), r = root.getPaddingRight(), b = root.getPaddingBottom();
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            @SuppressWarnings("deprecation")
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                int il, it, ir, ib;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets s = in.getInsets(WindowInsets.Type.systemBars()
                            | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                    il = s.left; it = s.top; ir = s.right; ib = s.bottom;
                } else {
                    il = in.getSystemWindowInsetLeft();
                    it = in.getSystemWindowInsetTop();
                    ir = in.getSystemWindowInsetRight();
                    ib = in.getSystemWindowInsetBottom();
                }
                v.setPadding(l + il, t + it, r + ir, b + ib);
                return in;
            }
        });
        root.requestApplyInsets();
    }
}
