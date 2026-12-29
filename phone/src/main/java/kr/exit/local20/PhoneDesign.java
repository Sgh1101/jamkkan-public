package kr.exit.local20;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.Layout;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.DrawableRes;

/** Phone-only design tokens; each action keeps its native Button role and font scaling. */
abstract class PhoneDesign extends Screen {
    static final int CALL_INK = 0xff141d2b;
    static final int CALL_SECONDARY = 0xffccdae7;

    enum Tone {
        PRIMARY(0xff86edce, 0xff102821, 0xffa8f6df),
        NORMAL(0xff283d45, WHITE, 0xff465d67),
        QUIET(0xff20313b, WHITE, 0xff354c5c),
        SELECTED(0xffd5f3ff, 0xff172f39, 0xffe5faff),
        RING_ACCEPT(0xff7bf0b4, 0xff123328, 0xffa6f1cb),
        RING_END(0xffff9c9d, 0xff431719, 0xffffbab6);

        final int fill, fg, border;

        Tone(int fill, int fg, int border) {
            this.fill = fill;
            this.fg = fg;
            this.border = border;
        }
    }

    static class Action extends Button {
        /** Keep icon and label side by side in the middle instead of pinning the icon to the edge. */
        boolean packed;
        Action(Context context) { super(context, null, 0); }

        @Override protected void onDraw(Canvas canvas) {
            Layout lines = getLayout();
            if (packed && lines != null && getCompoundDrawablesRelative()[0] != null) {
                float widest = 0;
                for (int i = 0; i < lines.getLineCount(); i++) widest = Math.max(widest, lines.getLineWidth(i));
                float spare = getWidth() - getCompoundPaddingStart() - getCompoundPaddingEnd() - widest;
                if (spare > 0) canvas.translate(getLayoutDirection() == LAYOUT_DIRECTION_RTL ? -spare / 2 : spare / 2, 0);
            }
            super.onDraw(canvas);
        }
    }

    Button action(String label, String tag, Tone tone, @DrawableRes int icon,
                  boolean stacked, View.OnClickListener click) {
        Action button = configure(new Action(this), label, tag, tone, icon, stacked, click);
        if (!stacked && icon != 0) {
            button.packed = true;
            button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        }
        return button;
    }

    <T extends Button> T configure(T button, String label, String tag, Tone tone,
                                    @DrawableRes int icon, boolean stacked, View.OnClickListener click) {
        button.setTag(tag);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextSize(15);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setMinHeight(dp(stacked ? 68 : 52));
        button.setMinimumHeight(dp(48));
        button.setMinWidth(dp(48));
        button.setMinimumWidth(dp(48));
        button.setPadding(dp(8), dp(8), dp(8), dp(8));
        button.setOnClickListener(click);
        style(button, tone, icon, stacked);
        return button;
    }

    void style(Button button, Tone tone, @DrawableRes int icon, boolean stacked) {
        int radius = stacked ? 24 : 28;
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{-android.R.attr.state_enabled}, surface(0xff202b33, 0xff3b4b54, radius, 1));
        boolean lightText = tone == Tone.NORMAL || tone == Tone.QUIET;
        int focus = lightText ? 0xffffd89b : tone.fg;
        background.addState(new int[]{android.R.attr.state_focused}, surface(tone.fill, focus, radius, 3));
        background.addState(new int[]{}, surface(tone.fill, tone.border, radius, 1));
        int ripple = lightText ? 0x38ffffff : 0x380a2420;
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), background, null));
        ColorStateList labels = new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[]{}},
                new int[]{0xffa9bcc5, tone.fg});
        button.setTextColor(labels);
        button.setCompoundDrawableTintList(labels);
        Drawable symbol = icon == 0 ? null : getDrawable(icon).mutate();
        if (symbol != null) {
            int size = dp(stacked ? 24 : 19);
            symbol.setBounds(0, 0, size, size);
            symbol.setTintList(labels);
        }
        button.setCompoundDrawablePadding(dp(stacked ? 3 : 7));
        button.setCompoundDrawablesRelative(stacked ? null : symbol, stacked ? symbol : null, null, null);
    }

    GradientDrawable surface(int fill, int border, int radius, int stroke) {
        GradientDrawable surface = shape(fill, radius);
        surface.setStroke(dp(stroke), border);
        return surface;
    }

    TextView center(String label, int size, int color, boolean bold) {
        TextView view = text(label, size, color, bold);
        view.setGravity(Gravity.CENTER);
        return view;
    }
}
