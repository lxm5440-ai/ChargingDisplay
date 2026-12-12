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

/** One UI 8 原生感：深蓝径向光晕 + 中央细圆环电量 + 底部渐变药丸。 */
public class ChargeView extends View {
    int percent = 0;
    String title = "充电中";
    String eta = "";
    String detail = "";
    private float phase = 0f;
    private float shown = -1f; // 平滑显示的电量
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

        // 背景：深蓝径向渐变，呼应深蓝桌面
        float bgR = Math.max(w, h) * 0.85f;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, h * 0.34f, bgR,
                new int[]{0xFF14264A, 0xFF0A1428, 0xFF050A16},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, p);

        // 中央柔和光晕（呼吸）
        float breathe = 0.5f + 0.5f * (float) Math.sin(phase * Math.PI * 2);
        float glowR = dp(150) + breathe * dp(14);
        p.setShader(new RadialGradient(cx, h * 0.36f, glowR,
                new int[]{0x403B82F6, 0x1A8B5CF6, 0x00000000},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, h * 0.36f, glowR, p);
        p.setShader(null);

        // 中央细圆环进度
        float ringR = dp(96);
        float ringCy = h * 0.36f;
        RectF ring = new RectF(cx - ringR, ringCy - ringR, cx + ringR, ringCy + ringR);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(dp(5));
        p.setColor(0x26FFFFFF);
        canvas.drawArc(ring, 0, 360, false, p);
        p.setShader(new LinearGradient(cx - ringR, ringCy - ringR, cx + ringR, ringCy + ringR,
                new int[]{0xFF8B5CF6, 0xFF3B82F6, 0xFF22D3EE},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawArc(ring, -90, 360f * shown / 100f, false, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);

        // 环内：矢量闪电 + 电量（只出现一次）
        bolt(canvas, cx, ringCy - dp(38), dp(30), 0xFF7DD3FC);
        p.setColor(Color.WHITE);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true);
        p.setTextSize(dp(54));
        canvas.drawText(Math.round(shown) + "%", cx, ringCy + dp(34), p);
        p.setFakeBoldText(false);

        // 环下信息层级
        p.setTextSize(dp(19));
        p.setFakeBoldText(true);
        canvas.drawText(title, cx, ringCy + ringR + dp(46), p);
        p.setFakeBoldText(false);
        p.setColor(0xFF9FB0C7);
        p.setTextSize(dp(15));
        String sub = eta.isEmpty() ? detail : (detail.isEmpty() ? eta : eta + "  ·  " + detail);
        if (!sub.isEmpty()) canvas.drawText(sub, cx, ringCy + ringR + dp(74), p);

        // 底部药丸（One UI 8 核心元素，无重复文字）
        float pillW = Math.min(w - dp(64), dp(340));
        float pillH = dp(52);
        float pillBottom = h - dp(84);
        float pillTop = pillBottom - pillH;
        float pillLeft = cx - pillW / 2f;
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
        // 流动高光（柔和窄带）
        float hx = pillLeft + phase * (fillW + dp(120)) - dp(60);
        p.setShader(new LinearGradient(hx - dp(50), 0, hx + dp(50), 0,
                new int[]{0x00FFFFFF, 0x38FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(pill, pillH / 2f, pillH / 2f, p);
        canvas.restore();
        p.setShader(null);
        // 药丸内小闪电（矢量，靠左）
        bolt(canvas, pillLeft + dp(28), pillTop + pillH / 2f, dp(22), 0xFFFFFFFF);

        // 底部提示弱化
        p.setColor(0xFF4E5D75);
        p.setTextSize(dp(11));
        canvas.drawText("点屏幕退出 · 拔掉充电器自动退出", cx, h - dp(34), p);
    }
}
