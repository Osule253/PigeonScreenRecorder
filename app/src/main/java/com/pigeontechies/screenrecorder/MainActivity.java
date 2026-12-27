package com.pigeontechies.screenrecorder;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 4101;
    private MediaProjectionManager projectionManager;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        projectionManager = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        showDashboard();
        requestOverlayPermissionIfNeeded();
    }

    private void showDashboard() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(32, 48, 32, 32);
        page.setBackgroundColor(Color.rgb(8,8,8));
        page.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView brand = new TextView(this);
        brand.setText("PIGEON TECHIES");
        brand.setTextColor(Color.LTGRAY);
        brand.setTextSize(13);
        brand.setLetterSpacing(.25f);

        TextView title = new TextView(this);
        title.setText("Screen Recorder");
        title.setTextColor(Color.WHITE);
        title.setTextSize(29);
        title.setPadding(0, 24, 0, 8);

        TextView subtitle = new TextView(this);
        subtitle.setText("Capture your screen with floating controls.");
        subtitle.setTextColor(Color.GRAY);
        subtitle.setTextSize(14);

        Button record = new Button(this);
        record.setText("START RECORDING");
        record.setOnClickListener(v -> requestScreenCapture());

        Button overlay = new Button(this);
        overlay.setText("ENABLE FLOATING BUTTON");
        overlay.setOnClickListener(v -> openOverlaySettings());

        Button tile = new Button(this);
        tile.setText("ADD QUICK SETTINGS TILE");
        tile.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 24) {
                android.service.quicksettings.TileService.requestListeningState(
                    this, new android.content.ComponentName(this, RecorderTileService.class));
            }
            startActivity(new Intent(Settings.ACTION_QUICK_SETTINGS_SETTINGS));
        });

        page.addView(brand);
        page.addView(title);
        page.addView(subtitle);
        page.addView(record);
        page.addView(overlay);
        page.addView(tile);
        setContentView(page);
    }

    private void requestOverlayPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            // User can enable this later using the dashboard button.
        }
    }

    private void openOverlaySettings() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } else {
            startService(new Intent(this, FloatingControlService.class));
        }
    }

    private void requestScreenCapture() {
        startActivityForResult(projectionManager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE && resultCode == RESULT_OK && data != null) {
            Intent service = new Intent(this, ScreenRecorderService.class);
            service.putExtra(ScreenRecorderService.EXTRA_RESULT_CODE, resultCode);
            service.putExtra(ScreenRecorderService.EXTRA_DATA, data);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
            else startService(service);
            if (Settings.canDrawOverlays(this)) {
                startService(new Intent(this, FloatingControlService.class));
            }
        }
    }
}
