package kr.exit.local20;

import android.app.AlarmManager;
import android.app.Application;
import android.content.Intent;
import android.os.Looper;
import android.os.SystemClock;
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
@Config(sdk=35)
public class WatchCallerTest {
    private Application app;
    private ShadowAlarmManager alarms;
    private Link receiver;
    @Before public void setup() {
        app=RuntimeEnvironment.getApplication();
        ShadowSettings.setCanDrawOverlays(true);
        ShadowAlarmManager.setCanScheduleExactAlarms(true);
        alarms=shadowOf(app.getSystemService(AlarmManager.class));
        receiver=Robolectric.buildService(Link.class).create().get();
        Alarm.prefs(app).edit().putString("name","폰 예시").putString("number","1111").apply();
    }
    private String ask(byte[] payload) {
        return new String(receiver.onRequest("paired",Protocol.PATH,payload).getResult(),StandardCharsets.UTF_8);
    }
    private Intent armed() { return shadowOf(alarms.peekNextScheduledAlarm().operation).getSavedIntent(); }
    private void wait20() { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(20)); }
    @Test public void selectedCallerSurvivesRescheduleToRingingAndDoesNotOverwritePhoneProfile() {
        long now=System.currentTimeMillis();
        assertEquals(Protocol.OK,ask(Protocol.encode(now,"첫 상대","")));
        Intent old=armed();
        assertEquals(Protocol.OK,ask(Protocol.encode(now,"두 번째 상대","1200")));
        Intent last=armed();
        assertEquals("폰 예시",Alarm.prefs(app).getString("name",""));
        wait20(); new Alarm().onReceive(app,old);
        assertNull(shadowOf(app).getNextStartedActivity());
        new Alarm().onReceive(app,last);
        Intent start=shadowOf(app).getNextStartedActivity();
        assertEquals("두 번째 상대",start.getStringExtra("name")); assertEquals("1200",start.getStringExtra("number"));
        Incoming incoming=Robolectric.buildActivity(Incoming.class,start).setup().get();
        assertEquals("두 번째 상대",((TextView)incoming.getWindow().getDecorView().findViewWithTag("caller")).getText().toString());
    }
    @Test public void legacyPhoneProfileIsSnapshottedAtTapAndCancelClearsPayload() {
        assertEquals(Protocol.OK,ask(Protocol.encode(System.currentTimeMillis())));
        Intent snapshot=armed();
        Alarm.prefs(app).edit().putString("name","바뀐 상대").apply();
        wait20(); new Alarm().onReceive(app,snapshot);
        assertEquals("폰 예시",shadowOf(app).getNextStartedActivity().getStringExtra("name"));
        assertEquals(Protocol.OK,ask(Protocol.encode(System.currentTimeMillis(),"취소할 상대","")));
        Intent cancelled=armed();
        assertEquals(Protocol.CANCELLED,ask(Protocol.encode(0)));
        wait20(); new Alarm().onReceive(app,cancelled);
        assertNull(shadowOf(app).getNextStartedActivity());
        assertFalse(Alarm.prefs(app).contains("scheduledCaller"));
    }
    @Test public void connectedCallBlocksWatchReplacementIncludingAlreadyArmedRequest() {
        assertEquals(Protocol.OK,ask(Protocol.encode(System.currentTimeMillis(),"늦은 상대","")));
        Intent pending=armed();
        Session.begin(app,"connected","현재 상대","",SystemClock.elapsedRealtime());
        assertEquals(Protocol.BUSY,ask(Protocol.encode(System.currentTimeMillis(),"다른 상대","")));
        wait20(); new Alarm().onReceive(app,pending);
        assertNull(shadowOf(app).getNextStartedActivity());
        assertEquals(Protocol.CANCELLED,ask(Protocol.encode(0)));
        assertTrue(Session.owns(app,"connected"));
    }
    @Test public void rejectsMalformedCallerFramesWithoutArming() {
        for (String bad : new String[]{"C1\n0\n친구\n","C1\n1\n\n","C1\n1\n두\n줄\n",
                "C1\n1\n정상\n123abc","C1\n1\n\u202eabc\n","C1\n1\n "+"x".repeat(60)+"\n"}) {
            assertEquals(Protocol.INVALID,ask(bad.getBytes(StandardCharsets.UTF_8)));
        }
        assertEquals(Protocol.INVALID,ask(new byte[]{'C','1',10,'1',10,(byte)0xff,10}));
        assertEquals(Protocol.INVALID,ask(new byte[257]));
        assertTrue(alarms.getScheduledAlarms().isEmpty());
    }
}
