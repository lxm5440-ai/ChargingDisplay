package com.xlm.chargingdisplay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** One UI 8 风格：底部渐变药丸 + 上方充电信息，纯黑底。 */
public class ChargeView extends View {
    int percent = 0;
    String title = "充电中";
    String eta = "";
    String detail = "";
    private float phase = 0f;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ChargeView(Context c) {
        super(c);
        setBackgroundColor(Color.BLACK);
    }

    void tick() {
        phase += 0.04f;
        if (phase > 1f) phase -= 1f;
        invalidate();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        float cx = w / 2f;

        // 中央柔和光晕 + 闪电
        float glowR = dp(110) + (float) Math.sin(phase * Math.PI * 2) * dp(6);
        p.setShader(new android.graphics.RadialGradient(cx, h * 0.38f, glowR,
                new int[]{0x3322D3EE, 0x118B5CF6, 0x00000000},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, h * 0.38f, glowR, p);
        p.setShader(null);

        p.setColor(0xFFFFE45C);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(dp(54));
        canvas.drawText("⚡", cx, h * 0.38f + dp(18), p);

        // 大电量
        p.setColor(Color.WHITE);
        p.setFakeBoldText(true);
        p.setTextSize(dp(76));
        canvas.drawText(percent + "%", cx, h * 0.38f + dp(120), p);
        p.setFakeBoldText(false);

        // 药丸上方信息（One UI 8 位置：靠下）
        float pillW = Math.min(w - dp(72), dp(340));
        float pillH = dp(56);
        float pillBottom = h - dp(88);
        float pillTop = pillBottom - pillH;
        float pillLeft = cx - pillW / 2f;

        p.setColor(Color.WHITE);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(dp(17));
        p.setFakeBoldText(true);
        canvas.drawText(title, pillLeft + dp(4), pillTop - dp(38), p);
        p.setFakeBoldText(false);
        p.setColor(0xFFB8C0CC);
        p.setTextSize(dp(15));
        String sub = eta.isEmpty() ? detail : (detail.isEmpty() ? eta : eta + " · " + detail);
        canvas.drawText(sub, pillLeft + dp(4), pillTop - dp(14), p);

        // 药丸底槽
        RectF pill = new RectF(pillLeft, pillTop, pillLeft + pillW, pillBottom);
        p.setColor(0xFF1C2230);
        canvas.drawRoundRect(pill, pillH / 2f, pillH / 2f, p);

        // 药丸填充（按电量，紫→青渐变，带流动高光）
        float fillW = Math.max(pillH, pillW * percent / 100f);
        float shift = phase * pillW;
        p.setShader(new LinearGradient(pillLeft - pillW + shift, 0, pillLeft + shift, 0,
                new int[]{0xFF8B5CF6, 0xFF3B82F6, 0xFF22D3EE, 0xFF8B5CF6},
                new float[]{0f, 0.4f, 0.75f, 1f}, Shader.TileMode.CLAMP));
        canvas.save();
        canvas.clipRect(pillLeft, pillTop, pillLeft + fillW, pillBottom);
        canvas.drawRoundRect(pill, pillH / 2f, pillH / 2f, p);
        canvas.restore();
        p.setShader(null);

        // 药丸内文字
        p.setColor(Color.WHITE);
        p.setFakeBoldText(true);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(dp(24));
        canvas.drawText("⚡ " + percent + "%", cx, pillTop + pillH / 2f + dp(9), p);
        p.setFakeBoldText(false);

        // 底部小提示
        p.setColor(0xFF5B6472);
        p.setTextSize(dp(12));
        canvas.drawText("点屏幕退出本次显示 · 拔掉充电器自动退出", cx, h - dp(36), p);
    }
}
