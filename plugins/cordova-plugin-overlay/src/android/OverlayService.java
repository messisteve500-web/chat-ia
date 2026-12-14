package com.chatia.overlay;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;

public class OverlayService extends Service {
    WindowManager wm;
    View bubble;
    View window;
    boolean active=false;

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(41, notification());
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
    }

    Notification notification() {
        String channel="chatia";
        if(Build.VERSION.SDK_INT>=26) {
            NotificationChannel c=new NotificationChannel(
                channel,"chat-ia",NotificationManager.IMPORTANCE_LOW
            );
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE))
                .createNotificationChannel(c);
            return new Notification.Builder(this,channel)
                .setContentTitle("chat-ia actif")
                .setContentText("Bulle flottante activée")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        }
        return new Notification.Builder(this)
            .setContentTitle("chat-ia actif")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build();
    }

    @Override
    public int onStartCommand(Intent intent,int flags,int id) {
        String action=intent==null?"show":intent.getAction();

        if("hide".equals(action)) {
            removeViews();
            stopSelf();
        } else {
            showBubble();
        }
        return START_NOT_STICKY;
    }

    int dp(int value) {
        return (int)(value*getResources().getDisplayMetrics().density);
    }

    GradientDrawable background(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    void showBubble() {
        if(!Settings.canDrawOverlays(this)) {
            Intent i=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            stopSelf();
            return;
        }

        if(active)return;
        active=true;

        int type=Build.VERSION.SDK_INT>=26
            ?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            :WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams p=new WindowManager.LayoutParams(
            dp(62),dp(62),type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );

        p.gravity=Gravity.RIGHT|Gravity.CENTER_VERTICAL;
        p.x=dp(12);

        TextView icon=new TextView(this);
        icon.setText("✦");
        icon.setTextSize(28);
        icon.setGravity(Gravity.CENTER);
        icon.setTextColor(0xff08101c);
        icon.setBackground(background(0xff67e8f9,100));

        bubble=icon;
        wm.addView(bubble,p);
        bubble.setOnClickListener(v->toggleWindow(type));
    }

    void toggleWindow(int type) {
        if(window!=null) {
            wm.removeView(window);
            window=null;
            return;
        }

        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20),dp(20),dp(20),dp(20));
        box.setBackground(background(0xff111c30,22));

        TextView title=new TextView(this);
        title.setText("✦ CHAT-IA");
        title.setTextColor(0xff67e8f9);
        title.setTextSize(20);
        box.addView(title);

        String[] qs={
            "Quel sujet te passionne ?",
            "Quelle musique écoutes-tu ?",
            "Quel endroit aimerais-tu découvrir ?"
        };

        for(int n=0;n<3;n++) {
            TextView q=new TextView(this);
            q.setText("0"+(n+1)+"  "+qs[n]);
            q.setTextColor(0xffedf5ff);
            q.setTextSize(14);
            q.setPadding(0,dp(15),0,dp(15));
            box.addView(q);
        }

        TextView close=new TextView(this);
        close.setText("FERMER");
        close.setTextColor(0xff67e8f9);
        close.setPadding(0,dp(15),0,0);
        box.addView(close);
        close.setOnClickListener(v->toggleWindow(type));

        WindowManager.LayoutParams p=new WindowManager.LayoutParams(
            dp(310),WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );
        p.gravity=Gravity.CENTER;

        window=box;
        wm.addView(window,p);
    }

    void removeViews() {
        try {
            if(window!=null)wm.removeView(window);
            if(bubble!=null)wm.removeView(bubble);
        } catch(Exception ignored) {}

        window=null;
        bubble=null;
        active=false;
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
