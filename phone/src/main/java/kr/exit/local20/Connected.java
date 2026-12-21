package kr.exit.local20;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.drawable.Drawable;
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** In-call portrait is composed of native views. No pixels from any contact's screenshot are embedded. */
final class Connected extends ViewGroup {
    private static final int INK=Color.WHITE, GREEN=0xff0ca465, PALE=0xffe5e3e8, GLASS=0x55ffffff;
    private final Incoming host;
    private final LinearLayout header;
    final TextView timer;
    private final TextView sim,caller,detail;
    private final ImageView camera;
    private final Button assist,end;
    private final Button[] keys=new Button[6];
    private final TextView[] labels=new TextView[6];
    private final String[] text={"00:00","내 소리 차단","블루투스","스피커","키패드","더 보기"};
    private final String[] tags={"record","mute","bluetooth","speaker","keypad","more"};
    private final int[] icons={R.drawable.call_text,R.drawable.ui_mic_off,R.drawable.call_bluetooth,
            R.drawable.ui_speaker,R.drawable.ui_keypad,R.drawable.call_more};

    Connected(Incoming host,String name,String number,String elapsed,boolean speaker,boolean muted,Button hangup) {
        super(host); this.host=host; setTag("connected"); setLayoutDirection(LAYOUT_DIRECTION_LTR);
        header=host.row(); header.setBaselineAligned(false); header.setGravity(Gravity.CENTER);
        TextView chip=label("탈출콜",10,true); chip.setTextColor(0xff15141a);
        chip.setPadding(d(2),0,d(2),0); chip.setBackground(host.shape(INK,2)); header.addView(chip);
        header.addView(label(" 모의 통화 ",16,true)); timer=label(elapsed,16,false); timer.setTag("timer"); header.addView(timer);
        addView(header);
        sim=label("모의 통화 중",12,false); sim.setTag("simulation"); addView(sim);
        camera=new ImageView(host); camera.setImageResource(R.drawable.call_camera); camera.setAlpha(.38f);
        camera.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); addView(camera);
        caller=label(name,40,true); caller.setTag("caller"); caller.setAccessibilityHeading(true);
        caller.setMaxLines(2); caller.setEllipsize(TextUtils.TruncateAt.END); caller.setLetterSpacing(-.035f);
        caller.setAutoSizeTextTypeUniformWithConfiguration(21,40,1,TypedValue.COMPLEX_UNIT_SP); addView(caller);
        detail=label("폰  "+number,17,false); detail.setTag("detail"); detail.setMaxLines(1);
        detail.setEllipsize(TextUtils.TruncateAt.END); if (number.isEmpty()) detail.setVisibility(GONE); addView(detail);
        assist=button("assist","통화 어시스트 · 모의 전화 안내",v->host.explain("모의 전화에서는 음성을 수집하거나 변환하지 않아요."));
        paintButton(assist,GLASS,INK,R.drawable.ring_spark,true,.30f); addView(assist);
        for (int i=0;i<6;i++) {
            final int k=i;
            labels[i]=label(text[i],13,false); labels[i].setTag(tags[i]+"Label");
            labels[i].setMaxLines(2); labels[i].setEllipsize(TextUtils.TruncateAt.END);
            labels[i].setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            keys[i]=button(tags[i], i==0 ? "텍스트 변환 안내, 녹음 안 함" : text[i], v->click(k));
            addView(keys[i]); addView(labels[i]);
            tile(i,i==1 ? muted : i==3 && speaker);
        }
        end=hangup; end.setContentDescription("통화 종료"); end.setText("");
        end.setCompoundDrawablesRelative(null,null,null,null);
        paintButton(end,0xffdc3f36,INK,R.drawable.ring_decline,true,.22f); addView(end);
    }
    private int d(int dp) { return host.dp(dp); }
    private TextView label(String text,int sp,boolean bold) {
        TextView v=host.center(text,sp,INK,bold); v.setIncludeFontPadding(false); return v;
    }
    private Button button(String tag,String desc,OnClickListener listener) {
        Button b=new PhoneDesign.Action(host); b.setAllCaps(false); b.setTag(tag); b.setContentDescription(desc);
        b.setMinHeight(d(48)); b.setMinWidth(d(48)); b.setOnClickListener(listener); return b;
    }
    private void paintButton(Button b,int fill,int tint,int icon,boolean round,float inset) {
        b.setPadding(0,0,0,0); b.setGravity(Gravity.CENTER);
        int radius=round?100:26;
        StateListDrawable bg=new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_focused},host.surface(fill,INK,radius,2));
        bg.addState(new int[]{},host.shape(fill,radius));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x42ffffff),bg,null));
        Drawable symbol=host.getDrawable(icon).mutate(); symbol.setTint(tint);
        b.setForegroundGravity(Gravity.FILL); b.setForeground(new InsetDrawable(symbol,inset));
    }
    private void tile(int i,boolean selected) {
        boolean toggle=i==1 || i==3, bright=i==0 || i==2 || (toggle&&selected);
        paintButton(keys[i],bright?PALE:GLASS,bright?GREEN:INK,icons[i],false,.29f);
        if (toggle || i==4) {
            keys[i].setSelected(selected); keys[i].setStateDescription(selected?"켜짐":"꺼짐");
            labels[i].setText(text[i]+(selected?" ✓":""));
        }
    }
    private void click(int i) {
        switch(i) {
            case 1: case 3: tile(i,host.toggleLocal(tags[i])); break;
            case 4: host.openKeys(); break;
            case 0: host.explain("모의 전화예요. 녹음하거나 텍스트로 변환하지 않아요."); break;
            case 2: host.explain("모의 전화예요. 실제 블루투스 연결은 변경하지 않아요."); break;
            default: host.explain("모의 통화는 아래의 빨간 버튼으로 끝낼 수 있어요."); break;
        }
    }
    void show() {
        ScrollView root=new ScrollView(host); root.setFillViewport(true); root.setVerticalScrollBarEnabled(false);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            Insets i=insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(i.left,i.top,i.right,i.bottom); return insets;
        });
        root.setBackground(new android.graphics.drawable.LayerDrawable(new Drawable[]{new Ringing.Backdrop(),
                new android.graphics.drawable.ColorDrawable(0x24000000)})); root.addView(this,LayoutParams.MATCH_PARENT,LayoutParams.WRAP_CONTENT);
        host.setContentView(root);
    }
    private int exact(int n){ return MeasureSpec.makeMeasureSpec(n,MeasureSpec.EXACTLY); }
    private int max(int n){ return MeasureSpec.makeMeasureSpec(Math.max(n,0),MeasureSpec.AT_MOST); }
    private void square(View v,int side){ v.measure(exact(side),exact(side)); }
    private int labelHeight(int start){ return Math.max(labels[start].getMeasuredHeight(),
            Math.max(labels[start+1].getMeasuredHeight(),labels[start+2].getMeasuredHeight())); }
    @Override protected void onMeasure(int ws,int hs) {
        int w=MeasureSpec.getSize(ws),any=MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED);
        header.measure(max(w-d(72)),any); sim.measure(max(w-d(20)),any);
        caller.measure(max(w-d(32)),any); if(detail.getVisibility()!=GONE) detail.measure(max(w-d(24)),any);
        square(camera,d(22)); square(assist,d(48));
        int tile=Math.max(d(48),Math.min(d(84),Math.round(w*.181f)));
        square(end,Math.max(d(58),Math.min(d(86),Math.round(w*.187f))));
        for(int i=0;i<6;i++){ square(keys[i],tile); labels[i].measure(max(Math.round(w*.273f)),any); }
        int min=d(86)+header.getMeasuredHeight()+sim.getMeasuredHeight()+caller.getMeasuredHeight()+detail.getMeasuredHeight()
            +assist.getMeasuredHeight()+tile*2+labelHeight(0)+labelHeight(3)+end.getMeasuredHeight();
        // Account for both anchors and measured text sizes before ScrollView decides scroll bounds.
        int height=Math.max(min,MeasureSpec.getSize(hs));
        for (int n=0;n<32;n++) {
            int needed=contentBottom(height)+d(8);
            if (needed<=height) break;
            height=needed;
        }
        setMeasuredDimension(w,MeasureSpec.getMode(hs)==MeasureSpec.EXACTLY?MeasureSpec.getSize(hs):height);
    }
    private void place(View v,float x,int y) {
        int left=Math.round(x-v.getMeasuredWidth()*.5f);
        v.layout(left,y,left+v.getMeasuredWidth(),y+v.getMeasuredHeight());
    }
    private int y(float fraction,int h,View v) { return Math.round(fraction*h)-v.getMeasuredHeight()/2; }
    private int contentBottom(int h) {
        int bottom=Math.max(d(5),y(.028f,h,header))+header.getMeasuredHeight();
        bottom=Math.max(bottom+d(2),y(.054f,h,sim))+sim.getMeasuredHeight();
        bottom=Math.max(bottom+d(7),y(.115f,h,caller))+caller.getMeasuredHeight();
        if(detail.getVisibility()!=GONE) bottom=Math.max(bottom+d(1),y(.164f,h,detail))+detail.getMeasuredHeight();
        bottom=Math.max(bottom+d(10),y(.451f,h,assist))+assist.getMeasuredHeight();
        for(int i=0;i<2;i++) bottom=Math.max(bottom+d(12),y(i==0?.556f:.704f,h,keys[i*3]))
                +keys[i*3].getMeasuredHeight()+d(4)+labelHeight(i*3);
        return Math.max(bottom+d(16),y(.851f,h,end))+end.getMeasuredHeight();
    }
    @Override protected void onLayout(boolean ch,int l,int t,int r,int b){
        int w=r-l,h=b-t; float mid=w*.5f;
        place(header,mid,Math.max(d(5),y(.028f,h,header)));
        place(camera,w*.872f,Math.max(d(8),y(.038f,h,camera)));
        place(sim,mid,Math.max(header.getBottom()+d(2),y(.054f,h,sim)));
        place(caller,mid,Math.max(sim.getBottom()+d(7),y(.115f,h,caller)));
        int before=caller.getBottom();
        if(detail.getVisibility()!=GONE) { place(detail,mid,Math.max(before+d(1),y(.164f,h,detail))); before=detail.getBottom(); }
        place(assist,w*.784f,Math.max(before+d(10),y(.451f,h,assist)));
        int bottom=assist.getBottom();
        float[] x={.217f,.500f,.784f};
        for(int row=0;row<2;row++) {
            int top=Math.max(bottom+d(12),y(row==0?.556f:.704f,h,keys[row*3]));
            for(int col=0;col<3;col++){
                int i=row*3+col; place(keys[i],w*x[col],top); place(labels[i],w*x[col],keys[i].getBottom()+d(4));
                bottom=Math.max(bottom,labels[i].getBottom());
            }
        }
        place(end,mid,Math.max(bottom+d(16),y(.851f,h,end)));
    }
}
