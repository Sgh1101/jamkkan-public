package kr.exit.local20;

import android.app.StatusBarManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public final class Main extends PhoneDesign {
    static final String DEFAULT_NAME = "엄마";
    static final String[] CALLERS = {DEFAULT_NAME, "아빠", "친구", "회사"};
    private static final int SIDE = 20, LONGEST_NAME = 6;
    private final Button[] delays = new Button[Alarm.DELAYS_MS.length], callers = new Button[CALLERS.length];
    private int card, ink, soft, faint, groove, raised, link;
    private EditText name, number;
    private Switch sound;
    private LinearLayout page, timing, permissions;
    private TextView clock, headline, permissionTitle;
    private Row overlay, exact;
    private Button schedule, cancel;
    private Bar bar;
    private boolean ready;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        card = night ? 0xff1e1e24 : 0xffffffff;
        ink = night ? 0xfff5f6f8 : 0xff191f28;
        soft = night ? 0xffa8abb5 : 0xff5a6472;
        faint = night ? 0xff6d6f7b : 0xffb0b8c1;
        groove = night ? 0xff2c2c35 : 0xffe5e8eb;
        raised = night ? 0xff4d4d59 : 0xffffffff;
        link = night ? 0xff6cabff : 0xff1b64da;
        SharedPreferences p = Alarm.prefs(this);
        page = column();
        page.setFocusableInTouchMode(true);
        page.requestFocus();
        page.setPadding(dp(SIDE), dp(16), dp(SIDE), dp(24));

        TextView title = text("탈출콜", 17, soft, true);
        title.setAccessibilityHeading(true);
        add(page, title, 0);
        LinearLayout top = column();
        top.setGravity(Gravity.BOTTOM);
        top.setMinimumHeight(dp(120));
        clock = text("", 64, ink, true);
        clock.setTag("clock");
        clock.setIncludeFontPadding(false);
        clock.setFontFeatureSettings("tnum");
        add(top, clock, 0);
        headline = text("", 26, ink, true);
        headline.setTag("headline");
        headline.setLineSpacing(dp(3), 1);
        add(top, headline, 4);
        bar = new Bar(this, groove, BLUE);
        LinearLayout.LayoutParams thin = new LinearLayout.LayoutParams(FULL, dp(6));
        thin.topMargin = dp(16);
        top.addView(bar, thin);
        add(page, top, 0);

        timing = segments();
        for (int i = 0; i < delays.length; i++) {
            int millis = Alarm.DELAYS_MS[i];
            delays[i] = segment(timing, Alarm.delayLabel(millis), "delay" + millis / 1000, v -> {
                Alarm.prefs(this).edit().putInt("delayMs", millis).apply();
                refresh();
            });
        }
        add(page, timing, 24);

        permissions = group();
        permissionTitle = text("먼저 두 가지를 켜 주세요", 17, ink, true);
        permissionTitle.setPadding(dp(SIDE), dp(12), dp(SIDE), dp(4));
        add(permissions, permissionTitle, 0);
        overlay = line("다른 앱 위에 표시", "overlay", v -> settings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        exact = line("알람 및 리마인더", "exact", v -> {
            if (Build.VERSION.SDK_INT >= 31)
                settings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
        });
        add(permissions, overlay, 0);
        add(permissions, exact, 0);
        add(page, permissions, 16);

        LinearLayout profile = group();
        TextView caption = text("누구한테 올까요?", 17, ink, true);
        caption.setPadding(dp(SIDE), dp(12), dp(SIDE), dp(12));
        caption.setAccessibilityHeading(true);
        add(profile, caption, 0);
        LinearLayout people = segments();
        for (int i = 0; i < callers.length; i++) {
            String who = CALLERS[i];
            callers[i] = segment(people, who, "caller-" + who, v -> pick(who));
        }
        LinearLayout.LayoutParams inset = new LinearLayout.LayoutParams(FULL, WRAP);
        inset.setMargins(dp(16), 0, dp(16), dp(8));
        profile.addView(people, inset);
        name = field("표시할 이름", "name", p.getString("name", DEFAULT_NAME), InputType.TYPE_CLASS_TEXT, 36);
        number = field("전화번호", "number", p.getString("number", ""), InputType.TYPE_CLASS_PHONE, 30);
        number.setHint("안 적어도 돼요");
        labeled(profile, "이름", name);
        labeled(profile, "번호", number);
        sound = new Switch(this);
        sound.setText("벨소리와 진동");
        StateListDrawable track = new StateListDrawable();
        track.addState(new int[] {android.R.attr.state_checked}, pill(BLUE, 50, 30));
        track.addState(new int[] {}, pill(night ? 0xff4d4d59 : 0xffd1d6db, 50, 30));
        sound.setTrackDrawable(track);
        // A layer, because Switch would treat InsetDrawable's margin as optical and cancel it.
        LayerDrawable thumb = new LayerDrawable(new Drawable[] {pill(0xffffffff, 26, 26)});
        thumb.setLayerInset(0, dp(2), dp(2), dp(2), dp(2));
        sound.setThumbDrawable(thumb);
        sound.setSwitchMinWidth(dp(50));
        sound.setShowText(false);
        sound.setSplitTrack(false);
        sound.setTextColor(ink);
        sound.setTextSize(17);
        sound.setMinHeight(dp(56));
        sound.setPadding(dp(SIDE), 0, dp(SIDE), 0);
        sound.setChecked(p.getBoolean("sound", false));
        sound.setTag("sound");
        add(profile, sound, 0);
        add(page, profile, 16);

        LinearLayout more = group();
        add(more, line("지금 바로 울려 보기", "preview", v -> {
            save();
            // Avoid a second ring if the user previews while a request is pending.
            Alarm.arm(this, 0);
            Incoming.start(this);
        }), 0);
        if (Build.VERSION.SDK_INT >= 33)
            add(more, line("알림창에 예약 버튼 넣기", "tile", v ->
                getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this, QuickTile.class),
                        getString(R.string.app_name), Icon.createWithResource(this, R.drawable.receiver), getMainExecutor(), result -> {
                            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) toast("이미 넣어져 있어요");
                            else if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) toast("알림창을 내려 눌러 보세요");
                        })), 0);
        add(page, more, 16);
        TextView note = text("시계에서 누르면 항상 20초 뒤에 울려요. 이름과 번호는 잠금 화면에도 보여요. 실제 전화·문자 발신이나 녹음은 하지 않아요.", 13, soft, false);
        note.setPadding(dp(4), 0, dp(4), 0);
        note.setLineSpacing(dp(3), 1);
        add(page, note, 16);
        name.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { nameChanged(); }
        });

        schedule = bottomButton("schedule", BLUE, 0xffffffff, v -> {
            save();
            String result = Alarm.armChosen(this);
            boolean ok = Protocol.OK.equals(result);
            v.performHapticFeedback(ok ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.REJECT);
            if (!ok) toast("폰 권한 확인".equals(result) ? "위의 두 가지를 먼저 켜 주세요." : result);
            refresh();
        });
        cancel = bottomButton("cancel", night ? 0xff2c2c35 : 0xffdfe3e8, ink, v -> {
            toast(Alarm.arm(this, 0));
            refresh();
        });
        cancel.setText("예약 취소");
        LinearLayout bottom = column();
        bottom.setPadding(dp(SIDE), dp(10), dp(SIDE), dp(14));
        add(bottom, schedule, 0);
        add(bottom, cancel, 0);
        nameChanged();

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(page, FULL, WRAP);
        LinearLayout root = column();
        root.addView(scroll, new LinearLayout.LayoutParams(FULL, 0, 1));
        root.addView(bottom, FULL, WRAP);
        root.setBackgroundColor(getColor(R.color.home_background));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets edge = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(edge.left, edge.top, edge.right, edge.bottom);
            return insets;
        });
        setContentView(root);
        int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        getWindow().getInsetsController().setSystemBarsAppearance(night ? 0 : light, light);
    }

    private LinearLayout group() {
        LinearLayout v = column();
        v.setPadding(0, dp(8), 0, dp(8));
        v.setBackground(shape(card, 20));
        v.setClipToOutline(true);
        return v;
    }

    private Row line(String label, String tag, View.OnClickListener click) {
        Row v = new Row(this, SIDE, faint);
        label(v, label, tag, 17, ink, false, click);
        v.setMinHeight(dp(56));
        pressable(v, 0, 12);
        return v;
    }

    private Button bottomButton(String tag, int color, int textColor, View.OnClickListener click) {
        Button v = new Button(this, null, 0);
        label(v, "", tag, 17, textColor, true, click);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(56));
        pressable(v, color, 16);
        return v;
    }

    private LinearLayout segments() {
        LinearLayout v = row();
        v.setBackground(shape(groove, 13));
        return v;
    }

    private Button segment(LinearLayout host, String label, String tag, View.OnClickListener click) {
        Button v = new Button(this, null, 0);
        label(v, label, tag, 16, soft, false, click);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(48));
        v.setMinWidth(dp(48));
        share(host, v, 0);
        return v;
    }

    private void choose(Button v, boolean selected) {
        if (v.isSelected() == selected && v.getStateDescription() != null) return;
        v.setSelected(selected);
        v.setStateDescription(selected ? "선택됨" : "선택 안 됨");
        v.setTextColor(selected ? ink : soft);
        v.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        pressable(v, 0, 10);
        if (selected) v.setBackground(new InsetDrawable(shape(raised, 10), dp(3)));
        v.setPadding(dp(2), dp(8), dp(2), dp(8));
        v.setElevation(selected ? dp(2) : 0);
    }

    private GradientDrawable pill(int color, int width, int height) {
        GradientDrawable v = shape(color, height / 2);
        v.setSize(dp(width), dp(height));
        return v;
    }

    /** Each quick caller keeps its own number, so switching never shows one person's number under another's name. */
    private void pick(String who) {
        save();
        name.setText(who);
        number.setText(Alarm.prefs(this).getString("number:" + who, ""));
        save();
    }

    private void labeled(LinearLayout host, String label, EditText field) {
        LinearLayout line = row();
        line.setPadding(dp(SIDE), 0, dp(SIDE), 0);
        TextView caption = text(label, 17, ink, false);
        caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        line.addView(caption);
        share(line, field, 16);
        add(host, line, 0);
    }

    private String typedName() {
        String label = name.getText().toString().trim();
        return label.isEmpty() ? DEFAULT_NAME : label;
    }

    private void nameChanged() {
        String label = typedName();
        for (int i = 0; i < callers.length; i++) choose(callers[i], CALLERS[i].equals(label));
        if (Alarm.remaining(this) == 0) sentence(label, Alarm.delayLabel(Alarm.chosenDelay(this)));
    }

    /** "20초 뒤에 / 엄마한테 전화가 와요"; without a delay, the running clock above says when. */
    private void sentence(String who, String delay) {
        if (who.codePointCount(0, who.length()) > LONGEST_NAME)
            who = who.substring(0, who.offsetByCodePoints(0, LONGEST_NAME)).trim() + "…";
        String when = delay == null ? "" : delay + " 뒤";
        String all = (delay == null ? "뒤에 " : when + "에\n") + who + "한테 전화가 와요";
        if (all.contentEquals(headline.getText())) return;
        SpannableString value = new SpannableString(all);
        value.setSpan(new ForegroundColorSpan(link), 0, when.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        headline.setText(value);
        headline.setTextSize(delay == null ? 20 : 26);
    }

    /** Missing permissions block booking, so ask near the top; once granted, move to the end. */
    private void placePermissions(boolean ready) {
        permissionTitle.setVisibility(ready ? View.GONE : View.VISIBLE);
        int target = ready ? page.getChildCount() - 2 : 3;
        if (page.indexOfChild(permissions) == target) return;
        page.removeView(permissions);
        page.addView(permissions, target);
    }

    private EditText field(String hint, String tag, String value, int type, int maxLength) {
        EditText v = new EditText(this);
        v.setTag(tag);
        v.setContentDescription(hint);
        v.setSingleLine(true);
        v.setInputType(type);
        v.setTextColor(ink);
        v.setHintTextColor(soft);
        v.setHighlightColor(0x553182f6);
        v.setBackground(null);
        v.setPadding(0, 0, 0, 0);
        v.setMinHeight(dp(56));
        v.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        v.setTextSize(17);
        v.setFilters(new InputFilter[] { new InputFilter.LengthFilter(maxLength) });
        v.setText(value);
        v.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return v;
    }

    private void settings(String action) {
        try {
            startActivity(new Intent(action, Uri.parse("package:" + getPackageName())));
        } catch (ActivityNotFoundException | SecurityException e) {
            toast("설정의 특별한 앱 접근에서 탈출콜을 선택해 주세요.");
        }
    }

    private void save() {
        String label = typedName();
        String digits = number.getText().toString().trim();
        SharedPreferences.Editor edit = Alarm.prefs(this).edit();
        for (String who : CALLERS) if (who.equals(label)) edit.putString("number:" + who, digits);
        edit.putString("name", label)
                .putString("number", digits)
                .putBoolean("sound", sound.isChecked()).apply();
    }

    private void refresh() {
        page.removeCallbacks(tick);
        long left = Alarm.remaining(this);
        boolean pending = left > 0;
        int chosen = Alarm.chosenDelay(this);
        String label = Alarm.delayLabel(chosen);
        sentence(pending ? Alarm.bookedName(this) : typedName(), pending ? null : label);
        if (pending) {
            long seconds = (left + 999) / 1000;
            clock.setText(seconds < 60 ? seconds + "초" : seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60);
            bar.show(left, Alarm.total(this));
        }
        for (int i = 0; i < delays.length; i++) choose(delays[i], Alarm.DELAYS_MS[i] == chosen);
        schedule.setText(label + " 뒤에 전화 받기");
        for (View v : new View[] {clock, bar, cancel}) v.setVisibility(pending ? View.VISIBLE : View.GONE);
        for (View v : new View[] {timing, schedule}) v.setVisibility(pending ? View.GONE : View.VISIBLE);
        page.postDelayed(tick, pending ? 50 : 1000);
    }

    private final Runnable tick = this::refresh;

    @Override protected void onResume() {
        super.onResume();
        if (Session.active(this)) { Incoming.resume(this); finish(); return; }
        boolean canShow = Settings.canDrawOverlays(this);
        boolean canSchedule = Alarm.exact(this);
        permission(overlay, canShow);
        permission(exact, canSchedule);
        exact.setEnabled(Build.VERSION.SDK_INT >= 31);
        ready = canShow && canSchedule;
        placePermissions(ready);
        refresh();
    }

    private void permission(Row row, boolean granted) {
        row.tail(granted ? "허용됨" : "켜기", granted ? soft : link, !granted);
        row.setStateDescription(granted ? "허용됨" : "권한 필요");
    }

    @Override protected void onPause() {
        page.removeCallbacks(tick);
        save();
        super.onPause();
    }
}
