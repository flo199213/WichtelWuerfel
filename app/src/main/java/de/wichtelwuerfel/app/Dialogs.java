package de.wichtelwuerfel.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Einheitliche, schlichte Dialoge. */
public final class Dialogs {

    public interface TextResult {
        void onText(String text);
    }

    private Dialogs() {
    }

    public static void toast(Activity a, String msg) {
        Toast.makeText(a, msg, Toast.LENGTH_LONG).show();
    }

    public static void info(Activity a, String title, String msg) {
        new AlertDialog.Builder(a).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show();
    }

    public static void confirm(Activity a, String title, String msg, String yes, final Runnable onYes) {
        new AlertDialog.Builder(a)
                .setTitle(title)
                .setMessage(msg)
                .setNegativeButton("Abbrechen", null)
                .setPositiveButton(yes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        onYes.run();
                    }
                })
                .show();
    }

    private static EditText field(Activity a, String hint, String value, boolean password) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTypeface(Ui.body(a));
        if (password) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        }
        if (value != null) {
            e.setText(value);
            e.setSelection(value.length());
        }
        return e;
    }

    private static LinearLayout box(Activity a) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 22);
        l.setPadding(p, Ui.dp(a, 8), p, 0);
        return l;
    }

    private static void showWithKeyboard(AlertDialog d) {
        if (d.getWindow() != null) {
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        d.show();
    }

    public static void input(Activity a, String title, String hint, String value, final TextResult r) {
        LinearLayout l = box(a);
        final EditText e = field(a, hint, value, false);
        l.addView(e);
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(l)
                .setNegativeButton("Abbrechen", null)
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dlg, int w) {
                        String t = e.getText().toString().trim();
                        if (t.length() > 0) r.onText(t);
                    }
                })
                .create();
        showWithKeyboard(d);
    }

    /**
     * Fragt das Admin-Passwort ab. Ist noch keines festgelegt, wird es zuerst festgelegt.
     */
    public static void adminGate(final Activity a, final Runnable onSuccess) {
        final Store store = Store.get(a);
        if (!store.hasAdminPassword()) {
            setPassword(a, "Admin-Passwort festlegen",
                    "Zum Bearbeiten von Spielen wird ein Admin-Passwort benötigt. Bitte jetzt festlegen:", onSuccess);
            return;
        }
        LinearLayout l = box(a);
        final EditText e = field(a, "Admin-Passwort", null, true);
        l.addView(e);
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle("Admin-Bereich")
                .setView(l)
                .setNegativeButton("Abbrechen", null)
                .setPositiveButton("Öffnen", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dlg, int w) {
                        if (store.checkAdminPassword(e.getText().toString())) {
                            onSuccess.run();
                        } else {
                            toast(a, "Falsches Passwort.");
                        }
                    }
                })
                .create();
        showWithKeyboard(d);
    }

    /** Neues Admin-Passwort festlegen (zweimal eingeben). */
    public static void setPassword(final Activity a, String title, String message, final Runnable onDone) {
        LinearLayout l = box(a);
        TextView msg = new TextView(a);
        msg.setText(message);
        msg.setTypeface(Ui.body(a));
        msg.setPadding(0, 0, 0, Ui.dp(a, 8));
        l.addView(msg);
        final EditText e1 = field(a, "Neues Passwort", null, true);
        final EditText e2 = field(a, "Passwort wiederholen", null, true);
        l.addView(e1);
        l.addView(e2);
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(l)
                .setNegativeButton("Abbrechen", null)
                .setPositiveButton("Speichern", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dlg, int w) {
                        String p1 = e1.getText().toString();
                        if (p1.length() < 4) {
                            toast(a, "Das Passwort muss mindestens 4 Zeichen haben.");
                        } else if (!p1.equals(e2.getText().toString())) {
                            toast(a, "Die Passwörter stimmen nicht überein.");
                        } else {
                            Store.get(a).setAdminPassword(p1);
                            toast(a, "Admin-Passwort gespeichert.");
                            if (onDone != null) onDone.run();
                        }
                    }
                })
                .create();
        showWithKeyboard(d);
    }
}
