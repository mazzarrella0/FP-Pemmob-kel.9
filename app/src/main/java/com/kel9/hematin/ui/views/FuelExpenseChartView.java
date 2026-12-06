package com.kel9.hematin.ui.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.kel9.hematin.data.TripRecordEntity;
import com.kel9.hematin.domain.FormatUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class FuelExpenseChartView extends View {

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();

    private final List<TripRecordEntity> items = new ArrayList<>();

    public FuelExpenseChartView(Context context) {
        super(context);
        init();
    }

    public FuelExpenseChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FuelExpenseChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        barPaint.setColor(Color.parseColor("#0F766E"));
        barPaint.setStyle(Paint.Style.FILL);

        axisPaint.setColor(Color.parseColor("#94A3B8"));
        axisPaint.setStrokeWidth(3f);

        labelPaint.setColor(Color.parseColor("#64748B"));
        labelPaint.setTextSize(26f);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(Color.parseColor("#0F766E"));
        valuePaint.setTextSize(24f);
        valuePaint.setFakeBoldText(true);
        valuePaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setTrips(List<TripRecordEntity> trips) {
        items.clear();
        if (trips != null && !trips.isEmpty()) {
            int count = Math.min(7, trips.size());
            List<TripRecordEntity> sub = new ArrayList<>(trips.subList(0, count));
            Collections.reverse(sub); // Urutkan kronologis kiri ke kanan
            items.addAll(sub);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float padLeft = 32f;
        float padRight = 32f;
        float padTop = 44f;
        float padBottom = 56f;

        if (items.isEmpty()) {
            labelPaint.setTextSize(30f);
            canvas.drawText("Belum ada data grafik perjalanan", w / 2f, h / 2f, labelPaint);
            labelPaint.setTextSize(26f);
            return;
        }

        double maxCost = 1000.0;
        for (TripRecordEntity t : items) {
            if (t.estimatedCostRp > maxCost) {
                maxCost = t.estimatedCostRp;
            }
        }

        float chartW = w - padLeft - padRight;
        float chartH = h - padTop - padBottom;
        float baseY = h - padBottom;

        canvas.drawLine(padLeft, baseY, w - padRight, baseY, axisPaint);

        int n = items.size();
        float slotW = chartW / n;
        float barW = Math.min(72f, slotW * 0.56f);

        for (int i = 0; i < n; i++) {
            TripRecordEntity t = items.get(i);
            float ratio = (float) (t.estimatedCostRp / maxCost);
            float barH = Math.max(12f, ratio * (chartH - 18f));
            float cx = padLeft + (i + 0.5f) * slotW;

            barRect.set(cx - barW / 2f, baseY - barH, cx + barW / 2f, baseY);
            canvas.drawRoundRect(barRect, 12f, 12f, barPaint);

            String shortCost = t.estimatedCostRp >= 1000
                    ? String.format(Locale.forLanguageTag("id-ID"), "%.0fk", t.estimatedCostRp / 1000.0)
                    : String.valueOf(Math.round(t.estimatedCostRp));
            canvas.drawText(shortCost, cx, baseY - barH - 10f, valuePaint);
            canvas.drawText(FormatUtils.formatShortDate(t.timestamp), cx, baseY + 34f, labelPaint);
        }
    }
}
