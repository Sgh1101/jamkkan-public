package kr.exit.local20;

import android.graphics.*;
import android.view.View;
import android.widget.TextView;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowSettings;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.*;

/** Draws the real screens to build/reports so design changes can be looked at. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "ko-rKR-w384dp-h832dp-xhdpi")
public class HomeRenderTest {
    private static void draw(Main main, String file, int w, int h) throws Exception {
        View root = main.findViewById(android.R.id.content);
        // Full height, so the parts below the fold are visible too.
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap image = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.drawColor(0xffffffff);
        root.draw(canvas);
        File dest = new File("build/reports/" + file);
        dest.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(dest)) { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, out)); }
    }

    private static Main open(boolean granted) {
        ShadowSettings.setCanDrawOverlays(granted);
        ShadowAlarmManager.setCanScheduleExactAlarms(granted);
        return Robolectric.buildActivity(Main.class).setup().get();
    }

    private static int top(Main main, String tag) {
        int[] at = new int[2];
        main.getWindow().getDecorView().findViewWithTag(tag).getLocationInWindow(at);
        return at[1];
    }

    @Test public void missingPermissionsComeBeforeCallerSettings() throws Exception {
        Main main = open(false);
        draw(main, "home-permission.png", 768, 1900);
        assertTrue(top(main, "overlay") < top(main, "name"));
    }

    @Test public void readyAndWaiting() throws Exception {
        Main main = open(true);
        draw(main, "home-ready.png", 768, 1900);
        assertTrue(top(main, "overlay") > top(main, "name"));
        main.getWindow().getDecorView().findViewWithTag("delay60").performClick();
        View dial = main.getWindow().getDecorView().findViewWithTag("schedule");
        dial.performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(6200));
        assertEquals("54초", ((TextView) main.getWindow().getDecorView().findViewWithTag("clock")).getText().toString());
        draw(main, "home-waiting.png", 768, 1900);
    }

    @Test @Config(qualifiers = "ko-rKR-w384dp-h832dp-night-xhdpi")
    public void night() throws Exception {
        draw(open(false), "home-night-permission.png", 768, 1900);
        Main main = open(true);
        ((TextView) main.getWindow().getDecorView().findViewWithTag("name")).setText("아주아주 이름이 긴 거래처 부장님");
        draw(main, "home-night.png", 768, 1900);
    }

    @Test public void launcherIcon() throws Exception {
        android.graphics.drawable.Drawable icon = org.robolectric.RuntimeEnvironment.getApplication().getDrawable(R.drawable.launcher);
        Bitmap image = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888);
        icon.setBounds(0, 0, 256, 256);
        icon.draw(new Canvas(image));
        try (FileOutputStream out = new FileOutputStream("build/reports/launcher.png")) { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, out)); }
    }

    @Test @Config(fontScale = 1.5f, qualifiers = "ko-rKR-w320dp-h640dp-xhdpi")
    public void largeTextOnNarrowPhone() throws Exception { draw(open(true), "home-large-text.png", 640, 1280); }
}
