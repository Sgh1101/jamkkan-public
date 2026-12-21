package kr.exit.local20;

import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "ko-rKR-w390dp-h808dp-xhdpi")
public class RingingRenderTest {
    @Test public void connectedPreviewFromPhoneMatchesInCallAnchors() throws Exception {
        Application app=RuntimeEnvironment.getApplication();
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        View home=main.getWindow().getDecorView();
        ((TextView)home.findViewWithTag("name")).setText("예시 연락처");
        ((TextView)home.findViewWithTag("number")).setText("010-0000-0000");
        home.findViewWithTag("preview").performClick();
        Incoming call=Robolectric.buildActivity(Incoming.class,shadowOf(app).getNextStartedActivity()).setup().get();
        call.getWindow().getDecorView().findViewWithTag("accept").performClick();
        shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(1500));
        View root=call.findViewById(android.R.id.content); int w=780,h=1616;
        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        root.layout(0,0,w,h);
        assertEquals("00:01",((TextView)root.findViewWithTag("timer")).getText().toString());
        String[] tags={"caller","detail","record","mute","bluetooth","speaker","keypad","more","end"};
        float[] ys={.115f,.164f,.556f,.556f,.556f,.704f,.704f,.704f,.851f};
        float[] xs={.5f,.5f,.217f,.5f,.784f,.217f,.5f,.784f,.5f};
        for(int i=0;i<tags.length;i++) {
            View v=root.findViewWithTag(tags[i]); assertNotNull(v);
            assertEquals(tags[i],xs[i],(v.getLeft()+v.getRight())/(2f*w),.015f);
            assertEquals(tags[i],ys[i],(v.getTop()+v.getBottom())/(2f*h),.018f);
        }
        Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); root.draw(new Canvas(image));
        File dest=new File("build/reports/connected-preview.png"); dest.getParentFile().mkdirs();
        try(FileOutputStream stream=new FileOutputStream(dest)) { assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,stream)); }
        root.findViewWithTag("end").performClick();
    }
    @Test public void previewUsesCallerAndPositionsControlsLikePortraitReference() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        Intent launch = app.getPackageManager().getLaunchIntentForPackage(app.getPackageName());
        Main main = Robolectric.buildActivity(Main.class, launch).setup().get();
        View home = main.getWindow().getDecorView();
        ((TextView) home.findViewWithTag("name")).setText("예시 연락처");
        ((TextView) home.findViewWithTag("number")).setText("010-0000-0000");
        assertTrue(home.findViewWithTag("preview").performClick());
        Intent call = shadowOf(app).getNextStartedActivity();
        assertEquals(Incoming.class.getName(), call.getComponent().getClassName());
        Incoming incoming = Robolectric.buildActivity(Incoming.class, call).setup().get();
        View root = incoming.findViewById(android.R.id.content);
        int w = 780, h = 1616;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap image = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(image));
        File dest = new File("build/reports/ringing-preview.png");
        dest.getParentFile().mkdirs();
        try (FileOutputStream stream = new FileOutputStream(dest)) {
            assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, stream));
        }
        assertEquals("예시 연락처", ((TextView) root.findViewWithTag("caller")).getText().toString());
        assertEquals("폰  010-0000-0000", ((TextView) root.findViewWithTag("detail")).getText().toString());
        View pick = root.findViewWithTag("accept"), reject = root.findViewWithTag("decline");
        assertEquals(pick.getWidth(), pick.getHeight());
        assertEquals(pick.getWidth(), reject.getWidth());
        assertEquals(pick.getTop(), reject.getTop());
        assertEquals(.22f, (pick.getLeft() + pick.getRight()) / (2f * w), .01f);
        assertEquals(.78f, (reject.getLeft() + reject.getRight()) / (2f * w), .01f);
        assertEquals(.843f, (pick.getTop() + pick.getBottom()) / (2f * h), .03f);
        assertTrue(root.findViewWithTag("recent").getBottom() < root.findViewWithTag("assist").getTop());
        assertTrue(root.findViewWithTag("assist").getBottom() < pick.getTop());
        assertTrue(pick.getBottom() < root.findViewWithTag("message").getTop());
    }
}
