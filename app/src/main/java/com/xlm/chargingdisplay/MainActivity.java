package com.xlm.chargingdisplay;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView status;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(0xFF0B0F1A);

        TextView title = text("充电常驻显示", 26, Color.WHITE, true);
        root.addView(title);
        root.addView(text("插上充电器自动全屏显示 One UI 8 药丸动画、电量、功率和预计充满时间，一直不消失；拔掉自动退出。息屏时插电也会亮屏显示。", 15, 0xFFB8C0CC, false));

        status = text("", 15, 0xFF22D3EE, false);
        root.addView(status);

        root.addView(button("1. 允许悬浮窗（必须，息屏自动亮屏靠它）", v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        }));
        root.addView(button("2. 电池设为无限制（防后台被杀）", v -> {
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            }
        }));
        root.addView(button("3. 允许通知（兜底提醒）", v -> {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        }));
        root.addView(button("预览充电界面", v -> {
            Intent i = new Intent(this, ChargeActivity.class);
            i.putExtra("preview", true);
            startActivity(i);
        }));

        root.addView(text("说明：\n· 三星手机如果没自动弹出，再到 设置→应用程序→充电常驻显示→电池，选「无限制」。\n· 充电界面点一下屏幕可退出本次显示，下次插电还会自动出现。\n· 功率和预计时间读系统真实数据，刚插上几秒内可能显示计算中。", 14, 0xFF8A94A6, false));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        WatchService.start(this, false);
        boolean overlay = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
        PowerManager pm = getSystemService(PowerManager.class);
        boolean batteryOk = pm == null || pm.isIgnoringBatteryOptimizations(getPackageName());
        boolean notifOk = Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        status.setText("悬浮窗：" + (overlay ? "已开 ✓" : "未开 ✗")
                + "　电池无限制：" + (batteryOk ? "已开 ✓" : "未开 ✗")
                + "　通知：" + (notifOk ? "已开 ✓" : "未开 ✗")
                + "\n监听服务：" + (WatchService.running ? "运行中 ✓（通知栏有常驻通知属正常）" : "未运行，重新打开本应用"));
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        t.setLayoutParams(lp);
        t.setLineSpacing(dp(4), 1f);
        return t;
    }

    private Button button(String s, android.view.View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(16);
        b.setGravity(Gravity.CENTER);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        lp.bottomMargin = dp(12);
        b.setLayoutParams(lp);
        return b;
    }
}
