package kr.exit.local20;

import android.graphics.*;
import android.view.View;
import android.widget.TextView;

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
@Config(sdk = 35, qualifiers = "ko-rKR-w225dp-h225dp-round-340dpi")
public class WatchRenderTest {
    private static void draw(Watch watch, String file, int size, boolean full) throws Exception {
        View root = watch.findViewById(android.R.id.content);
        int h = full ? size * 2 : size;
        root.measure(View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, size, h);
        Bitmap image = Bitmap.createBitmap(size, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        if (!full) { Path face = new Path(); face.addOval(0, 0, size, size, Path.Direction.CW); canvas.clipPath(face); }
        canvas.drawColor(0xff000000);
        root.draw(canvas);
        File dest = new File("build/reports/" + file);
        dest.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(dest)) { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, out)); }
    }

    private static void press(Watch watch, String tag) { watch.getWindow().getDecorView().findViewWithTag(tag).performClick(); }

    private static void allStates(String prefix, int size) throws Exception {
        WatchFlowTest.Loopback watch = Robolectric.buildActivity(WatchFlowTest.Loopback.class).setup().get();
        draw(watch, prefix + "-home.png", size, false);
        View request = watch.getWindow().getDecorView().findViewWithTag("schedule");
        assertTrue("main button fully on screen", request.getBottom() <= size);
        press(watch, "schedule");
        watch.reply.accept(Protocol.OK);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(6200));
        draw(watch, prefix + "-waiting.png", size, false);
        press(watch, "cancel");
        watch.reply.accept(Protocol.BUSY);
        draw(watch, prefix + "-busy.png", size, false);
        press(watch, "target");
        draw(watch, prefix + "-picker.png", size, true);
        press(watch, "pick-custom");
        draw(watch, prefix + "-editor.png", size, true);
    }

    @Test public void large() throws Exception { allStates("watch44", 480); }

    @Test @Config(qualifiers = "ko-rKR-w203dp-h203dp-round-340dpi")
    public void small() throws Exception { allStates("watch40", 432); }
}
