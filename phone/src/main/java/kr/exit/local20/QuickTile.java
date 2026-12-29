package kr.exit.local20;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick Settings button: one tap books the call, a second tap cancels it. */
public class QuickTile extends TileService {
    @Override public void onStartListening() { show(); }

    @Override public void onClick() {
        if (Alarm.remaining(this) > 0) Alarm.arm(this, 0);
        else if (!Protocol.OK.equals(Alarm.armChosen(this))) open();
        show();
    }

    /** Booking was refused (missing permission or a call in progress); the app screen explains why. */
    @SuppressLint("StartActivityAndCollapseDeprecated")
    @SuppressWarnings("deprecation")
    void open() {
        Intent app = new Intent(this, Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= 34)
            startActivityAndCollapse(PendingIntent.getActivity(this, 2, app, PendingIntent.FLAG_IMMUTABLE));
        else startActivityAndCollapse(app);
    }

    private void show() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean pending = Alarm.remaining(this) > 0;
        String state = pending ? "예약됨 · 눌러서 취소" : Alarm.delayLabel(Alarm.chosenDelay(this)) + " 뒤 전화";
        tile.setState(pending ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setSubtitle(state);
        tile.setStateDescription(state);
        tile.updateTile();
    }
}
