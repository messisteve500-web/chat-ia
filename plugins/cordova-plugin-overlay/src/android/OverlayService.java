package com.chatia.overlay;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public class OverlayService extends Service {

    private WindowManager wm;
    private View bubble, window;
    private LinearLayout root, pageContent, navigation;
    private String currentPage = "messages";

    private final String[] defaults = {
        "Quel est ton nom ?",
        "Aide-moi à rédiger un message.",
        "Donne-moi une information utile."
    };

    private final String[] icons = {"🤖", "✦", "◉", "✧"};
    private final int[] themes = {
        0xff101827, 0xffedf3fc, 0xff092342
    };

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(41, notification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(41, notification());
        }
    }

    private Notification notification() {
        String channel = "chatia";

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(
                channel, "Chat-IA", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE))
                .createNotificationChannel(c);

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

    private int dp(float v) {
        return (int)(v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private android.content.SharedPreferences prefs() {
        return getSharedPreferences("chatia_settings", MODE_PRIVATE);
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), 0xff293954);
        return d;
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(dp(10), dp(9), dp(10), dp(9));
        return t;
    }

    private int themeColor() {
        return prefs().getInt("theme", themes[0]);
    }

    private boolean lightTheme() {
        return themeColor() == themes[1];
    }

    private int foreground() {
        return lightTheme() ? 0xff17233b : Color.WHITE;
    }

    private int muted() {
        return lightTheme() ? 0xff65738b : 0xffa5b5cc;
    }

    private void showBubble() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            stopSelf();
            return;
        }

        if (bubble != null) return;

        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            dp(30), dp(30), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);

        p.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        p.x = dp(10);

        TextView b = new TextView(this);
        b.setText(prefs().getString("icon", "🤖"));
        b.setTextSize(15);
        b.setGravity(Gravity.CENTER);
        b.setBackground(bg(0xff67e8f9, 50));

        bubble = b;
        wm.addView(bubble, p);
        bubble.setOnClickListener(v -> toggleWindow(type));
    }

    private void toggleWindow(int type) {
        if (window != null) {
            try { wm.removeView(window); } catch (Exception ignored) {}
            window = null;
            return;
        }

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(10), dp(12), dp(8));
        root.setBackground(bg(themeColor(), 22));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("🤖 CHAT-IA", 18, 0xff67e8f9);
        title.setTypeface(null, 1);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(44), 1));

        TextView close = text("✕", 20, foreground());
        close.setGravity(Gravity.CENTER);
        header.addView(close, new LinearLayout.LayoutParams(dp(42), dp(44)));
        close.setOnClickListener(v -> toggleWindow(type));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        pageContent = new LinearLayout(this);
        pageContent.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(pageContent);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        navigation = new LinearLayout(this);
        navigation.setGravity(Gravity.CENTER);
        navigation.setBackground(bg(0xff0a1323, 14));

        String[][] tabs = {
            {"▤", "Messages", "messages"},
            {"⚙", "Paramètres", "settings"},
            {"✧", "Questions", "questions"}
        };

        for (String[] tab : tabs) {
            TextView b = text(tab[0] + "\n" + tab[1], 11, 0xff67e8f9);
            b.setGravity(Gravity.CENTER);
            b.setPadding(dp(2), dp(7), dp(2), dp(7));
            navigation.addView(b, new LinearLayout.LayoutParams(0, dp(52), 1));
            b.setOnClickListener(v -> showPage(tab[2]));
        }

        root.addView(navigation);

        int width = Math.min(dp(350),
            getResources().getDisplayMetrics().widthPixels - dp(20));

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            width, dp(510), type,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);

        p.gravity = Gravity.CENTER;
        p.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;

        window = root;
        wm.addView(window, p);
        showPage(currentPage);
    }

    private void heading(String s) {
        TextView t = text(s, 21, foreground());
        t.setTypeface(null, 1);
        pageContent.addView(t);
    }

    private void description(String s) {
        pageContent.addView(text(s, 13, muted()));
    }

    private void button(String s, Runnable action) {
        TextView b = text(s, 14, 0xff08101c);
        b.setGravity(Gravity.CENTER);
        b.setTypeface(null, 1);
        b.setBackground(bg(0xff67e8f9, 12));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(44));
        p.setMargins(0, dp(5), 0, dp(5));
        pageContent.addView(b, p);
        b.setOnClickListener(v -> action.run());
    }

    private void showPage(String page) {
        currentPage = page;
        pageContent.removeAllViews();

        if ("messages".equals(page)) {
            heading("Messages");
            description("WhatsApp Business");

            TextView card = text(
                "W   WhatsApp Business\n\n"
                + "La synchronisation complète des contacts et "
                + "conversations nécessite une intégration autorisée.\n\n"
                + "Cette fenêtre ne lit pas automatiquement "
                + "l'historique privé de WhatsApp.",
                14, foreground());
            card.setBackground(bg(0xff17283b, 15));
            pageContent.addView(card);

            button("Ouvrir WhatsApp Business", () -> {
                Intent launch = getPackageManager()
                    .getLaunchIntentForPackage("com.whatsapp.w4b");
                if (launch == null) {
                    Toast.makeText(this,
                        "WhatsApp Business n'est pas installé.",
                        Toast.LENGTH_LONG).show();
                } else {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                }
            });

            description("Les messages accessibles via un service "
                + "de notifications autorisé pourront être ajoutés "
                + "dans une prochaine intégration.");
        }

        else if ("settings".equals(page)) {
            heading("Paramètres");
            description("Personnaliser la fenêtre flottante");

            heading("Icône de la bulle");
            for (String icon : icons) {
                button(icon + "   Utiliser cette icône", () -> setIcon(icon));
            }

            heading("Thème");
            button("🌑 Sombre", () -> setTheme(themes[0]));
            button("☀ Clair", () -> setTheme(themes[1]));
            button("🔵 Bleu néon", () -> setTheme(themes[2]));

            description("La bulle mesure 30 × 30 dp.");
        }

        else if ("questions".equals(page)) {
            heading("Questions rapides");
            description("Modifie chaque question puis enregistre.");

            EditText[] fields = new EditText[3];

            for (int i = 0; i < 3; i++) {
                final int index = i;
                String value = prefs().getString("question" + i, defaults[i]);

                TextView label = text("Question " + (i + 1), 14, 0xff67e8f9);
                pageContent.addView(label);

                EditText edit = new EditText(this);
                edit.setText(value);
                edit.setTextColor(foreground());
                edit.setHintTextColor(muted());
                edit.setHint("Saisir une question");
                edit.setTextSize(14);
                edit.setPadding(dp(10), dp(8), dp(10), dp(8));
                edit.setBackground(bg(0xff17283b, 12));
                pageContent.addView(edit);
                fields[i] = edit;

                button("📋 Copier la question " + (i + 1), () -> {
                    String q = fields[index].getText().toString();
                    if (q.trim().isEmpty()) return;
                    android.content.ClipboardManager clipboard =
                        (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("Question Chat-IA", q));
                    Toast.makeText(this, "Question copiée",
                        Toast.LENGTH_SHORT).show();
                });
            }

            button("💾 Enregistrer les 3 questions", () -> {
                android.content.SharedPreferences.Editor e = prefs().edit();
                for (int i = 0; i < 3; i++) {
                    String q = fields[i].getText().toString().trim();
                    if (!q.isEmpty()) e.putString("question" + i, q);
                }
                e.apply();
                Toast.makeText(this, "Questions enregistrées",
                    Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void setTheme(int color) {
        prefs().edit().putInt("theme", color).apply();
        if (root != null) root.setBackground(bg(color, 22));
        showPage(currentPage);
    }

    private void setIcon(String icon) {
        prefs().edit().putString("icon", icon).apply();
        if (bubble instanceof TextView) {
            ((TextView)bubble).setText(icon);
        }
        Toast.makeText(this, "Icône modifiée", Toast.LENGTH_SHORT).show();
    }

    private void removeViews() {
        try { if (window != null) wm.removeView(window); }
        catch (Exception ignored) {}
        try { if (bubble != null) wm.removeView(bubble); }
        catch (Exception ignored) {}
        window = null;
        bubble = null;
        root = null;
        pageContent = null;
        navigation = null;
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
