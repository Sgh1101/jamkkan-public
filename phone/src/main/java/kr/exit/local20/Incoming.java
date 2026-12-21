package kr.exit.local20;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** Local simulation only. No dialer, microphone, SMS or routing API is involved. */
public final class Incoming extends PhoneDesign {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Ringtone ringtone;
    private Vibrator vibrator;
    private long expiresAt, connectedAt = -1;
    private boolean speaker, muted, keypad;
    private String digits = "";
    private TextView timer;
    private String callId, name, number, requestId;
    private boolean foreground;
    private android.window.OnBackInvokedCallback modernBack;
    private AlertDialog dialog;

    static void start(Context c) {
        SharedPreferences p=Alarm.prefs(c);
        start(c,p.getString("name",Main.DEFAULT_NAME),p.getString("number",""));
    }

    static void start(Context c,String name,String number) {
        c.startActivity(new Intent(c, Incoming.class).putExtra("name",name).putExtra("number",number).putExtra("requestId",java.util.UUID.randomUUID().toString())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    static void resume(Context c) {
        c.startActivity(new Intent(c, Incoming.class).putExtra("resumeOnly",true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (connectedAt >= 0 || intent.getBooleanExtra("resumeOnly",false)) return;
        // A newer alarm may replace an unanswered ring, never a connected call.
        stopSignals();
        setIntent(intent);
        recreate();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (android.os.Build.VERSION.SDK_INT>=33) {
            modernBack=this::handleBack;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,modernBack);
        }
        expiresAt = SystemClock.elapsedRealtime() + Protocol.RING_MS;
        callId = java.util.UUID.randomUUID().toString();
        requestId=getIntent().getStringExtra("requestId");
        name = getIntent().getStringExtra("name"); number = getIntent().getStringExtra("number");
        if (name == null) name=Alarm.prefs(this).getString("name", Main.DEFAULT_NAME);
        if (number == null) number=Alarm.prefs(this).getString("number", "");
        if (Session.active(this)) {
            SharedPreferences active=Session.prefs(this);
            callId=active.getString("id",callId);
            connectedAt=active.getLong("since",-1);
            name=active.getString("name",name); number=active.getString("number",number);
            speaker=active.getBoolean("speaker",false); muted=active.getBoolean("muted",false);
            if (state!=null && callId.equals(state.getString("id"))) {
                keypad=state.getBoolean("keypad"); digits=state.getString("digits","");
            }
        } else if (getIntent().getBooleanExtra("resumeOnly",false) || (state!=null && state.getLong("since",-1)>=0)) {
            finishAndRemoveTask(); return;
        } else if (state != null && java.util.Objects.equals(requestId,state.getString("requestId"))) {
            expiresAt=state.getLong("expires", expiresAt);
        }
        render();
        if (connectedAt < 0) {
            long left = expiresAt - SystemClock.elapsedRealtime();
            if (left <= 0) { end(); return; }
            handler.postDelayed(this::end, left);
            if (Alarm.prefs(this).getBoolean("sound", false)) ring();
        }
    }

    private void spacer(LinearLayout page) {
        page.addView(new View(this), new LinearLayout.LayoutParams(FULL, 0, 1));
    }

    private void render() {
        if (connectedAt < 0) {
            new Ringing(this, name, number, phone("받기", "accept", true, this::answer),
                    phone("거절", "decline", false, this::end), v -> showMessageInfo()).show();
            return;
        }
        if (!keypad) {
            Connected scene = new Connected(this,name,number,elapsed(),speaker,muted,phone("통화 종료","end",false,this::end));
            timer=scene.timer;
            scene.show();
            return;
        }
        LinearLayout page = column();
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff31575e, 0xff202e42, CALL_INK}));

        TextView simulation = center("탈출콜  ·  모의 전화", 13, WHITE, true);
        simulation.setTag("simulation");
        simulation.setPadding(dp(12), dp(5), dp(12), dp(5));
        simulation.setBackground(surface(0xff233c46, 0xff547780, 22, 1));
        page.addView(simulation, WRAP, WRAP);
        spacer(page);

        TextView phase = center("통화 중", 15, CALL_SECONDARY, false);
        phase.setTag("phase");
        add(page, phase, 6);
        TextView caller = center(name, keypad ? 24 : 36, WHITE, true);
        caller.setMaxLines(2);
        caller.setTag("caller");
        caller.setEllipsize(TextUtils.TruncateAt.END);
        caller.setAccessibilityHeading(true);
        add(page, caller, 1);
        if (!number.isEmpty() && !keypad) {
            TextView detail = center("휴대전화  ·  " + number, 16, CALL_SECONDARY, false);
            detail.setTag("detail");
            add(page, detail, 3);
        }
        timer = center(elapsed(), 22, WHITE, false);
        timer.setTypeface(Typeface.MONOSPACE);
        timer.setTag("timer");
        add(page, timer, 8);
        spacer(page);
        activeControls(page);
        showScrollable(page, 24, 18, 24);
        // Match the insets to the call surface instead of introducing a hard color break.
        ((ScrollView) page.getParent()).setBackgroundColor(CALL_INK);
    }

    private static final class Handset extends Action {
        Handset(Context context) { super(context); }

        @Override public boolean performClick() { return super.performClick(); }

        private float x, y;
        private float dp(int n) { return n * getResources().getDisplayMetrics().density; }
        private boolean inside(MotionEvent event) {
            return event.getX() >= 0 && event.getX() <= getWidth()
                    && event.getY() >= 0 && event.getY() <= getHeight();
        }
        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    x = event.getRawX();
                    y = event.getRawY();
                    setPressed(true);
                    return true;
                case MotionEvent.ACTION_UP:
                    setPressed(false);
                    getParent().requestDisallowInterceptTouchEvent(false);
                    double distance = Math.hypot(event.getRawX() - x, event.getRawY() - y);
                    if ((distance <= dp(12) && inside(event)) ||
                            (y - event.getRawY() > dp(32) && Math.abs(event.getRawX() - x) < dp(64)))
                        performClick();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    setPressed(false);
                    getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
                default:
                    return true;
            }
        }
    }

    private Button phone(String label, String tag, boolean answer, Runnable action) {
        Handset control = configure(new Handset(this), label, tag,
                answer ? Tone.RING_ACCEPT : Tone.RING_END,
                answer ? R.drawable.receiver : R.drawable.ui_end, true, v -> action.run());
        control.setMinHeight(dp(76));
        if (!"end".equals(tag)) control.setTooltipText(label + " · 누르거나 위로 밀기");
        return control;
    }

    private void showMessageInfo() {
        if (dialog != null && dialog.isShowing()) return;
        dialog = new AlertDialog.Builder(this)
                .setTitle("모의 전화 거절")
                .setMessage("모의 전화에서는 메시지를 보내지 않습니다. 전화를 거절할까요?")
                .setNegativeButton("취소", null)
                .setPositiveButton("거절", (d, i) -> end()).show();
        style(dialog.getButton(AlertDialog.BUTTON_NEGATIVE), Tone.QUIET, 0, false);
        style(dialog.getButton(AlertDialog.BUTTON_POSITIVE), Tone.RING_END, 0, false);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setMinHeight(dp(48));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setMinHeight(dp(48));
    }

    private void answer() {
        if (connectedAt >= 0 || isFinishing()) return;
        stopSignals();
        connectedAt = SystemClock.elapsedRealtime();
        Session.begin(this,callId,name,number,connectedAt);
        render();
        if (foreground) tick.run();
    }

    private void activeControls(LinearLayout page) {
        LinearLayout material = column();
        material.setPadding(dp(12), dp(12), dp(12), dp(12));
        material.setBackground(surface(0xff1b2937, 0xff435969, 26, 1));
        if (keypad) addKeypad(material);
        LinearLayout tools = row();
        share(tools, toggle("스피커", "speaker", speaker, R.drawable.ui_speaker, R.drawable.ui_speaker,
                () -> speaker = !speaker), 0);
        share(tools, toggle("음소거", "mute", muted, R.drawable.ui_mic, R.drawable.ui_mic_off,
                () -> muted = !muted), 6);
        Button keys = action("", "keypad", Tone.QUIET, 0, true, v -> {
            boolean hadFocus = v.hasFocus();
            keypad = !keypad;
            render();
            if (hadFocus) {
                View replacement = getWindow().getDecorView().findViewWithTag("keypad");
                if (replacement != null) replacement.requestFocus();
            }
        });
        setToggle(keys, "키패드", keypad, R.drawable.ui_keypad);
        share(tools, keys, 6);
        add(material, tools, keypad ? 8 : 0);
        add(page, material, 12);
        add(page, phone("통화 종료", "end", false, this::end), 16);
    }

    private void addKeypad(LinearLayout panel) {
        LinearLayout display = row();
        display.setBaselineAligned(false);
        TextView line = center(digits, 24, WHITE, false);
        line.setTag("digits");
        line.setMaxLines(1);
        line.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        line.setPadding(dp(12), 0, dp(8), 0);
        line.setMinHeight(dp(48));
        line.setHint("번호 입력");
        line.setHintTextColor(CALL_SECONDARY);
        line.setEllipsize(TextUtils.TruncateAt.START);
        share(display, line, 0);
        Button erase = action("지우기", "erase", Tone.QUIET, R.drawable.ui_erase, false, v -> {
            if (!digits.isEmpty()) digits = digits.substring(0, digits.length() - 1);
            updateDigits(line, (Button) v);
        });
        display.addView(erase, WRAP, WRAP);
        updateDigits(line, erase);
        add(panel, display, 0);

        for (String keys : new String[] {"123", "456", "789", "*0#"}) {
            LinearLayout keyRow = row();
            for (int i = 0; i < keys.length(); i++) {
                String key = keys.substring(i, i + 1);
                Button item = action(key, "key" + key, Tone.NORMAL, 0, false, v -> {
                    if (digits.length() < 18) digits += key;
                    updateDigits(line, erase);
                });
                item.setTextSize(24);
                item.setMinHeight(dp(48));
                if (key.equals("*")) item.setContentDescription("별표");
                if (key.equals("#")) item.setContentDescription("우물 정자");
                share(keyRow, item, i == 0 ? 0 : 8);
            }
            add(panel, keyRow, 6);
        }
    }

    private void updateDigits(TextView line, Button erase) {
        line.setText(digits);
        erase.setEnabled(!digits.isEmpty());
    }

    private Button toggle(String label, String tag, boolean checked, int off, int on, Runnable change) {
        Button button = action("", tag, Tone.QUIET, 0, true, v -> {
            change.run();
            Session.controls(this,callId,speaker,muted);
            boolean selected = "speaker".equals(tag) ? speaker : muted;
            setToggle((Button) v, label, selected, selected ? on : off);
        });
        setToggle(button, label, checked, checked ? on : off);
        return button;
    }

    private void setToggle(Button button, String label, boolean on, int icon) {
        button.setSelected(on);
        button.setContentDescription(label);
        button.setStateDescription(on ? "켜짐" : "꺼짐");
        button.setText(on ? label + " ✓" : label);
        style(button, on ? Tone.SELECTED : Tone.QUIET, icon, true);
    }

    void openKeys() { keypad=true; render(); }
    boolean toggleLocal(String tag) {
        boolean value;
        if ("speaker".equals(tag)) value=speaker=!speaker; else value=muted=!muted;
        Session.controls(this,callId,speaker,muted); return value;
    }
    void explain(String text) { toast(text); }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { handleBack(); }

    private void handleBack() {
        if (connectedAt < 0) { end(); return; }
        if (keypad) { keypad=false; render(); return; }
        dialog=new AlertDialog.Builder(this).setMessage("모의 통화를 끝낼까요?")
            .setNegativeButton("통화 유지",null).setPositiveButton("통화 종료",(d,i)->end()).show();
    }

    private String elapsed() {
        long seconds = Math.max(0, SystemClock.elapsedRealtime() - connectedAt) / 1000;
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!foreground || connectedAt<0 || isFinishing() || timer==null) return;
            timer.setText(elapsed());
            handler.postDelayed(this, 500);
        }
    };

    @SuppressWarnings("deprecation")
    private void ring() {
        int mode = getSystemService(AudioManager.class).getRingerMode();
        if (mode == AudioManager.RINGER_MODE_SILENT) return;
        try {
            if (mode == AudioManager.RINGER_MODE_NORMAL) {
                ringtone = RingtoneManager.getRingtone(this,
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE));
                if (ringtone != null) {
                    ringtone.setLooping(true);
                    ringtone.play();
                }
            }
            vibrator = getSystemService(Vibrator.class);
            if (vibrator != null && vibrator.hasVibrator()) {
                AudioAttributes usage = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build();
                vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 500, 1200}, 0), usage);
            }
        } catch (SecurityException | IllegalStateException unavailable) {
            stopAudio();
        }
    }

    private void stopAudio() {
        if (ringtone != null) { ringtone.stop(); ringtone = null; }
        if (vibrator != null) { vibrator.cancel(); vibrator = null; }
    }

    private void stopSignals() {
        handler.removeCallbacksAndMessages(null);
        stopAudio();
        if (dialog != null) dialog.dismiss();
    }

    private void end() {
        stopSignals();
        Session.end(this,callId);
        if (!isFinishing()) finishAndRemoveTask();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("id",callId);
        out.putString("requestId",requestId);
        out.putLong("expires", expiresAt);
        out.putLong("since", connectedAt);
        out.putBoolean("speaker", speaker);
        out.putBoolean("muted", muted);
        out.putBoolean("keypad", keypad);
        out.putString("digits", digits);
    }

    @Override protected void onStart() {
        super.onStart(); foreground=true;
        if (connectedAt>=0 && !isFinishing()) {
            if (!Session.owns(this,callId)) { finishAndRemoveTask(); return; }
            handler.removeCallbacks(tick); tick.run();
        }
    }
    @Override protected void onStop() {
        super.onStop(); foreground=false;
        handler.removeCallbacks(tick);
        if (connectedAt<0) {
            if (isChangingConfigurations()) stopSignals();
            else end();
        }
    }
    @Override protected void onDestroy() {
        if (android.os.Build.VERSION.SDK_INT>=33 && modernBack!=null) getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(modernBack);
        stopSignals();
        super.onDestroy();
    }
}
