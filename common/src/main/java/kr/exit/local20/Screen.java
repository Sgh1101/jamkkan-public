package kr.exit.local20;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.StateListAnimator;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

abstract class Screen extends Activity {
    static final int BG = 0xff101b20, WHITE = 0xfff6fbf9;
    static final int BLUE = 0xff3182f6;
    static final int FULL = -1, WRAP = -2;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setDecorFitsSystemWindows(false);
    }

    int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(radius));
        bg.setColor(color);
        return bg;
    }

    /** Shrinks a little while held, and shows a ring for keyboard focus. */
    void pressable(View v, int color, int radius) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x1f808890), shape(color, radius), shape(0xffffffff, radius)));
        StateListDrawable focus = new StateListDrawable();
        GradientDrawable ring = shape(0, radius);
        ring.setStroke(dp(2), 0xff90c2ff);
        focus.addState(new int[] {android.R.attr.state_focused}, ring);
        v.setForeground(focus);
        v.setDefaultFocusHighlightEnabled(false);
        StateListAnimator press = new StateListAnimator();
        press.addState(new int[] {android.R.attr.state_pressed}, scale(.97f));
        press.addState(new int[] {}, scale(1));
        v.setStateListAnimator(press);
    }

    private static Animator scale(float to) {
        return ObjectAnimator.ofPropertyValuesHolder((Object) null, PropertyValuesHolder.ofFloat(View.SCALE_X, to),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, to)).setDuration(120);
    }

    void label(Button b, String label, String tag, int size, int color, boolean bold, View.OnClickListener click) {
        b.setTag(tag);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(size);
        b.setTextColor(color);
        b.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        b.setOnClickListener(click);
    }

    LinearLayout column() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        return v;
    }

    LinearLayout row() {
        LinearLayout v = new LinearLayout(this);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    void add(LinearLayout host, View v, int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(FULL, WRAP);
        p.topMargin = dp(gap);
        host.addView(v, p);
    }

    void centered(LinearLayout host, View v, int width, int height, int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.gravity = Gravity.CENTER_HORIZONTAL;
        p.topMargin = dp(gap);
        host.addView(v, p);
    }

    void share(LinearLayout host, View v, int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, WRAP, 1);
        p.setMarginStart(dp(gap));
        host.addView(v, p);
    }

    TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    ScrollView showScrollable(LinearLayout content, int sides, int top, int bottom) {
        ScrollView root = new ScrollView(this);
        root.setFillViewport(true);
        root.setVerticalScrollBarEnabled(false);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        content.setPadding(dp(sides), dp(top), dp(sides), dp(bottom));
        root.addView(content, FULL, WRAP);
        setContentView(root);
        return root;
    }

    void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
