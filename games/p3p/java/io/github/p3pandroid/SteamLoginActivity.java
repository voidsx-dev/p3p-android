package io.github.p3pandroid;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.concurrent.atomic.AtomicReference;

import io.github.p3pandroid.steam.Account;
import io.github.p3pandroid.steam.SteamLogin;

/**
 * Logs in to the player's own Steam account: name and password, then the Steam Guard code or the approval in the Steam
 * app (SteamLogin). The password goes to Steam, encrypted, and nowhere else: it is not stored, logged or kept on screen,
 * and screenshots of this screen are off.
 */
public class SteamLoginActivity extends Activity implements SteamLogin.Prompt {
    private EditText name, password, code;
    private TextView status;
    private Button action;
    private volatile boolean cancelled;
    private boolean running, guard;  // on the UI thread
    private final AtomicReference<String> typedCode = new AtomicReference<>();

    private String t(String spanish, String english) { return Lang.t(spanish, english); }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);
        LinearLayout card = Ui.card(this, root);
        card.addView(Ui.title(this, t("Iniciar sesión en Steam", "Log in to Steam")));
        card.addView(Ui.hint(this, t("La contraseña se envía cifrada a Steam y no se guarda. Solo se guarda, cifrado, el permiso de acceso que da Steam.",
                "Your password is sent encrypted to Steam and is not stored. Only the access token Steam gives is stored, encrypted.")));
        name = field(card, t("Nombre de cuenta de Steam", "Steam account name"),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        name.setAutofillHints(View.AUTOFILL_HINT_USERNAME);
        password = field(card, t("Contraseña", "Password"), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setAutofillHints(View.AUTOFILL_HINT_PASSWORD);
        code = field(card, t("Código de Steam Guard", "Steam Guard code"),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        code.setFilters(new InputFilter[] {new InputFilter.LengthFilter(8)});
        code.setVisibility(View.GONE);
        status = Ui.label(this, "");
        status.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        card.addView(status);
        action = Ui.primary(this);
        action.setText(t("Iniciar sesión", "Log in"));
        action.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (guard) sendCode();
                else start();
            }
        });
        card.addView(action, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 52)));
        Button cancel = Ui.action(this, t("Cancelar", "Cancel"), new View.OnClickListener() {
            @Override
            public void onClick(View v) { finish(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 46));
        lp.topMargin = Ui.dp(this, 10);
        card.addView(cancel, lp);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Ui.background());
        scroll.addView(root);
        setContentView(scroll);
    }

    private EditText field(LinearLayout card, String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(Ui.MUTED);
        e.setTextColor(Ui.TEXT);
        e.setInputType(type);
        e.setSingleLine(true);
        e.setSaveEnabled(false);
        e.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        card.addView(e, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 52)));
        return e;
    }

    private void start() {
        if (running) return;
        final String account = name.getText().toString().trim();
        Editable typed = password.getText();
        if (account.isEmpty() || typed.length() == 0) {
            status.setText(t("Escribe tu nombre de cuenta y tu contraseña.", "Enter your account name and password."));
            return;
        }
        final char[] secret = new char[typed.length()];
        typed.getChars(0, secret.length, secret, 0);
        typed.clear();
        running = true;
        show(false, false);
        status.setText(t("Conectando con Steam…", "Connecting to Steam…"));
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                boolean done = false;
                try {
                    SteamLogin.Result r = SteamLogin.login(account, secret, "P3P Android (" + Build.MODEL + ")",
                            SteamLoginActivity.this);
                    if (r != null && !cancelled) {
                        done = new Account(getApplicationContext()).logIn(r);
                        if (!done) error = t("No se pudo guardar la sesión en este dispositivo.", "The session could not be stored on this device.");
                    }
                } catch (SteamLogin.Refused e) {
                    error = refusal(e.result);
                } catch (Exception e) {
                    error = t("No se pudo conectar con Steam. Comprueba tu conexión e inténtalo de nuevo.",
                            "Could not connect to Steam. Check your connection and try again.");
                }
                ended(done, error);
            }
        }, "steam-login").start();
    }

    private String refusal(int result) {
        if (result == SteamLogin.INVALID_PASSWORD) return t("El nombre de cuenta o la contraseña no son correctos.", "Wrong account name or password.");
        if (result == SteamLogin.RATE_LIMIT || result == SteamLogin.THROTTLED)
            return t("Demasiados intentos. Espera un rato y vuelve a probar.", "Too many attempts. Wait a while and try again.");
        if (result == SteamLogin.EXPIRED) return t("El inicio de sesión caducó. Inténtalo de nuevo.", "The login expired. Try again.");
        return Lang.f("Steam rechazó el inicio de sesión (error %d).", "Steam refused the login (error %d).", result);
    }

    private void ended(final boolean done, final String error) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                running = false;
                if (cancelled) return;
                if (done) {
                    setResult(RESULT_OK);
                    finish();
                    return;
                }
                show(true, false);
                status.setText(error == null ? "" : error);
            }
        });
    }

    // Which fields are on screen: name and password, or the Steam Guard code.
    private void show(boolean credentials, boolean codeField) {
        guard = codeField;
        name.setVisibility(credentials ? View.VISIBLE : View.GONE);
        password.setVisibility(credentials ? View.VISIBLE : View.GONE);
        code.setVisibility(codeField ? View.VISIBLE : View.GONE);
        action.setVisibility(credentials || codeField ? View.VISIBLE : View.GONE);
        action.setText(codeField ? t("Enviar código", "Send code") : t("Iniciar sesión", "Log in"));
        if (codeField) code.requestFocus();
    }

    private void sendCode() {
        String c = code.getText().toString().trim();
        if (c.isEmpty()) return;
        code.setText("");
        status.setText(t("Comprobando…", "Checking…"));
        typedCode.set(c);
    }

    // ---- SteamLogin.Prompt, on the login's thread ----

    @Override
    public void onGuard(final boolean withCode, final boolean byEmail, final boolean approval) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (cancelled) return;
                show(false, withCode);
                String text = "";
                if (approval) text = t("Aprueba el inicio de sesión en la app de Steam y vuelve aquí.", "Approve the login in the Steam app, then come back here.");
                if (withCode && approval) text += "\n" + t("También puedes escribir el código de Steam Guard.", "You can also type the Steam Guard code.");
                else if (withCode) text = byEmail ? t("Escribe el código que Steam te envió por correo.", "Enter the code Steam sent you by e-mail.")
                        : t("Escribe el código de la app de Steam.", "Enter the code from the Steam app.");
                status.setText(text);
            }
        });
    }

    @Override
    public void onWrongCode() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() { status.setText(t("Ese código no es correcto. Prueba otra vez.", "That code is wrong. Try again.")); }
        });
    }

    @Override
    public String takeCode() { return typedCode.getAndSet(null); }

    @Override
    public boolean cancelled() { return cancelled; }

    @Override
    protected void onDestroy() {
        cancelled = true;
        super.onDestroy();
    }
}
