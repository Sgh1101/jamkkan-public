package kr.exit.local20;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

public final class Main extends PhoneDesign {
    static final String DEFAULT_NAME = "엄마";
    private EditText name, number;
    private Switch sound;
    private TextView headline;
    private Button overlay, exact, schedule, cancel;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences p = Alarm.prefs(this);
        LinearLayout page = column();
        page.setFocusableInTouchMode(true);
        page.requestFocus();
        add(page, text("탈출콜", 34, WHITE, true), 0);
        add(page, text("워치에서 누르면 20초 뒤에 모의 전화가 와요.", 15, MUTED, false), 2);
        headline = text("", 19, MINT, true);
        headline.setTag("status");
        add(page, headline, 24);

        LinearLayout profile = column();
        profile.setPadding(dp(18), dp(16), dp(18), dp(14));
        profile.setBackground(surface(CARD, 0xff39535b, 24, 1));
        add(profile, text("수신 화면", 14, MINT, true), 0);
        name = field("표시할 이름", "name", p.getString("name", DEFAULT_NAME), InputType.TYPE_CLASS_TEXT, 36);
        number = field("전화번호 (선택)", "number", p.getString("number", ""), InputType.TYPE_CLASS_PHONE, 30);
        add(profile, name, 6);
        add(profile, number, 2);
        LinearLayout options = row();
        sound = new Switch(this);
        sound.setText("벨소리와 진동");
        sound.setSwitchPadding(dp(7));
        sound.setThumbTintList(ColorStateList.valueOf(WHITE));
        sound.setTrackTintList(new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_checked}, new int[] {}},
                new int[] {0xff27815e, 0xff516978}));
        sound.setTextColor(WHITE);
        sound.setTextSize(15);
        sound.setMinHeight(dp(48));
        sound.setChecked(p.getBoolean("sound", false));
        sound.setTag("sound");
        share(options, sound, 0);
        Button save = action("저장", "save", Tone.NORMAL, R.drawable.ui_check, false, v -> {
            save();
            toast("저장했어요");
        });
        save.setMinWidth(dp(78));
        options.addView(save);
        add(profile, options, 10);
        add(page, profile, 12);

        add(page, action("지금 미리보기", "preview", Tone.PRIMARY, R.drawable.ui_eye, false, v -> {
            save();
            // Avoid a second ring if the user previews while a request is pending.
            Alarm.arm(this, 0);
            Incoming.start(this);
        }), 18);
        LinearLayout actions = row();
        schedule = action("20초 뒤 테스트", "schedule", Tone.NORMAL, R.drawable.ui_clock, false, v -> {
            save();
            String result = Alarm.arm(this, System.currentTimeMillis());
            toast("폰 권한 확인".equals(result) ? "아래 예약 권한 두 가지를 확인해 주세요." : result);
            refresh();
        });
        cancel = action("예약 취소", "cancel", Tone.QUIET, R.drawable.ui_cancel, false, v -> {
            toast(Alarm.arm(this, 0));
            refresh();
        });
        share(actions, schedule, 0);
        share(actions, cancel, 8);
        add(page, actions, 10);
        add(page, text("예약에 필요한 권한", 17, WHITE, true), 24);
        add(page, text("다른 앱을 쓰거나 화면이 꺼져 있을 때도 예약한 시각에 수신 화면을 띄우려면 두 권한이 필요해요.", 14, MUTED, false), 6);
        overlay = action("다른 앱 위에 표시", "overlay", Tone.QUIET, R.drawable.ui_layers, false, v -> settings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        exact = action("알람 및 리마인더", "exact", Tone.QUIET, R.drawable.ui_clock, false, v -> {
            if (android.os.Build.VERSION.SDK_INT >= 31)
                settings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
        });
        overlay.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        exact.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        add(page, overlay, 12);
        add(page, exact, 8);
        add(page, text("이름과 번호는 잠금 화면에도 보여요. 실제 전화·문자 발신이나 녹음은 하지 않아요.", 13, MUTED, false), 18);
        showScrollable(page, 22, 22, 26);
    }

    private EditText field(String hint, String tag, String value, int type, int maxLength) {
        EditText v = new EditText(this);
        v.setHint(hint);
        v.setTag(tag);
        v.setContentDescription(hint);
        v.setSingleLine(true);
        v.setInputType(type);
        v.setTextColor(WHITE);
        v.setHintTextColor(MUTED);
        v.setMinHeight(dp(50));
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setTextSize(18);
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
        String label = name.getText().toString().trim();
        Alarm.prefs(this).edit()
                .putString("name", label.isEmpty() ? DEFAULT_NAME : label)
                .putString("number", number.getText().toString().trim())
                .putBoolean("sound", sound.isChecked()).apply();
    }

    private void refresh() {
        headline.removeCallbacks(tick);
        long seconds = (Alarm.remaining(this) + 999) / 1000;
        boolean pending = seconds > 0;
        headline.setText(pending ? seconds + "초 뒤 전화가 와요" : "미리보기 · 예약");
        schedule.setText(pending ? "20초로 다시 예약" : "20초 뒤 테스트");
        cancel.setEnabled(pending);
        cancel.setStateDescription(pending ? null : "취소할 예약 없음");
        headline.postDelayed(tick, pending ? 200 : 1000);
    }

    private final Runnable tick = this::refresh;

    @Override protected void onResume() {
        super.onResume();
        if (Session.active(this)) { Incoming.resume(this); finish(); return; }
        boolean canShow = Settings.canDrawOverlays(this);
        boolean canSchedule = Alarm.exact(this);
        permission(overlay, "다른 앱 위에 표시", canShow, R.drawable.ui_layers);
        permission(exact, "알람 및 리마인더", canSchedule, R.drawable.ui_clock);
        exact.setEnabled(android.os.Build.VERSION.SDK_INT >= 31);
        refresh();
    }

    private void permission(Button button, String label, boolean granted, int icon) {
        button.setText(getString(granted ? R.string.permission_granted : R.string.permission_open_settings, label));
        button.setStateDescription(granted ? "허용됨" : "권한 필요");
        style(button, granted ? Tone.NORMAL : Tone.QUIET, granted ? R.drawable.ui_check : icon, false);
    }

    @Override protected void onPause() {
        headline.removeCallbacks(tick);
        save();
        super.onPause();
    }
}
