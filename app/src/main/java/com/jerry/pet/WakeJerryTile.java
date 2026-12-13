package com.jerry.pet;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** A tap is a user gesture; open an activity before starting microphone capture. */
public final class WakeJerryTile extends TileService {
    @Override public void onStartListening() {
        Tile tile = getQsTile();
        if (tile == null) return;
        tile.setLabel("Wake Jarvis");
        tile.setIcon(android.graphics.drawable.Icon.createWithResource(this,R.drawable.ic_wake_jarvis));
        tile.setState(Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        if (isLocked()) unlockAndRun(this::wake);
        else wake();
    }

    @SuppressWarnings("deprecation")
    private void wake() {
        Intent request = WakeJerryActivity.launch(this);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 405, request,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        } else {
            startActivityAndCollapse(request);
        }
    }
}
