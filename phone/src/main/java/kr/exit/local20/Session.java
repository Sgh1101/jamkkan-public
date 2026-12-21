package kr.exit.local20;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;

/** Connected local simulation only. No background timer/process is required. */
final class Session {
    private Session() {}
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("connected_simulation", 0); }
    static int boot(Context c) { return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, -1); }
    static boolean active(Context c) {
        SharedPreferences p=prefs(c);
        if (!p.contains("id")) return false;
        long start=p.getLong("since",-1);
        if (start < 0 || start > SystemClock.elapsedRealtime() || p.getInt("boot",-2)!=boot(c)) {
            p.edit().clear().apply();
            return false;
        }
        return true;
    }
    static boolean owns(Context c,String id) { return id != null && id.equals(prefs(c).getString("id",null)); }
    static void begin(Context c,String id,String name,String phone,long since) {
        prefs(c).edit().clear().putString("id",id).putString("name",name).putString("number",phone)
            .putLong("since",since).putInt("boot",boot(c)).apply();
    }
    static void controls(Context c,String id,boolean speaker,boolean mute) {
        if (owns(c,id)) prefs(c).edit().putBoolean("speaker",speaker).putBoolean("muted",mute).apply();
    }
    static void end(Context c,String id) { if (owns(c,id)) prefs(c).edit().clear().apply(); }
}
