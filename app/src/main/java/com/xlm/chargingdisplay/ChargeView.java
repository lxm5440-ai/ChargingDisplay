package com.xlm.chargingdisplay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** One UI 8 原生感：深蓝光晕 + 底部长条药丸（闪电+电量），无中央圆环。 */
public class ChargeView extends View {
    int percent = 0;
    String title = "充电中";
    String eta = "";
    String detail = "";
    private float phase = 0f;
    private float shown = -1f;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ChargeView(Context c) {
        super(c);
    }

    void tick() {
        phase += 0.012f;
        if (phase > 1f) phase -= 1f;
        invalidate();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private void bolt(Canvas canvas, float cx, float cy, float s, int color) {
        Path path = new Path();
        path.moveTo(cx + 0.12f * s, cy - 0.5f * s);
        path.lineTo(cx - 0.28f * s, cy + 0.08f * s);
        path.lineTo(cx - 0.02f * s, cy + 0.08f * s);
        path.lineTo(cx - 0.12f * s, cy + 0.5f * s);
        path.lineTo(cx + 0.28f * s, cy - 0.08f * s);
        path.lineTo(cx + 0.02f * s, cy - 0.08f * s);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(color);
        canvas.drawPath(path, p);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        float cx = w / 2f;
        if (shown < 0) shown = percent;
        shown += (percent - shown) * 0.08f;
        if (Math.abs(percent - shown) < 0.05f) shown = percent;

        // 背景深蓝渐变
        float bgR = Math.max(w, h) * 0.9f;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, h * 0.62f, bgR,
                new int[]{0xFF14264A, 0xFF0A1428, 0xFF050A16},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, p);

        // 下半部柔和呼吸光晕，衬托药丸，上方自然留白
        float breathe = 0.5f + 0.5f * (float) Math.sin(phase * Math.PI * 2);
        float glowR = dp(190) + breathe * dp(16);
        p.setShader(new RadialGradient(cx, h * 0.66f, glowR,
                new int[]{0x333B82F6, 0x148B5CF6, 0x00000000},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, h * 0.66f, glowR, p);
        p.setShader(null);

        // 信息 + 药丸整体放下半部
        float pillW = Math.min(w - dp(56), dp(360));
        float pillH = dp(56);
        float pillTop = h * 0.68f;
        float pillBottom = pillTop + pillH;
        float pillLeft = cx - pillW / 2f;

        // 药丸上方信息，左对齐药丸边缘（One UI 原生排版）
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(Color.WHITE);
        p.setFakeBoldText(true);
        p.setTextSize(dp(20));
        canvas.drawText(title, pillLeft + dp(4), pillTop - dp(40), p);
        p.setFakeBoldText(false);
        p.setColor(0xFF9FB0C7);
        p.setTextSize(dp(15));
        String sub = eta.isEmpty() ? detail : (detail.isEmpty() ? eta : eta + "  ·  " + detail);
        if (!sub.isEmpty()) canvas.drawText(sub, pillLeft + dp(4), pillTop - dp(14), p);

        // 长条药丸
        RectF pill = new RectF(pillLeft, pillTop, pillLeft + pillW, pillBottom);
        p.setColor(0x2EFFFFFF);
        canvas.drawRoundRect(pill, pillH / 2f, pillH / 2f, p);

        float fillW = Math.max(pillH, pillW * shown / 100f);
        canvas.save();
        canvas.clipRect(pillLeft, pillTop, pillLeft + fillW, pillBottom);
        p.setShader(new LinearGradient(pillLeft, 0, pillLeft + pillW, 0,
                new int[]{0xFF8B5CF6, 0xFF6366F1, 0xFF3B82F6, 0xFF22D3EE},
                new float[]{0f, 0.35f, 0.7f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(pill, pillH / 2f, pillH / 2f, p);
        float hx = pillLeft + phase * (fillW + dp(120)) - dp(60);
        p.setShader(new LinearGradient(hx - dp(50), 0, hx + dp(50), 0,
                new int[]{0x00FFFFFF, 0x38FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(pill, pillH / 2f, pillH / 2f, p);
        canvas.restore();
        p.setShader(null);

        // 药丸内闪电 + 电量%，居中
        String pct = Math.round(shown) + "%";
        p.setColor(Color.WHITE);
        p.setFakeBoldText(true);
        p.setTextSize(dp(22));
        float textW = p.measureText(pct);
        float groupW = dp(20) + dp(8) + textW;
        bolt(canvas, cx - groupW / 2f + dp(10), pillTop + pillH / 2f, dp(24), 0xFFFFFFFF);
        p.setTextAlign(Paint.Align.LEFT);
        Paint.FontMetrics fm = p.getFontMetrics();
        float baseline = pillTop + pillH / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(pct, cx - groupW / 2f + dp(28), baseline, p);
        p.setFakeBoldText(false);

        // 底部提示弱化
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xFF4E5D75);
        p.setTextSize(dp(11));
        canvas.drawText("点屏幕退出 · 拔掉充电器自动退出", cx, h - dp(34), p);
    }
}
