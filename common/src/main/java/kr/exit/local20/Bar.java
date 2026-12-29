package kr.exit.local20;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Thin rounded bar that empties over the waiting time. */
final class Bar extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int track, fill;
    private float left = 1;

    Bar(Screen host, int track, int fill) {
        super(host);
        this.track = track;
        this.fill = fill;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void show(long millis, long total) {
        left = Math.max(0, Math.min(1, millis / (float) total));
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float h = getHeight(), w = getWidth();
        paint.setColor(track);
        canvas.drawRoundRect(0, 0, w, h, h / 2, h / 2, paint);
        paint.setColor(fill);
        canvas.drawRoundRect(0, 0, Math.max(h, w * left), h, h / 2, h / 2, paint);
    }
}
