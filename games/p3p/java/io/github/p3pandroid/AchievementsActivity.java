package io.github.p3pandroid;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.IOException;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.p3pandroid.steam.Account;
import io.github.p3pandroid.steam.SteamLogin;
import io.github.p3pandroid.steam.SteamStats;
import io.github.p3pandroid.steam.Stats;

/**
 * The achievements of the player's own Steam account, and the only place where one can be unlocked or removed by hand: one
 * at a time, asking first. The list always shows what Steam has, never what was asked of it.
 */
public class AchievementsActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<Button> buttons = new ArrayList<>();
    private Account account;
    private SteamStats steam;
    private TextView status;
    private Button retry;
    private LinearLayout list;
    private boolean gone;  // on the UI thread

    private String t(String spanish, String english) { return Lang.t(spanish, english); }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        account = new Account(getApplicationContext());
        steam = new SteamStats(GameActivity.STEAM_APP, account);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);
        LinearLayout card = Ui.card(this, root);
        card.addView(Ui.title(this, t("Logros de Steam", "Steam achievements")));
        card.addView(Ui.hint(this, t("Los cambios se hacen en tu perfil real de Steam y tus amigos pueden verlos.",
                "Changes are made on your real Steam profile, and your friends may see them.")));
        status = Ui.label(this, "");
        status.setPadding(0, 0, 0, Ui.dp(this, 10));
        card.addView(status);
        LinearLayout row = new LinearLayout(this);
        retry = Ui.action(this, t("Actualizar", "Refresh"), new View.OnClickListener() {
            @Override
            public void onClick(View v) { load(); }
        });
        row.addView(retry);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 10);
        row.addView(Ui.action(this, t("Volver", "Back"), new View.OnClickListener() {
            @Override
            public void onClick(View v) { finish(); }
        }), lp);
        card.addView(row);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(Ui.background());
        scroll.addView(root);
        setContentView(scroll);
        load();
    }

    private void load() {
        work(t("Cargando los logros…", "Loading achievements…"), new Request() {
            @Override
            public List<Stats.Achievement> run() throws IOException { return steam.load(); }
        });
    }

    private void change(final Stats.Achievement a) {
        final boolean unlock = !a.unlocked;
        work(t("Enviando a Steam…", "Sending to Steam…"), new Request() {
            @Override
            public List<Stats.Achievement> run() throws IOException { return steam.set(a.api, unlock); }
        });
    }

    private interface Request {
        List<Stats.Achievement> run() throws IOException;
    }

    private void work(String doing, final Request request) {
        busy(true);
        status.setText(doing);
        worker.execute(new Runnable() {
            @Override
            public void run() {
                List<Stats.Achievement> all = null;
                String error = null;
                try {
                    all = request.run();
                } catch (SteamLogin.Refused e) {
                    error = account.expired() ? t("La sesión de Steam caducó: vuelve a iniciarla.", "Your Steam login expired: log in again.")
                            : Lang.f("Steam rechazó el inicio de sesión (error %d).", "Steam refused the login (error %d).", e.result);
                } catch (Stats.Refused e) {
                    account.log("steam: " + e.getMessage());
                    error = Lang.f("Steam no aceptó la petición (error %d).", "Steam did not accept the request (error %d).", e.result);
                } catch (Exception e) {
                    account.log("steam: achievements: " + e);
                    error = t("No se pudo conectar con Steam. Comprueba tu conexión e inténtalo de nuevo.",
                            "Could not connect to Steam. Check your connection and try again.");
                }
                show(all, error);
            }
        });
    }

    private void show(final List<Stats.Achievement> all, final String error) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (gone) return;
                if (all != null) fill(all);
                else status.setText(error);
                busy(false);
            }
        });
    }

    private void busy(boolean on) {
        retry.setEnabled(!on);
        for (Button b : buttons) b.setEnabled(!on);
    }

    private void fill(List<Stats.Achievement> all) {
        list.removeAllViews();
        buttons.clear();
        int unlocked = 0, restricted = 0;
        for (Stats.Achievement a : all) {
            if (a.unlocked) unlocked++;
            if (a.restricted) restricted++;
            add(a);
        }
        account.countAchievements(unlocked, all.size());
        account.log("steam: " + unlocked + " of " + all.size() + " achievements, " + restricted + " restricted to the game's servers");
        String text = all.isEmpty() ? t("Steam no dio ningún logro para este juego.", "Steam gave no achievements for this game.")
                : Lang.f("%d de %d desbloqueados", "%d of %d unlocked", unlocked, all.size());
        if (restricted > 0) text += "\n" + t("Steam reserva algunos logros a los servidores del juego: no se pueden cambiar desde aquí.",
                "Steam reserves some achievements for the game's servers: they cannot be changed here.");
        status.setText(text);
    }

    private void add(final Stats.Achievement a) {
        LinearLayout card = Ui.card(this, list);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(Ui.label(this, (a.unlocked ? "✓  " : "") + a.name(Lang.steam())));
        final String description = a.description(Lang.steam());
        final boolean covered = a.hidden && !a.unlocked;
        final TextView about = Ui.hint(this, covered ? t("Oculto: toca para ver la descripción (puede revelar la historia).",
                "Hidden: tap to see the description (it may give away the story).") : description);
        about.setPadding(0, Ui.dp(this, 3), 0, 0);
        if (covered) about.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                about.setText(description.isEmpty() ? t("Steam no da la descripción de este logro.", "Steam does not give this achievement's description.") : description);
                about.setClickable(false);
            }
        });
        texts.addView(about);
        if (a.unlocked && a.time > 0) {
            TextView when = Ui.hint(this, DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(a.time * 1000)));
            when.setPadding(0, Ui.dp(this, 3), 0, 0);
            texts.addView(when);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        if (!a.restricted) {
            Button b = Ui.action(this, a.unlocked ? t("Quitar", "Remove") : t("Desbloquear", "Unlock"), new View.OnClickListener() {
                @Override
                public void onClick(View v) { ask(a); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = Ui.dp(this, 12);
            row.addView(b, lp);
            buttons.add(b);
        }
        card.addView(row);
    }

    private void ask(final Stats.Achievement a) {
        String name = a.name(Lang.steam());
        new AlertDialog.Builder(this)
                .setTitle(a.unlocked ? Lang.f("¿Quitar «%s»?", "Remove “%s”?", name) : Lang.f("¿Desbloquear «%s»?", "Unlock “%s”?", name))
                .setMessage(a.unlocked ? t("Se quitará de tu perfil de Steam. Si lo vuelves a conseguir tendrá otra fecha: la actual se pierde.",
                        "It will be removed from your Steam profile. If you get it again it will have a new date: the current one is lost.")
                        : t("Aparecerá en tu perfil de Steam con la fecha de hoy.", "It will appear on your Steam profile with today's date."))
                .setPositiveButton(a.unlocked ? t("Quitar", "Remove") : t("Desbloquear", "Unlock"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) { change(a); }
                })
                .setNegativeButton(t("Cancelar", "Cancel"), null)
                .show();
    }

    @Override
    protected void onDestroy() {
        gone = true;
        worker.execute(new Runnable() {
            @Override
            public void run() { steam.close(); }
        });
        worker.shutdown();
        super.onDestroy();
    }
}
