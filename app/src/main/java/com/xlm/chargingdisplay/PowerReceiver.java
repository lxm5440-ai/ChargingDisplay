package com.xlm.chargingdisplay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.provider.Settings;

public class PowerReceiver extends BroadcastReceiver {
    static final String CHANNEL = "charging";

    @Override
    public void onReceive(Context ctx, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_POWER_DISCONNECTED.equals(action)) {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm != null) nm.cancel(1);
            ctx.sendBroadcast(new Intent(ChargeActivity.ACTION_EXIT).setPackage(ctx.getPackageName()));
            return;
        }
        boolean plugged = Intent.ACTION_POWER_CONNECTED.equals(action);
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            Intent sticky = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            plugged = sticky != null && sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        }
        if (!plugged) return;

        Intent show = new Intent(ctx, ChargeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        // 有悬浮窗权限时可直接从后台拉起全屏界面（息屏也会亮屏）
        if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(ctx)) {
            try {
                ctx.startActivity(show);
                return;
            } catch (Exception ignored) {
            }
        }
        // 兜底：全屏通知，息屏/锁屏时系统会直接打开界面，亮屏时点通知打开
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "充电显示", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, show,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(ctx, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_battery_charging)
                .setContentTitle("充电中")
                .setContentText("点开查看充电状态")
                .setCategory(Notification.CATEGORY_CALL)
                .setFullScreenIntent(pi, true)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        try {
            nm.notify(1, n);
        } catch (Exception ignored) {
        }
    }
}
