package com.pigeontechies.screenrecorder;

import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.os.Build;

public class RecorderTileService extends TileService {
    @Override public void onStartListening() {
        super.onStartListening();
        updateState();
    }

    @Override public void onClick() {
        super.onClick();

        boolean active = getSharedPreferences(
            ScreenRecorderService.PREFS, MODE_PRIVATE)
            .getBoolean(ScreenRecorderService.KEY_RECORDING, false);

        if (active) {
            Intent stop = new Intent(this, ScreenRecorderService.class);
            stop.setAction(ScreenRecorderService.ACTION_STOP);
            startService(stop);
        } else {
            Intent launch = new Intent(this, MainActivity.class);
            launch.setAction(MainActivity.ACTION_START_FROM_TILE);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivityAndCollapse(launch);
        }
        updateState();
    }

    static void refresh(android.content.Context context) {
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                requestListeningState(context,
                    new android.content.ComponentName(context, RecorderTileService.class));
            } catch (Exception ignored) {}
        }
    }

    private void updateState() {
        Tile tile = getQsTile();
        if (tile == null) return;
        boolean active = getSharedPreferences(
            ScreenRecorderService.PREFS, MODE_PRIVATE)
            .getBoolean(ScreenRecorderService.KEY_RECORDING, false);
        tile.setLabel(active ? "Stop Pigeon Recorder" : "Pigeon Recorder");
        tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.updateTile();
    }
}
