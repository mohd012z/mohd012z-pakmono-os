package com.pakmono.os.overlay;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

/** User-started floating app control. It never represents a running VM. */
public final class FloatingService extends Service {
    private static final int NOTIFICATION_ID = 802;
    private static final String CHANNEL = "pakmono-floating";
    private WindowManager windows;
    private View widget;
    private WindowManager.LayoutParams params;
    private boolean expanded = false;
    @Override public IBinder onBind(Intent i) { return null; }
    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius); return d;
    }
    @Override public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT < 26 || !Settings.canDrawOverlays(this)) { stopSelf(); return; }
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,"Pakmono floating control",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this,0,
            new Intent(this,com.pakmono.os.MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(this,CHANNEL)
            .setContentTitle("Pakmono floating control")
            .setContentText("Tap to open Pakmono OS. No virtual machine is running.")
            .setSmallIcon(android.R.drawable.ic_menu_manage).setOngoing(true)
            .setContentIntent(open).build();
        try { startForeground(NOTIFICATION_ID,notification); }
        catch (RuntimeException denied) { stopSelf(); return; }
        windows = (WindowManager)getSystemService(WINDOW_SERVICE);
        params = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START; params.x = 0; params.y = 200;
        widget = buildView();
        try { windows.addView(widget,params); }
        catch (RuntimeException denied) { stopSelf(); }
    }
    private View buildView() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(8,8,8,8);
        container.setBackground(bg(0xff101b30,28));
        TextView bubble = new TextView(this);
        bubble.setText(" P "); bubble.setTextSize(22); bubble.setTextColor(Color.WHITE);
        bubble.setGravity(Gravity.CENTER); bubble.setPadding(20,12,20,12);
        bubble.setBackground(bg(0xff245bc4,26));
        container.addView(bubble);
        LinearLayout detail = new LinearLayout(this);
        detail.setOrientation(LinearLayout.VERTICAL);
        detail.setVisibility(View.GONE);
        addLine(detail,"No VM running",null);
        addLine(detail,"Open Pakmono",()->{
            Intent intent = new Intent(this,com.pakmono.os.MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(intent);
        });
        addLine(detail,"Close overlay",this::stopSelf);
        container.addView(detail);
        bubble.setOnTouchListener(new View.OnTouchListener() {
            float startRawX,startRawY;int initialX,initialY;boolean moved;
            @Override public boolean onTouch(View v,android.view.MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startRawX=event.getRawX();startRawY=event.getRawY();
                        initialX=params.x;initialY=params.y;moved=false;return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx=event.getRawX()-startRawX,dy=event.getRawY()-startRawY;
                        if (Math.abs(dx)>8 || Math.abs(dy)>8) moved=true;
                        if (moved) {
                            params.x=initialX+(int)dx;params.y=initialY+(int)dy;
                            if (windows!=null) windows.updateViewLayout(widget,params);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) { expanded=!expanded;
                            detail.setVisibility(expanded?View.VISIBLE:View.GONE); }
                        return true;
                    default: return false;
                }
            }
        });
        return container;
    }
    private void addLine(LinearLayout p,String title,Runnable click) {
        TextView text = new TextView(this);
        text.setText(title);text.setTextColor(Color.WHITE);text.setTextSize(14);
        text.setPadding(18,16,18,16);p.addView(text);
        if (click!=null) text.setOnClickListener(v->click.run());
    }
    @Override public void onDestroy() {
        if (windows!=null && widget!=null) { try { windows.removeView(widget); } catch (RuntimeException ignored) {} }
        stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy();
    }
}
