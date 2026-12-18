package com.tvsleeptimer.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;

public class CountdownRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();

    private float progress = 0f; // 0..1
    private boolean warningMode = false;
    private boolean active = false;

    private SweepGradient normalGradient;
    private SweepGradient warningGradient;

    public CountdownRingView(Context context) {
        super(context);
        init();
    }

    public CountdownRingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CountdownRingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        float strokePx = 10f * density;

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokePx);
        trackPaint.setColor(Color.parseColor("#1D2B44"));

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeWidth(strokePx * 1.9f);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        glowPaint.setColor(Color.parseColor("#2438BDF8"));

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokePx);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setState(boolean active, float progress, boolean warningMode) {
        float clamped = Math.max(0f, Math.min(1f, progress));
        if (this.active == active && Math.abs(this.progress - clamped) < 0.0005f && this.warningMode == warningMode) {
            return;
        }
        this.active = active;
        this.progress = clamped;
        this.warningMode = warningMode;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float pad = glowPaint.getStrokeWidth() / 2f + 4f;
        float size = Math.min(w, h);
        float left = (w - size) / 2f + pad;
        float top = (h - size) / 2f + pad;
        float right = (w + size) / 2f - pad;
        float bottom = (h + size) / 2f - pad;
        arcBounds.set(left, top, right, bottom);

        float cx = w / 2f;
        float cy = h / 2f;
        normalGradient = new SweepGradient(
                cx, cy,
                new int[]{
                        Color.parseColor("#38BDF8"),
                        Color.parseColor("#818CF8"),
                        Color.parseColor("#22D3EE"),
                        Color.parseColor("#38BDF8")
                },
                null
        );
        warningGradient = new SweepGradient(
                cx, cy,
                new int[]{
                        Color.parseColor("#F59E0B"),
                        Color.parseColor("#F43F5E"),
                        Color.parseColor("#FB7185"),
                        Color.parseColor("#F59E0B")
                },
                null
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawOval(arcBounds, trackPaint);

        if (!active || progress <= 0f) {
            return;
        }

        float sweepAngle = 360f * progress;
        canvas.save();
        canvas.rotate(-90f, getWidth() / 2f, getHeight() / 2f);

        glowPaint.setColor(Color.parseColor(warningMode ? "#30F43F5E" : "#2638BDF8"));
        progressPaint.setShader(warningMode ? warningGradient : normalGradient);

        canvas.drawArc(arcBounds, 0f, sweepAngle, false, glowPaint);
        canvas.drawArc(arcBounds, 0f, sweepAngle, false, progressPaint);
        canvas.restore();
    }
}
