package com.xlm.chargingdisplay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;

/**
 * 常驻前台服务：动态注册充电广播。
 * ACTION_POWER_CONNECTED/DISCONNECTED 自 Android 8 起不在隐式广播豁免名单，
 * manifest 静态接收器收不到，必须进程存活时动态注册，所以用前台服务保活。
 */
public class WatchService extends Service {
    static volatile boolean running = false;
    static final String EXTRA_SHOW_IF_PLUGGED = "show_if_plugged";
    private static final String CHANNEL = "watch";
    private static final int NOTIF_ID = 2;

    private final PowerReceiver powerReceiver = new PowerReceiver();
    private boolean registered = false;
    private boolean lastPlugged = false;

    static void start(Context ctx, boolean showIfPlugged) {
        Intent i = new Intent(ctx, WatchService.class)
                .putExtra(EXTRA_SHOW_IF_PLUGGED, showIfPlugged);
        try {
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i);
            else ctx.startService(i);
        } catch (Exception ignored) {
            // 后台启动前台服务被系统拦时静默，下次打开应用会再启动
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.createNotificationChannel(new NotificationChannel(
                    CHANNEL, "充电监听", NotificationManager.IMPORTANCE_LOW));
        }
        PendingIntent pi = PendingIntent.getActivity(this, 1,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("充电常驻显示已开启")
                .setContentText("插电自动显示充电界面")
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, n);
            }
        } catch (Exception ignored) {
        }

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
        BroadcastReceiver gate = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent intent) {
                boolean plugged = Intent.ACTION_POWER_CONNECTED.equals(intent.getAction());
                if (plugged == lastPlugged && plugged) {
                    // 已在充电状态重复事件不重复弹（用户点掉后不打扰）
                    return;
                }
                lastPlugged = plugged;
                powerReceiver.onReceive(c, intent);
            }
        };
        // 用 gate 包一层做状态去重，实际显示逻辑复用 PowerReceiver
        this.gate = gate;
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(gate, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(gate, filter);
        }
        registered = true;
    }

    private BroadcastReceiver gate;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        boolean showIfPlugged = intent != null
                && intent.getBooleanExtra(EXTRA_SHOW_IF_PLUGGED, false);
        boolean plugged = isPlugged();
        if (showIfPlugged && plugged && !lastPlugged) {
            lastPlugged = true;
            powerReceiver.onReceive(this, new Intent(Intent.ACTION_POWER_CONNECTED));
        } else if (!showIfPlugged) {
            // 从应用界面启动时同步当前状态，不主动弹（避免打开设置页就跳走）
            lastPlugged = plugged;
        }
        return START_STICKY;
    }

    private boolean isPlugged() {
        Intent sticky = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return sticky != null && sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (registered && gate != null) {
            try {
                unregisterReceiver(gate);
            } catch (Exception ignored) {
            }
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
