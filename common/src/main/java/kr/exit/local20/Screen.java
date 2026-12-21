package kr.exit.local20;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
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
    static final int BG = 0xff101b20, CARD = 0xff1b2c32, CONTROL = 0xff2a4046;
    static final int WHITE = 0xfff6fbf9, MUTED = 0xffb4c9ca, MINT = 0xff70e7bf;
    static final int WARM = 0xffffd89b, CORAL = 0xffff7174;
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

    void tint(View v, int color) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x35ffffff), shape(color, 32), null));
        if (v instanceof TextView)
            ((TextView) v).setTextColor(color == MINT || color == WARM ? BG : WHITE);
    }

    Button button(String title, String tag, int color, View.OnClickListener click) {
        Button button = new Button(this, null, 0);
        button.setGravity(Gravity.CENTER);
        button.setAllCaps(false);
        button.setText(title);
        button.setTag(tag);
        button.setMinHeight(dp(52));
        button.setPadding(dp(8), dp(6), dp(8), dp(6));
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        tint(button, color);
        button.setOnClickListener(click);
        return button;
    }

    void showScrollable(LinearLayout content, int sides, int top, int bottom) {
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
    }

    void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
