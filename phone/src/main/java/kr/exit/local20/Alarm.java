package kr.exit.local20;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;

import java.util.UUID;

/** One outstanding request. An old broadcast must not revive a cancelled or replaced call. */
public final class Alarm extends BroadcastReceiver {
    private static final String KEY = "scheduledId";
    private static final String CALLER = "scheduledCaller", NUMBER = "scheduledNumber";
    private static final String DUE = "dueElapsedMs";
    private static final long LATE_LIMIT_MS = 10_000;

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("prefs", Context.MODE_PRIVATE);
    }

    static boolean exact(Context c) {
        return Build.VERSION.SDK_INT < 31 || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    static long remaining(Context c) {
        long left = prefs(c).getLong(DUE, 0) - SystemClock.elapsedRealtime();
        return left > 0 && left <= Protocol.INTERVAL_MS + 2000 ? left : 0;
    }

    private static PendingIntent operation(Context c, String id, int flags) {
        Intent alarm = new Intent(c, Alarm.class).setAction(id);
        return PendingIntent.getBroadcast(c, 1, alarm, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void clear(Context c) {
        prefs(c).edit().remove(KEY).remove(DUE).remove(CALLER).remove(NUMBER).apply();
    }

    private static void cancel(Context c, AlarmManager manager, String id) {
        if (id == null) return;
        PendingIntent old = operation(c, id, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_ONE_SHOT);
        if (old != null) {
            manager.cancel(old);
            old.cancel();
        }
    }

    static String arm(Context c, long tappedAt) { return arm(c, new Protocol.Request(tappedAt, null, null)); }

    static synchronized String arm(Context c, Protocol.Request request) {
        long tappedAt = request.at;
        SharedPreferences p = prefs(c);
        AlarmManager manager = c.getSystemService(AlarmManager.class);
        String previous = prefs(c).getString(KEY, null);
        if (tappedAt == 0) {
            clear(c);
            cancel(c, manager, previous);
            return Protocol.CANCELLED;
        }
        long delay = Protocol.remaining(tappedAt, System.currentTimeMillis());
        if (delay < 0) return Protocol.CLOCK_ERROR;
        if (Session.active(c)) return Protocol.BUSY;
        if (request.name != null && !Protocol.validCaller(request.name,request.number)) return Protocol.INVALID;
        if (!Settings.canDrawOverlays(c) || !exact(c)) return "폰 권한 확인";

        String next = UUID.randomUUID().toString();
        long due = SystemClock.elapsedRealtime() + delay;
        PendingIntent op = operation(c, next, PendingIntent.FLAG_ONE_SHOT);
        try {
            manager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, due, op);
        } catch (SecurityException e) {
            op.cancel();
            return "알람 권한 확인";
        }
        String name = request.name == null ? p.getString("name", Main.DEFAULT_NAME) : request.name;
        String number = request.name == null ? p.getString("number", "") : request.number;
        p.edit().putString(KEY, next).putLong(DUE, due).putString(CALLER,name).putString(NUMBER,number).apply();
        cancel(c, manager, previous);
        return Protocol.OK;
    }

    @Override public void onReceive(Context c, Intent intent) {
        synchronized (Alarm.class) {
            String current = prefs(c).getString(KEY, null);
            if (current == null || !current.equals(intent.getAction())) return;
            long late = SystemClock.elapsedRealtime() - prefs(c).getLong(DUE, 0);
            SharedPreferences p = prefs(c);
            String name = p.getString(CALLER,p.getString("name",Main.DEFAULT_NAME));
            String number = p.getString(NUMBER,p.getString("number",""));
            clear(c);
            if (late >= 0 && late <= LATE_LIMIT_MS && !Session.active(c) && Settings.canDrawOverlays(c)) {
                Incoming.start(c,name,number);
            }
        }
    }
}
