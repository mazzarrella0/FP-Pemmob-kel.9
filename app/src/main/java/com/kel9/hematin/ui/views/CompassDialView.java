package com.kel9.hematin.ui.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

public class CompassDialView extends View {

    private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint northNeedlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint southNeedlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path needlePath = new Path();

    private float azimuthDegrees = 0f;

    public CompassDialView(Context context) {
        super(context);
        init();
    }

    public CompassDialView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CompassDialView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        circlePaint.setColor(Color.parseColor("#134E4A"));
        circlePaint.setStyle(Paint.Style.FILL);

        borderPaint.setColor(Color.parseColor("#2DD4BF"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(5f);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(28f);
        textPaint.setFakeBoldText(true);
        textPaint.setTextAlign(Paint.Align.CENTER);

        northNeedlePaint.setColor(Color.parseColor("#EF4444"));
        northNeedlePaint.setStyle(Paint.Style.FILL);

        southNeedlePaint.setColor(Color.parseColor("#E2E8F0"));
        southNeedlePaint.setStyle(Paint.Style.FILL);
    }

    public void setAzimuthDegrees(float azimuthDegrees) {
        this.azimuthDegrees = azimuthDegrees;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) - 10f;
        if (radius <= 10f) {
            return;
        }

        canvas.drawCircle(cx, cy, radius, circlePaint);
        canvas.drawCircle(cx, cy, radius, borderPaint);

        // Rotate dial opposite to device azimuth so 'U' points to magnetic North
        canvas.save();
        canvas.rotate(-azimuthDegrees, cx, cy);

        textPaint.setColor(Color.parseColor("#FCA5A5"));
        canvas.drawText("U", cx, cy - radius + 34f, textPaint);
        textPaint.setColor(Color.WHITE);
        canvas.drawText("S", cx, cy + radius - 14f, textPaint);
        canvas.drawText("T", cx + radius - 22f, cy + 10f, textPaint);
        canvas.drawText("B", cx - radius + 22f, cy + 10f, textPaint);

        // North half of needle
        needlePath.reset();
        needlePath.moveTo(cx, cy - radius * 0.58f);
        needlePath.lineTo(cx - 12f, cy);
        needlePath.lineTo(cx + 12f, cy);
        needlePath.close();
        canvas.drawPath(needlePath, northNeedlePaint);

        // South half of needle
        needlePath.reset();
        needlePath.moveTo(cx, cy + radius * 0.58f);
        needlePath.lineTo(cx - 12f, cy);
        needlePath.lineTo(cx + 12f, cy);
        needlePath.close();
        canvas.drawPath(needlePath, southNeedlePaint);

        canvas.restore();
    }
}
