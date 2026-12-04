package com.app.bloggernewsapp400.activity;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Branded, animated startup-stage indicator using the app's orange palette. */
public class SplashProgressView extends View {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();
    private float progress = 0f;

    public SplashProgressView(Context context) { super(context); init(); }
    public SplashProgressView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public SplashProgressView(Context context, AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(); }

    private void init() {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(dp(4));
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(0xFFFDEEE8);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(dp(4));
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(0xFFF36B35);

        textPaint.setColor(0xFFD55F32);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(dp(15));
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
    }

    public void setProgress(int value) {
        float target = Math.max(0, Math.min(100, value));
        ValueAnimator animator = ValueAnimator.ofFloat(progress, target);
        animator.setDuration(420);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float stroke = dp(4);
        float inset = stroke / 2f + dp(1);
        arcBounds.set(inset, inset, getWidth() - inset, getHeight() - inset);
        canvas.drawArc(arcBounds, -90, 360, false, trackPaint);
        canvas.drawArc(arcBounds, -90, 3.6f * progress, false, progressPaint);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = getHeight() / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(Math.round(progress) + "%", getWidth() / 2f, baseline, textPaint);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
