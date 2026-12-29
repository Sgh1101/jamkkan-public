package kr.exit.local20;

import android.app.Application;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.time.Duration;
import java.util.function.Consumer;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class WatchFlowTest {
    public static class Loopback extends Watch {
        long sent;
        Protocol.Request decoded;
        Consumer<String> reply;
        @Override void transmit(int id, byte[] payload, Consumer<String> cb) {
            decoded = Protocol.request(Protocol.PATH,payload);
            sent = decoded.at;
            reply = cb;
        }
    }

    @Test public void launcherShowsWatchActions() {
        Application app = RuntimeEnvironment.getApplication();
        Intent launch = app.getPackageManager().getLaunchIntentForPackage(app.getPackageName());
        assertNotNull(launch);
        assertEquals(Watch.class.getName(), launch.getComponent().getClassName());
        Watch watch = Robolectric.buildActivity(Watch.class, launch).setup().get();
        View screen = watch.getWindow().getDecorView();
        assertTrue(screen.findViewWithTag("schedule").isEnabled());
        assertTrue(screen.findViewWithTag("cancel").isEnabled());
    }

    @Test public void buttonSendsTapTimestampAndCancelSendsZero() {
        Loopback watch = Robolectric.buildActivity(Loopback.class).setup().get();
        View screen = watch.getWindow().getDecorView();
        TextView status = screen.findViewWithTag("status");
        long before = System.currentTimeMillis();
        screen.findViewWithTag("schedule").performClick();
        assertTrue(before <= watch.sent && watch.sent <= System.currentTimeMillis());
        assertFalse(screen.findViewWithTag("schedule").isEnabled());
        watch.reply.accept(Protocol.OK);
        assertEquals(Protocol.OK, status.getText());
        screen.findViewWithTag("cancel").performClick();
        assertEquals(0, watch.sent);
        watch.reply.accept(Protocol.CANCELLED);
        assertEquals(Protocol.CANCELLED, status.getText());
    }

    private static View find(Watch watch,String tag) { return watch.getWindow().getDecorView().findViewWithTag(tag); }
    @Test public void presetTargetsAreSelectableAndSavedBetweenLaunches() {
        Loopback watch=Robolectric.buildActivity(Loopback.class).setup().get();
        find(watch,"target").performClick();
        find(watch,"pick-friend").performClick();
        assertTrue(((TextView)find(watch,"target")).getText().toString().contains("친구"));
        find(watch,"schedule").performClick();
        assertEquals("친구",watch.decoded.name); assertEquals("",watch.decoded.number);
        assertFalse(find(watch,"target").isEnabled());
        watch.reply.accept(Protocol.OK);
        Loopback next=Robolectric.buildActivity(Loopback.class).setup().get();
        find(next,"schedule").performClick();
        assertEquals("친구",next.decoded.name);
        next.reply.accept(Protocol.OK);
        find(next,"target").performClick(); find(next,"pick-phone").performClick();
        find(next,"schedule").performClick(); assertNull(next.decoded.name);
    }

    @Test public void customCallerUsesWatchInputAndCancelCarriesNoCaller() {
        Loopback watch=Robolectric.buildActivity(Loopback.class).setup().get();
        find(watch,"target").performClick(); find(watch,"pick-custom").performClick();
        find(watch,"save").performClick(); assertNotNull(find(watch,"edit-name"));
        ((TextView)find(watch,"edit-name")).setText("테스트 상대");
        ((TextView)find(watch,"edit-number")).setText("1200");
        find(watch,"save").performClick();
        find(watch,"schedule").performClick();
        assertEquals("테스트 상대",watch.decoded.name); assertEquals("1200",watch.decoded.number);
        watch.reply.accept(Protocol.OK);
        find(watch,"cancel").performClick(); assertEquals(0,watch.decoded.at); assertNull(watch.decoded.name);
    }

    @Test public void acceptedRequestCountsDownThenReturnsToIdle() {
        Loopback watch = Robolectric.buildActivity(Loopback.class).setup().get();
        find(watch,"schedule").performClick();
        watch.reply.accept(Protocol.OK);
        assertTrue(((TextView)find(watch,"clock")).getText().toString().equals("20초"));
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(5200));
        assertTrue(((TextView)find(watch,"clock")).getText().toString().equals("15초"));
        Loopback reopened = Robolectric.buildActivity(Loopback.class).setup().get();
        assertTrue(((TextView)find(reopened,"clock")).getText().toString().equals("15초"));
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(16));
        assertTrue(((TextView)find(watch,"clock")).getText().toString().equals("20초 뒤"));
        assertEquals("탈출콜",((TextView)find(watch,"status")).getText().toString());
    }

    @Test public void cancelAndRejectionNeverShowCountdown() {
        Loopback watch = Robolectric.buildActivity(Loopback.class).setup().get();
        find(watch,"schedule").performClick(); watch.reply.accept("폰 권한 확인");
        assertTrue(((TextView)find(watch,"clock")).getText().toString().equals("20초 뒤"));
        find(watch,"schedule").performClick(); watch.reply.accept(Protocol.OK);
        find(watch,"cancel").performClick(); watch.reply.accept(Protocol.CANCELLED);
        assertTrue(((TextView)find(watch,"clock")).getText().toString().equals("20초 뒤"));
        assertEquals(Protocol.CANCELLED,((TextView)find(watch,"status")).getText().toString());
    }

    @Test public void timeoutIsNotSuccessAndLateReplyDoesNotOverrideCancel() {
        Loopback watch = Robolectric.buildActivity(Loopback.class).setup().get();
        View screen = watch.getWindow().getDecorView();
        TextView status = screen.findViewWithTag("status");
        screen.findViewWithTag("schedule").performClick();
        Consumer<String> old = watch.reply;
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(8));
        assertTrue(status.getText().toString().contains("미확인"));
        assertEquals("may be booked, so cancelling stays possible", View.VISIBLE, screen.findViewWithTag("cancel").getVisibility());
        screen.findViewWithTag("cancel").performClick();
        watch.reply.accept(Protocol.CANCELLED);
        old.accept(Protocol.OK);
        assertEquals(Protocol.CANCELLED, status.getText());
    }
}
