package com.xlm.chargingdisplay;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;

import java.util.Locale;

public class ChargeActivity extends Activity {
    static final String ACTION_EXIT = "com.xlm.chargingdisplay.EXIT";

    private ChargeView view;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private double smoothedWatts = -1;
    private long firstSampleTime = 0;
    private int firstPercent = -1;
    private boolean preview = false;

    private final BroadcastReceiver exitReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            finish();
        }
    };

    private int frame = 0;
    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            if (frame++ % 20 == 0) update();
            view.tick();
            handler.postDelayed(this, 50);
        }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        preview = getIntent().getBooleanExtra("preview", false);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        view = new ChargeView(this);
        view.setOnClickListener(v -> finish());
        setContentView(view);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(exitReceiver, new IntentFilter(ACTION_EXIT), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(exitReceiver, new IntentFilter(ACTION_EXIT));
        }
        update();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(loop);
        handler.post(loop);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(loop);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(loop);
        try {
            unregisterReceiver(exitReceiver);
        } catch (Exception ignored) {
        }
    }

    private void update() {
        Intent sticky = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (sticky == null) return;
        int level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int percent = (level >= 0 && scale > 0) ? Math.round(level * 100f / scale) : 0;
        int plugged = sticky.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        int status = sticky.getIntExtra(BatteryManager.EXTRA_STATUS, 0);
        int voltageMv = sticky.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        int tempTenths = sticky.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);

        if (plugged == 0 && !preview) {
            finish();
            return;
        }

        BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);

        // 功率：电流(µA) × 电压(V)，平滑处理
        double watts = -1;
        if (bm != null && voltageMv > 0) {
            int currentUa = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            if (currentUa != Integer.MIN_VALUE && currentUa != 0) {
                watts = Math.abs(currentUa) / 1_000_000.0 * (voltageMv / 1000.0);
                if (watts > 200) watts = -1; // 异常值丢弃（个别机型单位是 mA）
                else if (watts < 0.5) watts *= 1000; // 单位是 mA 的机型修正
            }
        }
        if (watts > 0) {
            smoothedWatts = smoothedWatts < 0 ? watts : smoothedWatts * 0.6 + watts * 0.4;
        }

        // 预计充满：优先系统值，其次按电量增速估算
        String eta = "";
        if (percent >= 100) {
            eta = "已充满";
        } else if (bm != null && Build.VERSION.SDK_INT >= 28) {
            long ms = bm.computeChargeTimeRemaining();
            if (ms > 0) eta = "预计 " + formatDuration(ms / 60000) + "充满";
        }
        if (eta.isEmpty() && percent < 100) {
            long now = System.currentTimeMillis();
            if (firstPercent < 0) {
                firstPercent = percent;
                firstSampleTime = now;
            } else if (percent > firstPercent && now > firstSampleTime) {
                double minsPerPercent = (now - firstSampleTime) / 60000.0 / (percent - firstPercent);
                eta = "预计 " + formatDuration(Math.round(minsPerPercent * (100 - percent))) + "充满";
            } else {
                eta = "预计充满时间计算中";
            }
        }

        String title;
        if (percent >= 100 || status == BatteryManager.BATTERY_STATUS_FULL) title = "已充满";
        else if (smoothedWatts >= 20) title = "超级快速充电";
        else if (smoothedWatts >= 10) title = "快速充电";
        else title = "充电中";

        StringBuilder detail = new StringBuilder();
        if (smoothedWatts > 0) detail.append(String.format(Locale.CHINA, "%.1f W", smoothedWatts));
        if (tempTenths > 0) {
            if (detail.length() > 0) detail.append(" · ");
            detail.append(String.format(Locale.CHINA, "%.1f°C", tempTenths / 10.0));
        }

        view.percent = percent;
        view.title = title;
        view.eta = eta;
        view.detail = detail.toString();
        view.invalidate();
    }

    private String formatDuration(long minutes) {
        if (minutes < 1) return "不到 1 分钟";
        if (minutes < 60) return minutes + " 分钟";
        long h = minutes / 60, m = minutes % 60;
        return m == 0 ? h + " 小时" : h + " 小时 " + m + " 分钟";
    }
}
