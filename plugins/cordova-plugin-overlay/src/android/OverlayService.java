package com.chatia.overlay;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;

public class OverlayService extends Service {

    private WindowManager wm;
    private View bubble;
    private View window;
    private LinearLayout root;
    private LinearLayout pageContent;
    private String currentPage = "home";
    private int themeColor = 0xff111c30;

    private final String[] questions = {
        "Quel sujet aimerais-tu découvrir aujourd'hui ?",
        "Quelle compétence souhaites-tu développer ?",
        "Quelle destination aimerais-tu visiter ?",
        "Quelle technologie t'intéresse le plus ?",
        "Quel est ton projet préféré ?",
        "Comment imagines-tu le futur de l'IA ?"
    };

    private int questionIndex = 0;

    @Override
    public void onCreate() {
        super.onCreate();

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                41,
                notification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            );
        } else {
            startForeground(41, notification());
        }
    }

    private Notification notification() {
        String channel = "chatia";

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(
                channel,
                "Chat-IA",
                NotificationManager.IMPORTANCE_LOW
            );

            ((NotificationManager)getSystemService(
                NOTIFICATION_SERVICE
            )).createNotificationChannel(c);

            return new Notification.Builder(this, channel)
                .setContentTitle("Chat-IA actif")
                .setContentText("Assistant flottant activé")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        }

        return new Notification.Builder(this)
            .setContentTitle("Chat-IA actif")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {

        String action = intent == null ? "show" : intent.getAction();

        if ("hide".equals(action)) {
            removeViews();
            stopSelf();
        } else {
            showBubble();
        }

        return START_NOT_STICKY;
    }

    private int dp(float value) {
        return (int)(value * getResources()
            .getDisplayMetrics().density);
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(dp(8), dp(9), dp(8), dp(9));
        return t;
    }

    private void showBubble() {

        if (Build.VERSION.SDK_INT >= 23 &&
            !Settings.canDrawOverlays(this)) {

            Intent i = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION
            );

            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            stopSelf();
            return;
        }

        if (bubble != null) return;

        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams p =
            new WindowManager.LayoutParams(
                dp(35),
                dp(35),
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            );

        p.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        p.x = dp(12);

        TextView icon = new TextView(this);
        icon.setText(getPreferences().getString("icon", "✦"));
        icon.setTextSize(19);
        icon.setGravity(Gravity.CENTER);
        icon.setTextColor(0xff08101c);
        icon.setBackground(background(0xff67e8f9, 50));

        bubble = icon;
        wm.addView(bubble, p);

        bubble.setOnClickListener(v -> toggleWindow(type));
    }

    private android.content.SharedPreferences getPreferences() {
        return getSharedPreferences("chatia_settings", MODE_PRIVATE);
    }

    private void toggleWindow(int type) {

        if (window != null) {
            try {
                wm.removeView(window);
            } catch (Exception ignored) {}

            window = null;
            return;
        }

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(13), dp(13), dp(13), dp(10));

        root.setBackground(background(
            getPreferences().getInt("theme", 0xff111c30), 23
        ));

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView title = text("✦ CHAT-IA", 19, 0xff67e8f9);
        title.setTypeface(null, 1);

        header.addView(title, new LinearLayout.LayoutParams(
            0, dp(48), 1
        ));

        TextView close = text("✕", 20, Color.WHITE);
        close.setGravity(Gravity.CENTER);
        header.addView(close, new LinearLayout.LayoutParams(
            dp(42), dp(45)
        ));

        close.setOnClickListener(v -> toggleWindow(type));
        root.addView(header);

        // Main content
        ScrollView scroll = new ScrollView(this);
        pageContent = new LinearLayout(this);
        pageContent.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(pageContent);

        root.addView(scroll, new LinearLayout.LayoutParams(
            -1, 0, 1
        ));

        // Navigation
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackground(background(0xff0a1323, 14));

        String[][] tabs = {
            {"⌂", "Accueil", "home"},
            {"▤", "Messages", "messages"},
            {"✧", "Assistant", "assistant"},
            {"⚙", "Réglages", "settings"}
        };

        for (String[] tab : tabs) {
            TextView b = text(
                tab[0] + "\n" + tab[1],
                11,
                0xff67e8f9
            );

            b.setGravity(Gravity.CENTER);
            b.setPadding(dp(2), dp(10), dp(2), dp(10));

            nav.addView(b, new LinearLayout.LayoutParams(
                0, dp(55), 1
            ));

            b.setOnClickListener(v -> showPage(tab[2]));
        }

        root.addView(nav);

        int width = Math.min(
            dp(340),
            getResources().getDisplayMetrics().widthPixels - dp(24)
        );

        WindowManager.LayoutParams p =
            new WindowManager.LayoutParams(
                width,
                dp(510),
                type,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            );

        p.gravity = Gravity.CENTER;
        p.softInputMode =
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;

        window = root;
        wm.addView(window, p);

        showPage("home");
    }

    private void addHeading(String value) {
        TextView t = text(value, 21, Color.WHITE);
        t.setTypeface(null, 1);
        pageContent.addView(t);
    }

    private void addDescription(String value) {
        pageContent.addView(text(value, 13, 0xffa5b5cc));
    }

    private void addButton(String value, Runnable action) {
        TextView b = text(value, 14, 0xff08101c);
        b.setGravity(Gravity.CENTER);
        b.setTypeface(null, 1);
        b.setBackground(background(0xff67e8f9, 12));

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(-1, dp(45));

        p.setMargins(0, dp(7), 0, dp(7));
        pageContent.addView(b, p);

        b.setOnClickListener(v -> action.run());
    }

    private void showPage(String page) {

        currentPage = page;
        pageContent.removeAllViews();

        if ("home".equals(page)) {
            addHeading("Bienvenue dans Chat-IA");
            addDescription("Votre assistant intelligent personnel.");

            addHeading("Suggestions pour vous");

            for (int i = 0; i < 3; i++) {
                final String q =
                    questions[(questionIndex + i) % questions.length];

                TextView item = text("✧  " + q, 14, Color.WHITE);
                item.setBackground(background(0xff1b2a40, 13));

                LinearLayout.LayoutParams p =
                    new LinearLayout.LayoutParams(-1, -2);

                p.setMargins(0, dp(7), 0, dp(7));
                pageContent.addView(item, p);
            }

            addButton("↻ Changer les suggestions", () -> {
                questionIndex = (questionIndex + 3) % questions.length;
                showPage("home");
            });

            addButton("Ouvrir l'assistant", () ->
                showPage("assistant")
            );
        }

        else if ("messages".equals(page)) {
            addHeading("Messagerie");
            addDescription("Vos notifications accessibles.");

            addButton("WhatsApp Messenger", () ->
                Toast.makeText(this,
                    "La réception nécessite l'autorisation de notifications.",
                    Toast.LENGTH_LONG).show()
            );

            addButton("WhatsApp Business", () ->
                Toast.makeText(this,
                    "Connexion officielle Business API à configurer.",
                    Toast.LENGTH_LONG).show()
            );

            addDescription(
                "Aucun historique complet n'est accessible automatiquement. "
                + "Les notifications autorisées pourront être affichées "
                + "après installation du service correspondant."
            );
        }

        else if ("assistant".equals(page)) {
            addHeading("Assistant IA");
            addDescription("Espace de conversation");

            EditText input = new EditText(this);
            input.setSingleLine(false);
            input.setMinLines(2);
            input.setTextColor(Color.WHITE);
            input.setHintTextColor(0xff9baac2);
            input.setHint("Écrivez votre message...");
            input.setPadding(dp(12), dp(12), dp(12), dp(12));
            input.setBackground(background(0xff0a1323, 12));

            pageContent.addView(input);

            addButton("Envoyer ➤", () -> {
                String message = input.getText().toString().trim();

                if (message.isEmpty()) return;

                Toast.makeText(this,
                    "Message prêt. Connexion au moteur IA à configurer.",
                    Toast.LENGTH_LONG).show();

                input.setText("");
            });

            addDescription(
                "La connexion réelle à Gemini sera ajoutée "
                + "avec un serveur sécurisé."
            );
        }

        else if ("settings".equals(page)) {
            addHeading("Personnalisation");

            addDescription("Thème de la fenêtre");

            addButton("Thème sombre", () -> setTheme(0xff111c30));
            addButton("Thème bleu", () -> setTheme(0xff092342));
            addButton("Thème clair", () -> setTheme(0xff34435b));

            addDescription("Icône de la bulle");

            addButton("✦ Robot futuriste", () -> setIcon("✦"));
            addButton("◉ Cercle", () -> setIcon("◉"));
            addButton("✧ Étoile", () -> setIcon("✧"));

            addDescription("Notifications sonores");

            CheckBox sound = new CheckBox(this);
            sound.setText("Activer les sons");
            sound.setTextColor(Color.WHITE);
            sound.setChecked(
                getPreferences().getBoolean("sound", true)
            );

            pageContent.addView(sound);

            sound.setOnCheckedChangeListener((v, checked) ->
                getPreferences().edit()
                    .putBoolean("sound", checked).apply()
            );

            addButton("Son par défaut", () -> selectSound("default"));
            addButton("Son doux", () -> selectSound("soft"));
            addButton("Son numérique", () -> selectSound("digital"));
            addButton("Sans son", () -> selectSound("none"));

            addDescription(
                "Les autorisations Android doivent être accordées "
                + "explicitement dans les paramètres du téléphone."
            );
        }
    }

    private void setTheme(int color) {
        getPreferences().edit().putInt("theme", color).apply();

        if (root != null) {
            root.setBackground(background(color, 23));
        }
    }

    private void setIcon(String icon) {
        getPreferences().edit().putString("icon", icon).apply();

        if (bubble instanceof TextView) {
            ((TextView)bubble).setText(icon);
        }
    }

    private void selectSound(String sound) {
        getPreferences().edit().putString("sound", sound).apply();

        Toast.makeText(this,
            "Son sélectionné : " + sound,
            Toast.LENGTH_SHORT).show();
    }

    private void removeViews() {
        try {
            if (window != null) wm.removeView(window);
        } catch (Exception ignored) {}

        try {
            if (bubble != null) wm.removeView(bubble);
        } catch (Exception ignored) {}

        window = null;
        bubble = null;
        root = null;
        pageContent = null;
    }

    @Override
    public void onDestroy() {
        removeViews();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
