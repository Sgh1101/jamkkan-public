package kr.exit.local20;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Portrait composition for the simulated call. Real views (not a screenshot)
 * preserve dynamic caller information, gestures, TalkBack and the font scale.
 */
final class Ringing extends ViewGroup {
    private final Incoming host;
    private final LinearLayout status;
    private final TextView caller, number, recent, hint;
    private final Button assist, answer, decline, message;
    private final float density;

    Ringing(Incoming host, String label, String phone, Button accept, Button reject,
            OnClickListener onMessage) {
        super(host);
        this.host = host;
        density = getResources().getDisplayMetrics().density;
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setTag("ringing");

        status = host.row();
        status.setBaselineAligned(false);
        TextView chip = title("탈출콜", 11, true);
        chip.setTextColor(0xff101018);
        chip.setBackground(host.shape(Color.WHITE, 2));
        chip.setPadding(dp(2), 0, dp(2), 0);
        status.addView(chip);
        TextView phase = title("  모의 수신전화", 16, true);
        phase.setTag("phase");
        status.addView(phase);
        status.setContentDescription("탈출콜 · 모의 수신전화");
        status.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        addView(status);

        caller = title(label, 40, true);
        caller.setTag("caller");
        caller.setMaxLines(2);
        caller.setEllipsize(TextUtils.TruncateAt.END);
        caller.setAccessibilityHeading(true);
        caller.setLetterSpacing(-.035f);
        caller.setAutoSizeTextTypeUniformWithConfiguration(21, 40, 1, TypedValue.COMPLEX_UNIT_SP);
        addView(caller);

        number = title("폰  " + phone, 17, false);
        number.setTag("detail");
        number.setMaxLines(1);
        number.setEllipsize(TextUtils.TruncateAt.END);
        number.setTextDirection(TEXT_DIRECTION_LTR);
        if (phone.isEmpty()) number.setVisibility(GONE);
        addView(number);

        // Static example from the simulation, never read from the system's call log.
        recent = title("예시 · 마지막 통화: 어제", 13, true);
        recent.setContentDescription("모의 전화 예시 · 마지막 통화 어제");
        recent.setTag("recent");
        recent.setTextColor(0xefffffff);
        recent.setShadowLayer(dp(2), 0, dp(1), 0x55000000);
        var receiver = host.getDrawable(R.drawable.ring_accept);
        receiver.setBounds(0, 0, dp(15), dp(15));
        recent.setCompoundDrawables(null, receiver, null, null);
        recent.setCompoundDrawablePadding(dp(11));
        addView(recent);

        assist = button("통화 어시스트", "assist", v ->
                host.toast("모의 전화에서는 통화 어시스트를 사용할 수 없어요."));
        assist.setTextSize(16);
        assist.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ring_spark, 0, 0, 0);
        assist.setCompoundDrawablePadding(dp(7));
        assist.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffffff),
                new InsetDrawable(host.shape(0x49ffffff, 60), 0, dp(2), 0, dp(2)), null));
        assist.setPadding(dp(18), dp(5), dp(18), dp(5));
        assist.setContentDescription("통화 어시스트 · 모의 전화 안내");
        addView(assist);

        answer = circle(accept, R.drawable.ring_accept, 0xff0ba75c);
        decline = circle(reject, R.drawable.ring_decline, 0xffd83d34);
        addView(answer);
        addView(decline);

        message = button("메시지 보내기", "message", onMessage);
        message.setTextSize(12);
        message.setContentDescription("메시지 보내기 · 모의 전화 거절 안내, 문자 발송 안 함");
        message.setShadowLayer(dp(2), 0, dp(1), 0x65000000);
        var grip = host.shape(0xfaffffff, 3);
        grip.setBounds(0, 0, dp(72), dp(3));
        message.setCompoundDrawables(null, grip, null, null);
        message.setCompoundDrawablePadding(dp(12));
        message.setPadding(dp(10), dp(3), dp(10), dp(3));
        message.setBackground(new RippleDrawable(ColorStateList.valueOf(0x30ffffff),
                null, host.shape(Color.WHITE, 20)));
        addView(message);

        hint = title("탈출콜 · 모의 전화", 10, false);
        hint.setTag("simulation");
        hint.setMaxLines(1);
        hint.setEllipsize(TextUtils.TruncateAt.END);
        hint.setTextColor(0xd9ffffff);
        hint.setShadowLayer(dp(1), 0, dp(1), 0x85000000);
        addView(hint);
    }

    private int dp(int n) { return Math.round(density * n); }

    private TextView title(String text, int size, boolean bold) {
        TextView t = host.center(text, size, Color.WHITE, bold);
        t.setIncludeFontPadding(false);
        return t;
    }

    private Button button(String label, String tag, OnClickListener click) {
        Button b = new PhoneDesign.Action(host);
        b.setText(label);
        b.setTag(tag);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setMinWidth(dp(48));
        b.setIncludeFontPadding(false);
        b.setOnClickListener(click);
        return b;
    }

    private GradientDrawable disc(int color, boolean focused) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        drawable.setStroke(dp(2), focused ? Color.WHITE : 0x27000000);
        return drawable;
    }

    private Button circle(Button b, int icon, int fill) {
        b.setContentDescription(b.getText());
        b.setText("");
        b.setPadding(0, 0, 0, 0);
        b.setCompoundDrawables(null, null, null, null);
        StateListDrawable face = new StateListDrawable();
        face.addState(new int[]{android.R.attr.state_focused}, disc(fill, true));
        face.addState(new int[]{}, disc(fill, false));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff), face, null));
        b.setForegroundGravity(Gravity.FILL);
        b.setForeground(new InsetDrawable(host.getDrawable(icon), icon == R.drawable.ring_accept ? .246f : .22f));
        return b;
    }

    void show() {
        ScrollView root = new ScrollView(host);
        root.setFillViewport(true);
        root.setVerticalScrollBarEnabled(false);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        root.setBackground(new Backdrop());
        root.addView(this, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        host.setContentView(root);
    }

    private static int limit(int n) { return MeasureSpec.makeMeasureSpec(Math.max(0, n), MeasureSpec.AT_MOST); }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int cap = limit(width - dp(28));
        int unbounded = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        for (View item : new View[]{status, caller, number, recent, assist, message}) {
            if (item.getVisibility() != GONE) item.measure(cap, unbounded);
        }
        int diameter = Math.max(dp(56), Math.min(dp(84), Math.round(width * .195f)));
        int exact = MeasureSpec.makeMeasureSpec(diameter, MeasureSpec.EXACTLY);
        answer.measure(exact, exact);
        decline.measure(exact, exact);
        int side = (width - message.getMeasuredWidth()) / 2 - dp(12);
        hint.measure(limit(Math.max(dp(75), side)), unbounded);
        int height = dp(14 + 16 + 4 + 28 + 20 + 16 + 22 + 6) + status.getMeasuredHeight()
                + caller.getMeasuredHeight() + number.getMeasuredHeight() + recent.getMeasuredHeight()
                + assist.getMeasuredHeight() + diameter + message.getMeasuredHeight();
        if (hint.getMeasuredWidth() > side) height += hint.getMeasuredHeight();
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec));
    }

    private void place(View view, float centerX, int top) {
        int x = Math.round(centerX - view.getMeasuredWidth() * .5f);
        view.layout(x, top, x + view.getMeasuredWidth(), top + view.getMeasuredHeight());
    }

    private static int half(View v) { return v.getMeasuredHeight() / 2; }

    // Anchor the two ends. Compress only the empty spaces on compact screens;
    // when larger fonts need more room the parent ScrollView can scroll.
    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int h = b - t, w = r - l;
        float mid = w * .5f;
        boolean extra = hint.getMeasuredWidth() > (w - message.getMeasuredWidth()) / 2 - dp(12);
        int bottom = h - (extra ? hint.getMeasuredHeight() : 0);
        place(hint, dp(7) + hint.getMeasuredWidth() * .5f, h - dp(5) - hint.getMeasuredHeight());
        place(message, mid, bottom - dp(4) - message.getMeasuredHeight());
        int pickY = Math.min(message.getTop() - dp(18) - answer.getMeasuredHeight(),
                Math.round(h * .843f) - half(answer));
        int assistY = Math.min(pickY - dp(14) - assist.getMeasuredHeight(), Math.round(h * .724f) - half(assist));
        int infoY = Math.min(assistY - dp(18) - recent.getMeasuredHeight(), Math.round(h * .55f) - half(recent));

        place(status, mid, Math.max(dp(10), Math.round(h * .0385f) - half(status)));
        int cap = infoY - dp(18) - number.getMeasuredHeight() - caller.getMeasuredHeight() - dp(4);
        int nameY = Math.max(status.getBottom() + dp(10), Math.min(cap, Math.round(h * .115f) - half(caller)));
        place(caller, mid, nameY);
        int end = caller.getBottom();
        if (number.getVisibility() != GONE) {
            int y = Math.max(end - dp(3), Math.round(h * .163f) - half(number));
            place(number, mid, y);
            end = number.getBottom();
        }

        place(recent, mid, Math.max(end + dp(16), infoY));
        place(assist, mid, Math.max(recent.getBottom() + dp(14), assistY));
        int row = Math.max(assist.getBottom() + dp(12), pickY);
        float offset = Math.min(dp(152), w * .28f);
        place(answer, mid - offset, row);
        place(decline, mid + offset, row);
    }

    /** Small hand-authored colour mesh, stretched behind the interactive views. */
    static final class Backdrop extends android.graphics.drawable.Drawable {
        private final Bitmap palette = Bitmap.createBitmap(new int[] {
                0xff0d0e16,0xff0c0c12,0xff0b0a0f,0xff0e0b18,0xff130e21,
                0xff101017,0xff101017,0xff130f1b,0xff1d1127,0xff27152a,
                0xff181923,0xff191826,0xff25182b,0xff381d31,0xff452133,
                0xff262943,0xff2c2e50,0xff402942,0xff593040,0xff683741,
                0xff3d4571,0xff3e4975,0xff484064,0xff6f494f,0xff884f44,
                0xff545c81,0xff56618c,0xff5c5774,0xff796165,0xff96725b,
                0xff686b7c,0xff6c748f,0xff6b748e,0xff7d7479,0xff9b836b,
                0xff777482,0xff797988,0xff767c8e,0xff838181,0xff968670,
                0xff7a7986,0xff7b7c8c,0xff7b7d8b,0xff898384,0xff998777,
                0xff7a7c90,0xff7b7f91,0xff7e808e,0xff8a858a,0xff958880,
                0xff7b8195,0xff7e8495,0xff848593,0xff8d8890,0xff938989
        }, 5, 11, Bitmap.Config.ARGB_8888);
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        private final RectF area = new RectF();

        @Override public void draw(Canvas c) {
            area.set(getBounds());
            area.inset(-area.width() / 8, -area.height() / 20);
            c.drawBitmap(palette, null, area, paint);
        }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(android.graphics.ColorFilter filter) {
            paint.setColorFilter(filter);
            invalidateSelf();
        }
        @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }
}
