package com.feasy.fupan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

/** 红绿占比环形图，无第三方依赖。 */
public class DonutView extends View {
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bigText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint smallText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private int up;
    private int down;
    private float stroke;

    public DonutView(Context context) {
        super(context);
        init();
    }

    public DonutView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        stroke = dp(9);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(stroke);
        bigText.setTextAlign(Paint.Align.CENTER);
        bigText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        smallText.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(int up, int down) {
        this.up = up;
        this.down = down;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;
        float r = Math.min(w, h) / 2f - stroke / 2f - dp(1);

        box.set(cx - r, cy - r, cx + r, cy + r);

        arcPaint.setColor(getContext().getColor(R.color.neutral_cell));
        canvas.drawArc(box, 0, 360, false, arcPaint);

        int total = up + down;
        if (total > 0) {
            float sweepUp = 360f * up / total;
            arcPaint.setColor(getContext().getColor(R.color.red));
            canvas.drawArc(box, -90, Math.max(0.6f, sweepUp), false, arcPaint);
            arcPaint.setColor(getContext().getColor(R.color.green));
            canvas.drawArc(box, -90 + sweepUp, Math.max(0.6f, 360 - sweepUp), false, arcPaint);
        }

        bigText.setColor(getContext().getColor(R.color.text));
        bigText.setTextSize(dp(16));
        String pct = total == 0 ? "—" : String.format(Locale.CHINA, "%.0f%%", up * 100.0 / total);
        canvas.drawText(pct, cx, cy + dp(2), bigText);

        smallText.setColor(getContext().getColor(R.color.text_faint));
        smallText.setTextSize(dp(9));
        canvas.drawText("看涨占比", cx, cy + dp(16), smallText);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
