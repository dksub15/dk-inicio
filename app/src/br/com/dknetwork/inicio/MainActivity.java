package br.com.dknetwork.inicio;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * DK Inicio: tela inicial minima.
 * Primeira vez: pede para ser o menu principal e pergunta qual
 * aplicativo sempre abrir. Depois abre esse aplicativo direto,
 * ao ligar e ao apertar Home.
 * Para trocar: Configuracoes > Apps > DK Inicio > Limpar dados.
 */
public class MainActivity extends Activity {

    private static final String PREFS = "dk_inicio";
    private static final String KEY_PKG = "pacote";
    private static final String KEY_CLS = "classe";
    private static final String KEY_ASKED_HOME = "pediu_menu";
    private static final int REQ_HOME = 10;

    private boolean pickerShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String pkg = prefs.getString(KEY_PKG, null);
        String cls = prefs.getString(KEY_CLS, null);
        boolean forcePicker = intent != null && intent.getBooleanExtra("escolher", false);
        if (!forcePicker && pkg != null && cls != null) {
            if (launch(pkg, cls)) {
                return;
            }
        }
        showPicker();
        // Na primeira vez, ja pede para ser o menu principal.
        if (!isDefaultHome() && !prefs.getBoolean(KEY_ASKED_HOME, false)) {
            prefs.edit().putBoolean(KEY_ASKED_HOME, true).apply();
            requestHomeRole();
        }
    }

    private boolean isDefaultHome() {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo info = getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        return info != null && getPackageName().equals(info.activityInfo.packageName);
    }

    private void requestHomeRole() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = (RoleManager) getSystemService(ROLE_SERVICE);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)
                        && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQ_HOME);
                    return;
                }
            }
        } catch (Exception ignored) {
        }
        // Android antigo: abre a tela de escolher o menu principal.
        try {
            Toast.makeText(this, "Escolha DK Inicio como menu principal", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception ignored) {
            try {
                Intent home = new Intent(Intent.ACTION_MAIN);
                home.addCategory(Intent.CATEGORY_HOME);
                startActivity(Intent.createChooser(home, "Menu principal"));
            } catch (Exception ignored2) {
            }
        }
    }

    private boolean launch(String pkg, String cls) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.setComponent(new ComponentName(pkg, cls));
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(i);
            finish();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void showPicker() {
        pickerShown = true;
        final PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = loadApps(pm);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0B0E14"));
        int pad = dp(48);
        root.setPadding(pad, dp(36), pad, dp(36));

        TextView title = new TextView(this);
        title.setText("Qual aplicativo deve sempre abrir ao ligar?");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Clique no aplicativo (controle ou mouse). Ele abre sozinho ao ligar e ao apertar Home.\nPara trocar depois: Configuracoes > Apps > DK Inicio > Limpar dados.");
        sub.setTextColor(Color.parseColor("#9AA7B8"));
        sub.setTextSize(16);
        sub.setPadding(0, dp(10), 0, dp(20));
        root.addView(sub);

        if (!isDefaultHome()) {
            Button homeBtn = new Button(this);
            homeBtn.setText("Tornar DK Inicio o menu principal");
            homeBtn.setTextSize(20);
            homeBtn.setAllCaps(false);
            homeBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    requestHomeRole();
                }
            });
            root.addView(homeBtn, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));
        }

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button first = null;
        for (final ResolveInfo info : apps) {
            Button b = new Button(this);
            b.setText(String.valueOf(info.loadLabel(pm)));
            b.setTextSize(22);
            b.setAllCaps(false);
            b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            b.setPadding(dp(24), 0, dp(24), 0);
            try {
                android.graphics.drawable.Drawable icon = info.loadIcon(pm);
                icon.setBounds(0, 0, dp(48), dp(48));
                b.setCompoundDrawables(icon, null, null, null);
                b.setCompoundDrawablePadding(dp(20));
            } catch (Exception ignored) {
            }
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String pkg = info.activityInfo.packageName;
                    String cls = info.activityInfo.name;
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                            .putString(KEY_PKG, pkg)
                            .putString(KEY_CLS, cls)
                            .apply();
                    if (!isDefaultHome()) {
                        requestHomeRole();
                    }
                    launch(pkg, cls);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(72));
            lp.setMargins(0, dp(6), 0, dp(6));
            list.addView(b, lp);
            if (first == null) first = b;
        }

        setContentView(root);
        if (first != null) first.requestFocus();
    }

    private List<ResolveInfo> loadApps(final PackageManager pm) {
        List<ResolveInfo> apps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        String[] categories = {Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_LEANBACK_LAUNCHER};
        for (String cat : categories) {
            Intent query = new Intent(Intent.ACTION_MAIN);
            query.addCategory(cat);
            for (ResolveInfo info : pm.queryIntentActivities(query, 0)) {
                String pkg = info.activityInfo.packageName;
                if (pkg.equals(getPackageName())) continue;
                if (seen.add(pkg + "/" + info.activityInfo.name)) {
                    apps.add(info);
                }
            }
        }
        Collections.sort(apps, new Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo a, ResolveInfo b) {
                return String.valueOf(a.loadLabel(pm))
                        .compareToIgnoreCase(String.valueOf(b.loadLabel(pm)));
            }
        });
        return apps;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && pickerShown) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
