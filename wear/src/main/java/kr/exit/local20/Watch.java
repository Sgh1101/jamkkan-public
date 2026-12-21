package kr.exit.local20;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.gms.wearable.Wearable;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class Watch extends Screen {
    private static final int HOME=0, PICK=1, EDIT=2;
    private static final String PHONE="phone", FAMILY="family", FRIEND="friend", CUSTOM="custom";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private Button request, cancel, target;
    private EditText editorName, editorNumber;
    private int serial, pageId;
    private boolean pending;
    private String message="탈출콜";
    private int messageColor=WHITE;

    private SharedPreferences store() { return getSharedPreferences("watch_caller", MODE_PRIVATE); }
    private String mode() { return store().getString("mode",PHONE); }
    private String callerName() {
        switch (mode()) {
            case FAMILY: return "엄마";
            case FRIEND: return "친구";
            case CUSTOM: return store().getString("custom_name",null);
            default: return null;
        }
    }
    private String callerNumber() { return CUSTOM.equals(mode()) ? store().getString("custom_number","") : ""; }
    private LinearLayout page() {
        LinearLayout layout=column();
        layout.setGravity(Gravity.CENTER);
        return layout;
    }
    private TextView title(String value) {
        TextView t=text(value,14,WHITE,true);
        t.setGravity(Gravity.CENTER);
        t.setAccessibilityHeading(true);
        return t;
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state!=null && state.getInt("page")==PICK) picker();
        else if (state!=null && state.getInt("page")==EDIT) editor(state.getString("name"),state.getString("number"));
        else home();
    }
    private void home() {
        pageId=HOME;
        LinearLayout page=page();
        status=title(message);
        status.setTextColor(messageColor);
        status.setTag("status");
        status.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(page,status,0);
        String name=callerName();
        target=button("전화 대상: " + (name==null ? "폰 설정" : name), "target", CONTROL, v -> picker());
        target.setMaxLines(2); target.setEllipsize(TextUtils.TruncateAt.END);
        add(page,target,5);
        request=button("20초 뒤 전화","schedule",MINT,v -> send(System.currentTimeMillis()));
        cancel=button("예약 취소","cancel",CARD,v -> send(0));
        cancel.setMinHeight(dp(48));
        add(page,request,5);
        add(page,cancel,5);
        showScrollable(page,26,22,22);
    }
    private void picker() {
        pageId=PICK; LinearLayout page=page();
        add(page,title("전화 대상 선택"),0);
        option(page,PHONE,"폰에 저장한 상대");
        option(page,FAMILY,"엄마");
        option(page,FRIEND,"친구");
        add(page,button(CUSTOM.equals(mode())?"직접 입력 · 수정":"직접 입력","pick-custom",CONTROL,
                v -> editor(store().getString("custom_name",""),store().getString("custom_number",""))),5);
        add(page,button("돌아가기","back",CARD,v -> home()),5);
        showScrollable(page,26,22,22);
    }
    private void option(LinearLayout page,String option,String label) {
        boolean selected=mode().equals(option);
        Button b=button(label+(selected?" · 선택됨":""),"pick-"+option,selected?MINT:CONTROL,v -> select(option));
        add(page,b,5);
    }
    private void select(String option) {
        store().edit().putString("mode",option).apply();
        home();
    }
    private EditText field(String label, String tag, String value, int type, int max) {
        EditText e=new EditText(this);
        e.setTextColor(WHITE); e.setHintTextColor(MUTED); e.setTextSize(14); e.setSingleLine(true);
        e.setInputType(type); e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setMinHeight(dp(48)); e.setGravity(Gravity.CENTER); e.setHint(label); e.setContentDescription(label);
        e.setTag(tag); e.setText(value); return e;
    }
    private void editor(String name,String number) {
        pageId=EDIT; LinearLayout page=page();
        page.setFocusableInTouchMode(true);
        add(page,title("표시할 상대"),0);
        editorName=field("이름","edit-name",name,InputType.TYPE_CLASS_TEXT,36);
        editorNumber=field("번호 (선택)","edit-number",number,InputType.TYPE_CLASS_PHONE,30);
        add(page,editorName,4); add(page,editorNumber,4);
        add(page,button("이 상대로 선택","save",MINT,v -> {
            String n=editorName.getText().toString().trim(), p=editorNumber.getText().toString().trim();
            if (!Protocol.validCaller(n,p)) { toast("이름과 번호 형식을 확인해 주세요"); return; }
            store().edit().putString("custom_name",n).putString("custom_number",p).putString("mode",CUSTOM).apply();
            home();
        }),5);
        add(page,button("돌아가기","back",CARD,v -> picker()),5);
        showScrollable(page,24,22,22);
    }
    @Override public void onBackPressed() {
        if (pageId==EDIT) picker();
        else if (pageId==PICK) home();
        else super.onBackPressed();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page",pageId);
        if (pageId==EDIT) { out.putString("name",editorName.getText().toString()); out.putString("number",editorNumber.getText().toString()); }
    }

    private void send(long timestamp) {
        if (pending) return;
        // Snapshot at tap, before asynchronous node discovery. Cancellation always uses legacy ASCII zero.
        final byte[] payload=Protocol.encode(timestamp,callerName(),callerNumber());
        pending=true;
        int id=++serial;
        status.setText("폰에 요청 중…");
        request.setEnabled(false); cancel.setEnabled(false); target.setEnabled(false);
        handler.postDelayed(() -> finishRequest(id,"미확인 · 폰 확인"),8_000);
        transmit(id,payload,reply -> finishRequest(id,reply));
    }

    void transmit(int id, byte[] payload, Consumer<String> reply) {
        Wearable.getNodeClient(this).getConnectedNodes()
                .addOnFailureListener(this,error -> reply.accept("연결 실패"))
                .addOnSuccessListener(this,nodes -> {
                    if (id!=serial || !pending) return;
                    if (nodes.size()!=1) {
                        reply.accept(nodes.isEmpty()?"폰 연결 필요":"연결 기기 확인");
                        return;
                    }
                    Wearable.getMessageClient(this)
                            .sendRequest(nodes.get(0).getId(),Protocol.PATH,payload)
                            .addOnFailureListener(this,error -> reply.accept("미확인 · 폰 확인"))
                            .addOnSuccessListener(this,data -> reply.accept(data==null?"응답 없음":new String(data,StandardCharsets.UTF_8)));
                });
    }
    private void finishRequest(int id,String reply) {
        if (id!=serial || !pending) return;
        pending=false; handler.removeCallbacksAndMessages(null);
        message=reply; messageColor=Protocol.OK.equals(reply)||Protocol.CANCELLED.equals(reply)?MINT:WARM;
        status.setText(message); status.setTextColor(messageColor);
        request.setEnabled(true); cancel.setEnabled(true); target.setEnabled(true);
    }
    @Override protected void onDestroy() {
        pending=false;
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
