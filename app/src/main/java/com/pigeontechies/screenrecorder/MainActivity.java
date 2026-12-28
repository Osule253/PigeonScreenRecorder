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
    public static final String ACTION_START_FROM_TILE = "com.pigeontechies.screenrecorder.START_FROM_TILE";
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
        } else if (ACTION_START_FROM_TILE.equals(getIntent().getAction())) {
            beginRecording();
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
        } else if (ACTION_START_FROM_TILE.equals(intent.getAction())) {
            beginRecording();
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
        b.setText(label);
        b.setTextColor(white);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(true);
        b.setMinHeight(58);
        b.setMinimumHeight(58);
        b.setPadding(14, 10, 14, 10);
        b.setBackground(shape(Color.rgb(27,27,27), Color.rgb(115,115,115)));
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private TextView label(String value, int size, int color) {
        TextView t = text(value, size, color, true);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bg);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(22, 42, 22, 30);
        scroll.addView(content);

        // Brand header
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setPadding(2, 8, 2, 22);

        ImageView brandLogo = new ImageView(this);
        brandLogo.setImageResource(R.drawable.pigeon_user_icon);
        brandLogo.setContentDescription("Pigeon Screen Recorder logo");
        brandLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams logoParams =
                new LinearLayout.LayoutParams(112, 112);
        logoParams.setMargins(0, 0, 0, 14);
        brand.addView(brandLogo, logoParams);

        TextView brandName = text("P I G E O N   T E C H I E S", 12, silver, true);
        brandName.setLetterSpacing(0.12f);
        brand.addView(brandName);

        TextView title = text("SCREEN RECORDER", 27, white, true);
        title.setLetterSpacing(0.015f);
        title.setPadding(0, 5, 0, 3);
        brand.addView(title);

        brand.addView(text("RECORD  /  SAVE  /  SHARE", 11,
                Color.rgb(150,150,150), false));
        content.addView(brand);

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(65,65,65));
        content.addView(divider, new LinearLayout.LayoutParams(-1, 1));

        // Main recording panel
        LinearLayout recorderCard = new LinearLayout(this);
        recorderCard.setOrientation(LinearLayout.VERTICAL);
        recorderCard.setPadding(20, 20, 20, 20);
        recorderCard.setBackground(shape(Color.rgb(19,19,19),
                Color.rgb(90,90,90)));

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView status = text("●  RECORDER READY", 11,
                Color.rgb(190,190,190), true);
        status.setLetterSpacing(0.06f);
        statusRow.addView(status, new LinearLayout.LayoutParams(0, -2, 1));

        TextView edition = text("BLACK EDITION", 10,
                Color.rgb(130,130,130), true);
        statusRow.addView(edition);
        recorderCard.addView(statusRow);

        TextView heading = text("Screen recording", 24, white, true);
        heading.setPadding(0, 22, 0, 5);
        recorderCard.addView(heading);

        recorderCard.addView(text(
                "Capture your screen in high quality.",
                13, Color.rgb(165,165,165), false));

        Button start = button("●    START RECORDING", this::beginRecording);
        start.setTextSize(16);
        start.setTextColor(Color.BLACK);
        start.setBackground(shape(Color.rgb(220,220,220),
                Color.WHITE));
        LinearLayout.LayoutParams startParams =
                new LinearLayout.LayoutParams(-1, 64);
        startParams.setMargins(0, 24, 0, 10);
        recorderCard.addView(start, startParams);

        Button stop = button("■    STOP RECORDING", () -> {
            Intent i = new Intent(this, ScreenRecorderService.class);
            i.setAction(ScreenRecorderService.ACTION_STOP);
            startService(i);
            Toast.makeText(this, "Stopping recording…",
                    Toast.LENGTH_SHORT).show();
        });
        recorderCard.addView(stop,
                new LinearLayout.LayoutParams(-1, 58));

        content.addView(recorderCard);
        LinearLayout.LayoutParams cardParams =
                (LinearLayout.LayoutParams) recorderCard.getLayoutParams();
        cardParams.setMargins(0, 22, 0, 18);
        recorderCard.setLayoutParams(cardParams);

        // Quick Settings
        LinearLayout quickCard = new LinearLayout(this);
        quickCard.setOrientation(LinearLayout.HORIZONTAL);
        quickCard.setGravity(Gravity.CENTER_VERTICAL);
        quickCard.setPadding(16, 12, 16, 12);
        quickCard.setBackground(shape(Color.rgb(15,15,15),
                Color.rgb(65,65,65)));

        LinearLayout quickText = new LinearLayout(this);
        quickText.setOrientation(LinearLayout.VERTICAL);
        quickText.addView(text("QUICK SETTINGS", 13, white, true));
        quickText.addView(text("Add the recorder to your phone's tile bar.",
                11, Color.rgb(155,155,155), false));
        quickCard.addView(quickText,
                new LinearLayout.LayoutParams(0, -2, 1));

        Button tile = button("ADD TILE", this::requestTile);
        quickCard.addView(tile,
                new LinearLayout.LayoutParams(-2, 52));
        content.addView(quickCard);

        // Recordings heading
        LinearLayout headingRow = new LinearLayout(this);
        headingRow.setGravity(Gravity.CENTER_VERTICAL);
        headingRow.setPadding(0, 28, 0, 14);

        TextView library = text("MY RECORDINGS", 18, white, true);
        library.setLetterSpacing(0.025f);
        headingRow.addView(library,
                new LinearLayout.LayoutParams(0, -2, 1));

        Button refresh = button("REFRESH", this::refreshRecordings);
        headingRow.addView(refresh,
                new LinearLayout.LayoutParams(-2, 48));
        content.addView(headingRow);

        View libraryDivider = new View(this);
        libraryDivider.setBackgroundColor(Color.rgb(65,65,65));
        content.addView(libraryDivider,
                new LinearLayout.LayoutParams(-1, 1));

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
