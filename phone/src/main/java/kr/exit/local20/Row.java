package kr.exit.local20;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;

/** One pressable line of a list: label on the left, a short value or an arrow on the right. */
final class Row extends Button {
    private final Paint arrow = new Paint(Paint.ANTI_ALIAS_FLAG), value = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int side, room;
    private String tail;

    Row(Screen host, int sideDp, int arrowColor) {
        super(host, null, 0);
        side = host.dp(sideDp);
        room = host.dp(12);
        arrow.setStyle(Paint.Style.STROKE);
        arrow.setStrokeWidth(host.dp(2));
        arrow.setStrokeCap(Paint.Cap.ROUND);
        arrow.setStrokeJoin(Paint.Join.ROUND);
        arrow.setColor(arrowColor);
        setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        setPadding(side, host.dp(8), side + room * 2, host.dp(8));
    }

    /** Null shows the arrow. */
    void tail(String text, int color, boolean bold) {
        tail = text;
        value.setTextSize(getTextSize());
        value.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        value.setColor(color);
        setPadding(side, getPaddingTop(), side + room + Math.round(value.measureText(text)), getPaddingBottom());
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float middle = getHeight() / 2f, end = getWidth() - side;
        if (tail != null) {
            canvas.drawText(tail, end - value.measureText(tail), middle - (value.ascent() + value.descent()) / 2, value);
            return;
        }
        float half = room * .42f;
        canvas.drawLine(end - half, middle - half, end, middle, arrow);
        canvas.drawLine(end, middle, end - half, middle + half, arrow);
    }
}
