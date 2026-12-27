package com.pigeontechies.screenrecorder;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 4101;
    private static final int REQUEST_MIC = 4102;
    private LinearLayout content;
    private final int bg = Color.rgb(5,5,5);
    private final int panel = Color.rgb(24,24,24);
    private final int silver = Color.rgb(205,205,205);
    private final int white = Color.WHITE;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildScreen();
        if (ScreenRecorderService.ACTION_STOP.equals(getIntent().getAction())) {
            Intent stop = new Intent(this, ScreenRecorderService.class);
            stop.setAction(ScreenRecorderService.ACTION_STOP);
            startService(stop);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (content != null) refreshRecordings();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (ScreenRecorderService.ACTION_STOP.equals(intent.getAction())) {
            Intent stop = new Intent(this, ScreenRecorderService.class);
            stop.setAction(ScreenRecorderService.ACTION_STOP);
            startService(stop);
        }
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(24);
        d.setStroke(1, stroke);
        return d;
    }

    private Button button(String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setTextColor(white);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setBackground(shape(panel, silver));
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(22, 28, 22, 28);
        scroll.addView(content);

        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView emblem = text("◈", 42, silver, true);
        brand.addView(emblem);
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(14,0,0,0);
        names.addView(text("PIGEON", 14, silver, true));
        names.addView(text("SCREEN RECORDER", 23, white, true));
        names.addView(text("RECORD  •  SAVE  •  SHARE", 11, silver, false));
        brand.addView(names);
        content.addView(brand);

        TextView heading = text("Screen Recording", 25, white, true);
        heading.setPadding(0,34,0,6);
        content.addView(heading);
        content.addView(text("Capture what is happening on your screen.", 14, silver, false));

        Button start = button("●   START RECORDING", this::beginRecording);
        start.setTextSize(18);
        start.setBackground(shape(Color.rgb(38,38,38), white));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, 66);
        sp.setMargins(0,28,0,10);
        content.addView(start, sp);

        Button stop = button("■   STOP RECORDING", () -> {
            Intent i = new Intent(this, ScreenRecorderService.class);
            i.setAction(ScreenRecorderService.ACTION_STOP);
            startService(i);
            Toast.makeText(this, "Stopping recording…", Toast.LENGTH_SHORT).show();
        });
        content.addView(stop, new LinearLayout.LayoutParams(-1,58));

        LinearLayout tileRow = new LinearLayout(this);
        tileRow.setPadding(0,16,0,24);
        Button tile = button("ADD QUICK SETTINGS TILE", this::requestTile);
        tileRow.addView(tile, new LinearLayout.LayoutParams(-1,52));
        content.addView(tileRow);

        View line = new View(this);
        line.setBackgroundColor(Color.DKGRAY);
        content.addView(line, new LinearLayout.LayoutParams(-1,1));

        LinearLayout headingRow = new LinearLayout(this);
        headingRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView library = text("My Recordings", 21, white, true);
        headingRow.addView(library, new LinearLayout.LayoutParams(0,-2,1));
        Button refresh = button("REFRESH", this::refreshRecordings);
        headingRow.addView(refresh, new LinearLayout.LayoutParams(-2,48));
        headingRow.setPadding(0,20,0,12);
        content.addView(headingRow);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setTag("recording_list");
        content.addView(list);
        refreshRecordings();
        setContentView(scroll);
    }

    private void beginRecording() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, REQUEST_MIC);
            return;
        }
        requestCaptureConsent();
    }

    private void requestCaptureConsent() {
        android.media.projection.MediaProjectionManager manager =
            (android.media.projection.MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
        if (manager == null) {
            Toast.makeText(this, "Screen recording is unavailable.", Toast.LENGTH_LONG).show();
            return;
        }
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_MIC && results.length > 0 &&
                results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestCaptureConsent();
        } else if (requestCode == REQUEST_MIC) {
            Toast.makeText(this, "Microphone permission is required.", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE && resultCode == RESULT_OK && data != null) {
            Intent service = new Intent(this, ScreenRecorderService.class);
            service.putExtra(ScreenRecorderService.EXTRA_RESULT_CODE, resultCode);
            service.putExtra(ScreenRecorderService.EXTRA_DATA, data);
            try {
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
                else startService(service);
                Toast.makeText(this, "Recording started.", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Could not start recording: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void requestTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                getSystemService(android.app.StatusBarManager.class).requestAddTileService(
                    new ComponentName(this, RecorderTileService.class),
                    "Pigeon Recorder",
                    android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_recorder),
                    getMainExecutor(),
                    result -> Toast.makeText(this, "Check Quick Settings to add Pigeon Recorder.", Toast.LENGTH_LONG).show()
                );
            } catch (Exception e) {
                Toast.makeText(this, "Open Quick Settings, tap Edit, then add Pigeon Recorder.", Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, "Open Quick Settings, tap Edit, then add Pigeon Recorder.", Toast.LENGTH_LONG).show();
        }
    }

    private void refreshRecordings() {
        if (content == null) return;
        LinearLayout list = (LinearLayout) content.findViewWithTag("recording_list");
        if (list == null) return;
        list.removeAllViews();

        String[] projection = {
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE
        };
        String selection = MediaStore.Video.Media.RELATIVE_PATH + "=?";
        String[] args = {"Movies/Pigeon Screen Recorder/"};

        try (Cursor c = getContentResolver().query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection, selection, args,
                MediaStore.Video.Media.DATE_ADDED + " DESC")) {
            if (c == null || c.getCount() == 0) {
                TextView empty = text("No recordings yet. Start recording to see your videos here.",
                    14, silver, false);
                empty.setPadding(8,24,8,24);
                list.addView(empty);
                return;
            }
            while (c.moveToNext()) {
                long id = c.getLong(0);
                String name = c.getString(1);
                long date = c.getLong(2);
                long duration = c.getLong(3);
                long size = c.getLong(4);
                Uri uri = Uri.withAppendedPath(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI, String.valueOf(id));
                addRecordingCard(list, name, date, duration, size, uri);
            }
        } catch (Exception e) {
            TextView error = text("Could not load recordings: " + e.getMessage(), 13, silver, false);
            list.addView(error);
        }
    }

    private String time(long ms) {
        long seconds = ms / 1000;
        return String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60);
    }

    private void addRecordingCard(LinearLayout list, String name, long date,
                                  long duration, long size, Uri uri) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16,14,16,14);
        card.setBackground(shape(panel, Color.DKGRAY));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1,-2);
        cp.setMargins(0,0,0,12);
        list.addView(card, cp);

        card.addView(text(name, 15, white, true));
        String when = new SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
                .format(new Date(date * 1000));
        card.addView(text(when + "   •   " + time(duration) + "   •   " +
                String.format(Locale.US, "%.1f MB", size / 1048576.0),
                12, silver, false));

        LinearLayout actions = new LinearLayout(this);
        actions.setPadding(0,10,0,0);
        Button play = button("PLAY", () -> openVideo(uri));
        Button share = button("SHARE", () -> shareVideo(uri));
        Button delete = button("DELETE", () -> confirmDelete(uri));
        actions.addView(play, new LinearLayout.LayoutParams(0,48,1));
        actions.addView(share, new LinearLayout.LayoutParams(0,48,1));
        actions.addView(delete, new LinearLayout.LayoutParams(0,48,1));
        card.addView(actions);
    }

    private void openVideo(Uri uri) {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "video/mp4");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, "No video player found.", Toast.LENGTH_SHORT).show(); }
    }

    private void shareVideo(Uri uri) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("video/mp4");
        i.putExtra(Intent.EXTRA_STREAM, uri);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(i, "Share recording"));
    }

    private void confirmDelete(Uri uri) {
        new AlertDialog.Builder(this)
            .setTitle("Delete recording?")
            .setMessage("This video will be permanently deleted.")
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("DELETE", (d,w) -> {
                getContentResolver().delete(uri, null, null);
                refreshRecordings();
            }).show();
    }
}
