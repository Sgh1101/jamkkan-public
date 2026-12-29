package kr.exit.local20;

import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.text.LineBreaker;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.gms.wearable.Wearable;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class Watch extends Screen {
    private static final int HOME=0, PICK=1, EDIT=2;
    private static final String PHONE="phone", FAMILY="family", FRIEND="friend", CUSTOM="custom";
    private static final int SOFT=0xffa8abb5, PANEL=0xff26262c, YELLOW=0xffffc94d, WHITE=0xffffffff;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private Button request, cancel, target;
    private TextView clock;
    private Bar bar;
    private LinearLayout home;
    private boolean counting;
    private final Runnable ticker=this::tick;
    private EditText editorName, editorNumber;
    private int serial, pageId;
    private boolean pending;
    /** No answer from the phone: it may have booked anyway, so keep offering to cancel. */
    private boolean uncertain;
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
        home=page();
        status=title(message);
        status.setTextColor(messageColor);
        status.setTag("status");
        status.setMaxLines(2);
        status.setPadding(0,0,0,0);
        status.setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED);
        status.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(home,status,0);
        clock=text("",38,WHITE,true);
        clock.setTag("clock"); clock.setGravity(Gravity.CENTER); clock.setIncludeFontPadding(false);
        clock.setFontFeatureSettings("tnum");
        add(home,clock,4);
        bar=new Bar(this,PANEL,BLUE);
        centered(home,bar,dp(110),dp(5),6);
        String name=callerName();
        request=line("전화 받기","schedule",v -> send(System.currentTimeMillis()));
        paint(request,BLUE); request.setTypeface(Typeface.DEFAULT_BOLD);
        add(home,request,8);
        target=line(name==null ? "폰에 저장한 상대" : name, "target", v -> picker());
        target.setContentDescription("전화 올 사람: "+target.getText());
        target.setMaxLines(1); target.setEllipsize(TextUtils.TruncateAt.END);
        cancel=line("예약 취소","cancel",v -> send(0));
        add(home,target,6);
        add(home,cancel,6);
        scrollWithCrown(showScrollable(home,18,22,40));
        tick();
    }
    /** Plain pressable text, 48dp tall. */
    private Button line(String label,String tag,View.OnClickListener click) {
        Button b=new Button(this,null,0);
        label(b,label,tag,16,WHITE,false,click);
        b.setGravity(Gravity.CENTER); b.setMinHeight(dp(48)); b.setPadding(dp(16),dp(4),dp(16),dp(4));
        paint(b,PANEL);
        return b;
    }
    private void paint(Button b,int color) { pressable(b,color,24); }
    /** Let the crown or bezel scroll without tapping first. */
    private void scrollWithCrown(ScrollView root) {
        root.setFocusableInTouchMode(true);
        root.setDefaultFocusHighlightEnabled(false);
        root.requestFocus();
    }
    private long remaining() {
        long left=store().getLong("due",0)-SystemClock.elapsedRealtime();
        return left>0 && left<=Protocol.INTERVAL_MS ? left : 0;
    }
    private void tick() {
        handler.removeCallbacks(ticker);
        if (pageId!=HOME || home==null) return;
        long left=remaining();
        bar.setVisibility(left>0?View.VISIBLE:View.GONE);
        request.setVisibility(left>0?View.GONE:View.VISIBLE);
        cancel.setVisibility(left>0||uncertain?View.VISIBLE:View.GONE);
        if (left>0) { clock.setText((left+999)/1000+"초"); bar.show(left,Protocol.INTERVAL_MS); }
        else {
            clock.setText("20초 뒤");
            if (counting) { message="탈출콜"; messageColor=WHITE; status.setText(message); status.setTextColor(messageColor); }
        }
        counting=left>0;
        // While waiting, cancelling matters most, so it takes the place of the main button.
        int at=counting?home.indexOfChild(request)+1:home.getChildCount()-1;
        if (home.indexOfChild(cancel)!=at) { home.removeView(cancel); home.addView(cancel,at); }
        if (counting) handler.postDelayed(ticker,50);
    }
    @Override protected void onResume() { super.onResume(); tick(); }
    @Override protected void onPause() { handler.removeCallbacks(ticker); super.onPause(); }
    private void picker() {
        pageId=PICK; LinearLayout page=page();
        add(page,title("누구 전화로 할까요?"),0);
        option(page,PHONE,"폰에 저장한 상대");
        option(page,FAMILY,"엄마");
        option(page,FRIEND,"친구");
        add(page,customOption(),6);
        add(page,line("돌아가기","back",v -> home()),14);
        scrollWithCrown(showScrollable(page,16,30,44));
    }
    private void option(LinearLayout page,String option,String label) {
        Button b=line(label,"pick-"+option,v -> select(option));
        mark(b,mode().equals(option));
        add(page,b,option.equals(PHONE)?10:6);
    }
    private Button customOption() {
        String saved=store().getString("custom_name","");
        Button b=line(saved.isEmpty()?"직접 입력":saved+" (수정)","pick-custom",v -> editor(saved,store().getString("custom_number","")));
        b.setMaxLines(1); b.setEllipsize(TextUtils.TruncateAt.END);
        mark(b,CUSTOM.equals(mode()));
        return b;
    }
    private void mark(Button b,boolean selected) {
        if (selected) { paint(b,BLUE); b.setTypeface(Typeface.DEFAULT_BOLD); }
        b.setStateDescription(selected?"선택됨":null);
    }
    private void select(String option) {
        store().edit().putString("mode",option).apply();
        home();
    }
    private EditText field(String label, String tag, String value, int type, int max) {
        EditText e=new EditText(this);
        e.setTextColor(WHITE); e.setTextSize(16); e.setSingleLine(true);
        e.setInputType(type); e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setMinHeight(dp(48)); e.setGravity(Gravity.CENTER); e.setContentDescription(label);
        e.setBackground(shape(PANEL,16)); e.setPadding(dp(12),0,dp(12),0);
        e.setTag(tag); e.setText(value); return e;
    }
    private void labeled(LinearLayout page,String label,EditText field) {
        TextView caption=text(label,12,SOFT,false);
        caption.setGravity(Gravity.CENTER);
        caption.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        add(page,caption,6); add(page,field,3);
    }
    private void editor(String name,String number) {
        pageId=EDIT; LinearLayout page=page();
        page.setFocusableInTouchMode(true);
        add(page,title("직접 입력"),0);
        editorName=field("이름","edit-name",name,InputType.TYPE_CLASS_TEXT,36);
        editorNumber=field("번호 (선택)","edit-number",number,InputType.TYPE_CLASS_PHONE,30);
        labeled(page,"이름",editorName); labeled(page,"번호 (안 적어도 돼요)",editorNumber);
        Button save=line("이 상대로 정하기","save",v -> {
            String n=editorName.getText().toString().trim(), p=editorNumber.getText().toString().trim();
            if (!Protocol.validCaller(n,p)) { toast("이름과 번호 형식을 확인해 주세요"); return; }
            store().edit().putString("custom_name",n).putString("custom_number",p).putString("mode",CUSTOM).apply();
            home();
        });
        paint(save,BLUE); save.setPadding(dp(4),dp(4),dp(4),dp(4)); save.setTypeface(Typeface.DEFAULT_BOLD);
        add(page,save,10);
        add(page,line("돌아가기","back",v -> picker()),6);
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
        final long tapped=SystemClock.elapsedRealtime();
        final byte[] payload=Protocol.encode(timestamp,callerName(),callerNumber());
        pending=true;
        int id=++serial;
        status.setText("폰에 요청 중…"); status.setTextColor(SOFT);
        request.setEnabled(false); cancel.setEnabled(false); target.setEnabled(false);
        handler.postDelayed(() -> finishRequest(id,"미확인 · 폰 확인"),8_000);
        transmit(id,payload,reply -> {
            if (id!=serial || !pending) return;
            if (Protocol.OK.equals(reply)) store().edit().putLong("due",tapped+Protocol.INTERVAL_MS).apply();
            else if (Protocol.CANCELLED.equals(reply)) store().edit().remove("due").apply();
            finishRequest(id,reply);
        });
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
        message=reply.replace(" · ","\n"); messageColor=Protocol.OK.equals(reply)||Protocol.CANCELLED.equals(reply)?WHITE:YELLOW;
        status.setText(message); status.setTextColor(messageColor);
        request.setEnabled(true); cancel.setEnabled(true); target.setEnabled(true);
        status.performHapticFeedback(messageColor!=YELLOW?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.REJECT);
        counting=false;
        uncertain=reply.startsWith("미확인");
        tick();
    }
    @Override protected void onDestroy() {
        pending=false;
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
