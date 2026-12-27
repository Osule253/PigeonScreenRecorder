package com.pigeontechies.screenrecorder;

import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class RecorderTileService extends TileService {
    @Override public void onClick() {
        super.onClick();
        Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivityAndCollapse(launch);
        }
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setLabel("Pigeon Recorder");
            tile.setState(Tile.STATE_INACTIVE);
            tile.updateTile();
        }
    }
}
