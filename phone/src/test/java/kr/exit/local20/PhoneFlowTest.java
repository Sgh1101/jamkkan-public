package kr.exit.local20;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.Application;
import android.content.Intent;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowSettings;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class PhoneFlowTest {
    private Application app;
    private Main main;
    private ShadowAlarmManager alarms;

    @Before public void launch() {
        app = RuntimeEnvironment.getApplication();
        ShadowSettings.setCanDrawOverlays(false);
        ShadowAlarmManager.setCanScheduleExactAlarms(false);
        Intent launch = app.getPackageManager().getLaunchIntentForPackage(app.getPackageName());
        assertNotNull(launch);
        assertEquals(Main.class.getName(), launch.getComponent().getClassName());
        main = Robolectric.buildActivity(Main.class, launch).setup().get();
        alarms = shadowOf(app.getSystemService(AlarmManager.class));
    }

    private static <T extends View> T view(Activity a, String tag) {
        T result = a.getWindow().getDecorView().findViewWithTag(tag);
        assertNotNull(tag, result);
        return result;
    }

    private static void press(Activity a, String tag) {
        View button = view(a, tag);
        assertTrue(button.isEnabled());
        assertTrue(button.performClick());
    }

    private static void waitSeconds(int seconds) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds));
    }

    private static void grant() {
        ShadowSettings.setCanDrawOverlays(true);
        ShadowAlarmManager.setCanScheduleExactAlarms(true);
    }

    private Incoming openCall() {
        Intent call = shadowOf(app).getNextStartedActivity();
        assertNotNull(call);
        assertEquals(Incoming.class.getName(), call.getComponent().getClassName());
        return Robolectric.buildActivity(Incoming.class, call).setup().get();
    }

    @Test public void noPermissionsPreviewAnswerKeypadAndHangUpNeverDial() {
        PhoneFlowTest.<TextView>view(main, "name").setText("  예시  ");
        PhoneFlowTest.<TextView>view(main, "number").setText("1234");
        press(main, "preview");
        Incoming call = openCall();
        assertEquals("예시", PhoneFlowTest.<TextView>view(call, "caller").getText().toString());
        assertTrue(PhoneFlowTest.<TextView>view(call, "detail").getText().toString().endsWith("1234"));
        press(call, "accept");
        press(call, "speaker");
        press(call, "mute");
        press(call, "keypad");
        assertTrue(view(call, "speaker").isSelected());
        assertTrue(view(call, "mute").isSelected());
        press(call, "key4");
        press(call, "key#");
        assertEquals("4#", PhoneFlowTest.<TextView>view(call, "digits").getText().toString());
        waitSeconds(36);
        assertFalse(call.isFinishing());
        assertEquals("00:36", PhoneFlowTest.<TextView>view(call, "timer").getText().toString());
        press(call, "end");
        assertTrue(call.isFinishing());
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test public void swipeUpAnswersAndTapEnds() {
        press(main, "preview");
        Incoming call = openCall();
        layout(call, 360, 800);
        View accept = view(call, "accept");
        float distance = 45 * app.getResources().getDisplayMetrics().density;
        gesture(accept, distance);
        assertEquals("00:00", PhoneFlowTest.<TextView>view(call, "timer").getText().toString());
        layout(call, 360, 800);
        gesture(view(call, "end"), 0);
        assertTrue(call.isFinishing());
    }

    private static void gesture(View view, float rise) {
        long time = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, 20, 20, 0);
        MotionEvent up = MotionEvent.obtain(time, time + 100, MotionEvent.ACTION_UP, 20, 20 - rise, 0);
        try {
            assertTrue(view.dispatchTouchEvent(down));
            assertTrue(view.dispatchTouchEvent(up));
        } finally {
            down.recycle();
            up.recycle();
        }
    }

    private void layout(Activity activity, int widthDp, int heightDp) {
        View root = activity.findViewById(android.R.id.content);
        float density = app.getResources().getDisplayMetrics().density;
        int width = View.MeasureSpec.makeMeasureSpec(Math.round(widthDp * density), View.MeasureSpec.EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(Math.round(heightDp * density), View.MeasureSpec.EXACTLY);
        root.measure(width, height);
        root.layout(0, 0, View.MeasureSpec.getSize(width), View.MeasureSpec.getSize(height));
    }

    private void accessibleButtons(Activity activity, String... tags) {
        int minimum = Math.round(48 * app.getResources().getDisplayMetrics().density);
        for (String tag : tags) {
            Button button = view(activity, tag);
            assertTrue(tag + " has a label", button.getText().length() > 0
                    || button.getContentDescription() != null && button.getContentDescription().length() > 0);
            assertTrue(tag + " is at least 48dp wide", button.getWidth() >= minimum);
            assertTrue(tag + " is at least 48dp tall", button.getHeight() >= minimum);
            assertTrue(tag + " can be focused", button.isFocusable());
        }
    }

    @Test @Config(qualifiers = "w320dp-h640dp-mdpi")
    public void narrowScreenHasTextLabelsAnd48DpTargets() {
        layout(main, 320, 640);
        accessibleButtons(main, "delay20", "delay300", "caller-엄마", "caller-회사", "preview", "schedule", "overlay", "exact");
        assertEquals("nothing to cancel yet", View.GONE, view(main, "cancel").getVisibility());
        grant();
        press(main, "schedule");
        layout(main, 320, 640);
        accessibleButtons(main, "cancel");
        assertEquals(View.GONE, view(main, "schedule").getVisibility());
        press(main, "cancel");
        assertEquals(View.GONE, view(main, "cancel").getVisibility());
        press(main, "preview");
        Incoming call = openCall();
        layout(call, 320, 640);
        accessibleButtons(call, "assist", "message", "accept", "decline");
        TextView simulation = view(call, "simulation");
        assertTrue(simulation.getText().toString().contains("모의 전화"));
        assertTrue(simulation.isShown());
        assertNotNull(view(call, "accept").getForeground());
        assertEquals("받기", view(call, "accept").getContentDescription());
        assertNotNull(view(call, "decline").getForeground());
        assertEquals("거절", view(call, "decline").getContentDescription());
        press(call, "accept");
        layout(call, 320, 640);
        assertTrue(view(call, "simulation").isShown());
        assertTrue(view(call, "timer").isShown());
        accessibleButtons(call, "speaker", "mute", "keypad", "end");
        press(call, "keypad");
        layout(call, 320, 640);
        accessibleButtons(call, "key1", "key5", "key0", "key*", "key#", "erase");
        assertTrue(view(call, "digits").getWidth() > 60);
    }

    @Test @Config(qualifiers="w720dp-h360dp-mdpi")
    public void compactPortraitAndLandscapeKeepHangupInsideScrollableContent() {
        press(main,"preview"); Incoming call=openCall(); press(call,"accept");
        for(int[] size:new int[][]{{390,400},{720,360}}) {
            layout(call,size[0],size[1]); View scene=view(call,"connected");
            assertTrue(view(call,"end").getBottom()<=scene.getHeight());
            assertTrue(view(call,"end").getTop()>view(call,"keypadLabel").getBottom());
            accessibleButtons(call,"speaker","mute","keypad","end");
        }
    }

    @Test public void togglesExposeStateAndEraseDoesNotDial() {
        press(main, "preview");
        Incoming call = openCall();
        press(call, "accept");
        View mute = view(call, "mute");
        assertEquals("꺼짐", mute.getStateDescription());
        press(call, "mute");
        assertSame(mute, view(call, "mute"));
        assertTrue(mute.isSelected());
        assertEquals("켜짐", mute.getStateDescription());
        assertTrue(PhoneFlowTest.<TextView>view(call, "muteLabel").getText().toString().contains("✓"));
        press(call, "mute");
        assertFalse(mute.isSelected());
        assertEquals("꺼짐", mute.getStateDescription());
        press(call, "keypad");
        assertEquals("켜짐", view(call, "keypad").getStateDescription());
        assertFalse(view(call, "erase").isEnabled());
        press(call, "key4");
        press(call, "key9");
        press(call, "erase");
        assertEquals("4", PhoneFlowTest.<TextView>view(call, "digits").getText().toString());
        press(call, "erase");
        assertFalse(view(call, "erase").isEnabled());
        press(call, "keypad");
        assertEquals("꺼짐", view(call, "keypad").getStateDescription());
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test public void permissionButtonsUseTextStatesAsWellAsVisualStyling() {
        assertEquals("권한 필요", view(main, "overlay").getStateDescription());
        assertEquals("권한 필요", view(main, "exact").getStateDescription());
        press(main, "overlay");
        assertEquals(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                shadowOf(app).getNextStartedActivity().getAction());
        press(main, "exact");
        assertEquals(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                shadowOf(app).getNextStartedActivity().getAction());
        grant();
        main.onResume();
        assertEquals("허용됨", view(main, "overlay").getStateDescription());
        assertEquals("허용됨", view(main, "exact").getStateDescription());
    }

    @Test public void unansweredCallClosesAfter35Seconds() {
        press(main, "preview");
        Incoming call = openCall();
        waitSeconds(34);
        assertFalse(call.isFinishing());
        waitSeconds(1);
        assertTrue(call.isFinishing());
    }

    @Test public void silentByDefaultAndCanDecline() {
        PhoneFlowTest.<TextView>view(main, "name").setText(" ");
        press(main, "preview");
        Incoming call = openCall();
        assertEquals("엄마", PhoneFlowTest.<TextView>view(call, "caller").getText().toString());
        assertFalse(Alarm.prefs(app).getBoolean("sound", true));
        press(call, "decline");
        assertTrue(call.isFinishing());
    }

    @Test public void scheduledCallRequiresBothPermissions() {
        press(main, "schedule");
        assertTrue(alarms.getScheduledAlarms().isEmpty());
        ShadowSettings.setCanDrawOverlays(true);
        press(main, "schedule");
        assertTrue(alarms.getScheduledAlarms().isEmpty());
        grant();
        long start = SystemClock.elapsedRealtime();
        press(main, "schedule");
        assertEquals(1, alarms.getScheduledAlarms().size());
        long trigger = alarms.peekNextScheduledAlarm().getTriggerAtMs();
        assertTrue(trigger >= start + 19_900 && trigger <= SystemClock.elapsedRealtime() + 20_000);
        assertTrue(alarms.peekNextScheduledAlarm().isAllowWhileIdle());
    }

    @Test public void messageButtonOnlyOpensLocalConfirmation() {
        press(main, "preview");
        Incoming call = openCall();
        press(call, "message");
        android.app.AlertDialog dialog = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(dialog);
        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertTrue(call.isFinishing());
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test public void backgroundAndFreshLauncherRestoreCallerAndElapsedUntilManualHangup() {
        PhoneFlowTest.<TextView>view(main,"name").setText("예시 상대");
        PhoneFlowTest.<TextView>view(main,"number").setText("0000");
        press(main,"preview");
        Intent original=shadowOf(app).getNextStartedActivity();
        var c=Robolectric.buildActivity(Incoming.class,original).setup();
        press(c.get(),"accept"); press(c.get(),"mute");
        long since=Session.prefs(app).getLong("since",-1);
        waitSeconds(4); c.pause().stop();
        assertFalse(c.get().isFinishing()); assertTrue(Session.active(app));
        c.destroy(); waitSeconds(3600); // process recreation without saved Activity state
        Alarm.prefs(app).edit().putString("name","바뀐 설정").apply();
        Robolectric.buildActivity(Main.class).setup();
        Incoming restored=openCall();
        assertEquals("예시 상대",PhoneFlowTest.<TextView>view(restored,"caller").getText().toString());
        assertTrue(PhoneFlowTest.<TextView>view(restored,"detail").getText().toString().contains("0000"));
        assertTrue(view(restored,"mute").isSelected());
        assertNull(restored.getWindow().getDecorView().findViewWithTag("accept"));
        assertEquals(since,Session.prefs(app).getLong("since",-2));
        assertEquals("60:04",PhoneFlowTest.<TextView>view(restored,"timer").getText().toString());
        press(restored,"end"); assertFalse(Session.active(app));
        Robolectric.buildActivity(Main.class).setup();
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test public void recreationPreservesConnectedSessionAndBackDoesNotEndIt() {
        press(main,"preview"); var c=Robolectric.buildActivity(Incoming.class,shadowOf(app).getNextStartedActivity()).setup();
        press(c.get(),"accept"); press(c.get(),"speaker"); press(c.get(),"keypad"); press(c.get(),"key2");
        waitSeconds(82); c.recreate();
        assertTrue(view(c.get(),"speaker").isSelected());
        assertEquals("2",PhoneFlowTest.<TextView>view(c.get(),"digits").getText().toString());
        assertEquals("01:22",PhoneFlowTest.<TextView>view(c.get(),"timer").getText().toString());
        c.get().onBackPressed(); assertNotNull(view(c.get(),"connected"));
        c.get().onBackPressed();
        org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-2).performClick();
        assertTrue(Session.active(app)); assertFalse(c.get().isFinishing());
        press(c.get(),"end"); assertFalse(Session.active(app));
        Incoming.resume(app); assertTrue(openCall().isFinishing()); // stale reopen cannot revive
    }

    @Test public void staleActivityCannotClearNewSessionAndRebootDoesNotReviveOne() {
        Session.begin(app,"first","예시","",SystemClock.elapsedRealtime());
        Session.begin(app,"second","예시 2","",SystemClock.elapsedRealtime());
        Session.end(app,"first"); assertTrue(Session.owns(app,"second"));
        android.provider.Settings.Global.putInt(app.getContentResolver(),android.provider.Settings.Global.BOOT_COUNT,20);
        assertFalse(Session.active(app)); assertFalse(Session.owns(app,"second"));
    }

    @Test public void previewReplacesScheduledCall() {
        grant();
        press(main, "schedule");
        press(main, "preview");
        assertTrue(alarms.getScheduledAlarms().isEmpty());
        openCall();
    }

    @Test public void chosenDelayBooksThatLongAndWatchStaysAtTwenty() {
        grant();
        press(main, "delay300");
        press(main, "schedule");
        assertTrue(Alarm.remaining(app) > 299_000 && Alarm.remaining(app) <= 300_000);
        assertTrue(PhoneFlowTest.<TextView>view(main, "clock").getText().toString().startsWith("5:00"));
        Intent alarm = shadowOf(alarms.peekNextScheduledAlarm().operation).getSavedIntent();
        waitSeconds(300);
        new Alarm().onReceive(app, alarm);
        openCall();
        assertEquals(Protocol.OK, Alarm.arm(app, System.currentTimeMillis()));
        assertTrue(Alarm.remaining(app) <= 20_000);
        assertEquals(20_000, Alarm.total(app));
        Alarm.prefs(app).edit().putInt("delayMs", 7).apply();
        assertEquals(20_000, Alarm.chosenDelay(app));
    }

    @Test public void quickCallersKeepTheirOwnNumbers() {
        TextView name = view(main, "name"), number = view(main, "number");
        name.setText("박 대리"); number.setText("9999");
        press(main, "caller-회사");
        assertEquals("회사", name.getText().toString());
        assertEquals("", number.getText().toString());
        assertTrue(view(main, "caller-회사").isSelected());
        number.setText("1234");
        press(main, "caller-아빠");
        assertEquals("", number.getText().toString());
        assertFalse(view(main, "caller-회사").isSelected());
        press(main, "caller-회사");
        assertEquals("1234", number.getText().toString());
        assertEquals("1234", Alarm.prefs(app).getString("number", null));
    }

    public static class TileProbe extends QuickTile {
        int opened;
        @Override void open() { opened++; } // the test runtime has no system Quick Settings panel
    }

    @Test public void quickTileBooksCancelsAndOpensAppWithoutPermission() {
        TileProbe tile = Robolectric.buildService(TileProbe.class).create().get();
        tile.onClick();
        assertEquals(1, tile.opened);
        assertTrue(alarms.getScheduledAlarms().isEmpty());
        grant();
        tile.onClick();
        assertEquals(1, alarms.getScheduledAlarms().size());
        tile.onClick();
        assertTrue(alarms.getScheduledAlarms().isEmpty());
        assertEquals(1, tile.opened);
    }

    @Test public void delayedDeliveryDoesNotRingOutOfContext() {
        grant();
        press(main, "schedule");
        Intent delayed = shadowOf(alarms.getNextScheduledAlarm().operation).getSavedIntent();
        waitSeconds(31);
        new Alarm().onReceive(app, delayed);
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test public void replaceAndCancelRejectLateBroadcast() {
        grant();
        press(main, "schedule");
        Intent old = shadowOf(alarms.peekNextScheduledAlarm().operation).getSavedIntent();
        press(main, "schedule");
        assertEquals(1, alarms.getScheduledAlarms().size());
        Intent replacement = shadowOf(alarms.peekNextScheduledAlarm().operation).getSavedIntent();
        assertNotEquals(old.getAction(), replacement.getAction());
        press(main, "cancel");
        assertTrue(alarms.getScheduledAlarms().isEmpty());
        waitSeconds(20);
        new Alarm().onReceive(app, old);
        new Alarm().onReceive(app, replacement);
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test public void watchRequestAcknowledgedAndDeliveredOnce() {
        grant();
        Link receiver = Robolectric.buildService(Link.class).create().get();
        byte[] payload = Protocol.encode(System.currentTimeMillis());
        byte[] reply = receiver.onRequest("sender", "/local20", payload).getResult();
        assertEquals("예약 완료", new String(reply, StandardCharsets.UTF_8));
        Intent alarm = shadowOf(alarms.peekNextScheduledAlarm().operation).getSavedIntent();
        waitSeconds(20);
        new Alarm().onReceive(app, alarm);
        new Alarm().onReceive(app, alarm);
        openCall();
        assertNull(shadowOf(app).getNextStartedActivity());
    }

    @Test public void malformedOrLateRequestsDoNotArm() {
        grant();
        Link receiver = Robolectric.buildService(Link.class).create().get();
        for (String bad : new String[]{"", "00", "-12", "5s", "9223372036854775808"}) {
            byte[] reply = receiver.onRequest("sender", "/local20",
                    bad.getBytes(StandardCharsets.UTF_8)).getResult();
            assertEquals(Protocol.INVALID, new String(reply, StandardCharsets.UTF_8));
        }
        assertThrows(IllegalArgumentException.class, () -> Protocol.decode("/other", Protocol.encode(1)));
        assertEquals(Protocol.CLOCK_ERROR, Alarm.arm(app, System.currentTimeMillis() - 20_000));
        assertEquals(Protocol.CLOCK_ERROR, Alarm.arm(app, System.currentTimeMillis() + 70_000));
        assertEquals(Protocol.CLOCK_ERROR, Alarm.arm(app, Long.MAX_VALUE));
        assertTrue(alarms.getScheduledAlarms().isEmpty());
    }

    @Test public void watchClockAheadStillArmsForTwentySeconds() {
        grant();
        for (long ahead : new long[]{1_500, 3_230, 30_000}) {
            assertEquals(Protocol.OK, Alarm.arm(app, System.currentTimeMillis() + ahead));
            assertTrue(Alarm.remaining(app) > 19_900 && Alarm.remaining(app) <= 20_000);
        }
        assertEquals(1, alarms.getScheduledAlarms().size());
    }

    @Test public void tapDelayAccountedForAndCancellationWorksWithoutPermissions() {
        grant();
        assertEquals(Protocol.OK, Alarm.arm(app, System.currentTimeMillis() - 5_000));
        assertTrue(Alarm.remaining(app) > 14_900 && Alarm.remaining(app) <= 15_000);
        ShadowSettings.setCanDrawOverlays(false);
        assertEquals(Protocol.CANCELLED, Alarm.arm(app, Protocol.decode("/local20", new byte[]{'0'})));
        assertTrue(alarms.getScheduledAlarms().isEmpty());
    }
}
