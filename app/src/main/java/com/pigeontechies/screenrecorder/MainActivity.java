package com.pigeontechies.screenrecorder;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.content.ComponentName;
import android.app.StatusBarManager;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 4101;
    private static final int REQUEST_MIC = 4102;
    private MediaProjectionManager projectionManager;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        projectionManager = (MediaProjectionManager)getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        showDashboard();
    }
    private void showDashboard() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL); page.setPadding(32, 48, 32, 32);
        page.setBackgroundColor(Color.rgb(8,8,8)); page.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView brand = new TextView(this); brand.setText("PIGEON TECHIES"); brand.setTextColor(Color.LTGRAY); brand.setTextSize(13); brand.setLetterSpacing(.25f);
        TextView title = new TextView(this); title.setText("Screen Recorder"); title.setTextColor(Color.WHITE); title.setTextSize(29); title.setPadding(0,24,0,8);
        TextView subtitle = new TextView(this); subtitle.setText("Capture your screen with floating controls."); subtitle.setTextColor(Color.GRAY); subtitle.setTextSize(14);
        Button record = new Button(this); record.setText("START RECORDING"); record.setOnClickListener(v -> beginRecording());
        Button overlay = new Button(this); overlay.setText("ENABLE FLOATING BUTTON"); overlay.setOnClickListener(v -> openOverlaySettings());
        Button tile = new Button(this);
        tile.setText("ADD QUICK SETTINGS TILE");
        tile.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33) {
                getSystemService(StatusBarManager.class).requestAddTileService(
                    this,
                    new ComponentName(this, RecorderTileService.class),
                    "Pigeon Recorder",
                    Icon.createWithResource(this, R.drawable.ic_recorder),
                    getMainExecutor(),
                    result -> showMessage("Check Quick Settings to confirm the tile was added.")
                );
            } else {
                showMessage("Open Quick Settings, tap Edit, then add Pigeon Recorder.");
            }
        });
        page.addView(brand); page.addView(title); page.addView(subtitle); page.addView(record); page.addView(overlay); page.addView(tile);
        setContentView(page);
    }
    private void beginRecording() {
        if (projectionManager == null) { showMessage("Screen recording is not supported on this device."); return; }
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, REQUEST_MIC); return;
        }
        requestCaptureConsent();
    }
    private void requestCaptureConsent() { startActivityForResult(projectionManager.createScreenCaptureIntent(), REQUEST_CAPTURE); }
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_MIC && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) requestCaptureConsent();
        else if (requestCode == REQUEST_MIC) showMessage("Microphone permission is required for recording with sound.");
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE && resultCode == RESULT_OK && data != null) {
            Intent service = new Intent(this, ScreenRecorderService.class);
            service.putExtra(ScreenRecorderService.EXTRA_RESULT_CODE, resultCode); service.putExtra(ScreenRecorderService.EXTRA_DATA, data);
            try {
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(service); else startService(service);
                if (Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(this)) startService(new Intent(this, FloatingControlService.class));
            } catch (Exception e) { showMessage("Could not start recording. Check app permissions and try again."); }
        }
    }
    private void openOverlaySettings() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())); startActivity(i);
        } else startService(new Intent(this, FloatingControlService.class));
    }
    private void showMessage(String message) {
        new android.app.AlertDialog.Builder(this).setMessage(message).setPositiveButton("OK", null).show();
    }
}
