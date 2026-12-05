package com.hex.btoff;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Simple circular progress ring: grey track plus an accent arc. */
public class RingView extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float progress;

    public RingView(Context context) {
        super(context);
        float stroke = 10 * context.getResources().getDisplayMetrics().density;
        for (Paint p : new Paint[]{track, arc}) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(stroke);
            p.setStrokeCap(Paint.Cap.ROUND);
        }
    }

    public void setColors(int trackColor, int arcColor) {
        track.setColor(trackColor);
        arc.setColor(arcColor);
        invalidate();
    }

    public void setProgress(float p) {
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float half = track.getStrokeWidth() / 2f;
        rect.set(half, half, getWidth() - half, getHeight() - half);
        canvas.drawArc(rect, 0, 360, false, track);
        if (progress > 0f) {
            canvas.drawArc(rect, -90, 360f * progress, false, arc);
        }
    }
}
