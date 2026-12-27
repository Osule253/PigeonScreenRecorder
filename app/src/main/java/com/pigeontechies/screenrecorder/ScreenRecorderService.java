package com.pigeontechies.screenrecorder;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.provider.MediaStore;
import android.content.ContentValues;
import android.net.Uri;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ScreenRecorderService extends Service {
    public static final String EXTRA_RESULT_CODE = "result_code";
    public static final String EXTRA_DATA = "projection_data";
    public static final String ACTION_STOP = "com.pigeontechies.screenrecorder.STOP";
    static final String PREFS = "pigeon_recorder_state";
    static final String KEY_RECORDING = "recording";
    private static final String CHANNEL = "pigeon_recording";
    private MediaProjection projection;
    private MediaProjection.Callback projectionCallback;
    private VirtualDisplay virtualDisplay;
    private MediaRecorder recorder;
    private ParcelFileDescriptor outputDescriptor;
    private Uri outputUri;
    private boolean recording, stopping;

    @Override public void onCreate() { super.onCreate(); createChannel(); }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopRecording(); return START_NOT_STICKY;
        }
        if (recording) return START_NOT_STICKY;
        if (intent == null || !intent.hasExtra(EXTRA_DATA)) { stopSelf(startId); return START_NOT_STICKY; }
        try {
            int code = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED);
            Intent data;
            if (Build.VERSION.SDK_INT >= 33) data = intent.getParcelableExtra(EXTRA_DATA, Intent.class);
            else data = intent.getParcelableExtra(EXTRA_DATA);
            if (code != Activity.RESULT_OK || data == null) throw new IllegalArgumentException("Screen capture permission was not granted");
            if (Build.VERSION.SDK_INT >= 29) {
                int types = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION | ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
                startForeground(7, buildNotification(), types);
            } else startForeground(7, buildNotification());
            MediaProjectionManager manager = (MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);
            if (manager == null) throw new IllegalStateException("Screen capture is unavailable");
            projection = manager.getMediaProjection(code, data);
            if (projection == null) throw new IllegalStateException("Could not create screen capture session");
            projectionCallback = new MediaProjection.Callback() {
                @Override public void onStop() { stopRecording(); }
            };
            projection.registerCallback(projectionCallback, new Handler(Looper.getMainLooper()));
            startCapture();
            recording = true;
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_RECORDING, true).apply();
            RecorderTileService.refresh(this);
        } catch (Exception e) {
            android.util.Log.e("PigeonRecorder", "Unable to start recording", e);
            stopRecording();
        }
        return START_NOT_STICKY;
    }

    private void startCapture() throws Exception {
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        if (wm == null) throw new IllegalStateException("Display service unavailable");
        wm.getDefaultDisplay().getRealMetrics(metrics);
        int width = metrics.widthPixels & ~1, height = metrics.heightPixels & ~1;
        if (width < 2 || height < 2) throw new IllegalStateException("Invalid screen dimensions");
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        ContentValues values = new ContentValues();
        values.put(MediaStore.Video.Media.DISPLAY_NAME, "Pigeon_" + stamp + ".mp4");
        values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
        values.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Pigeon Screen Recorder");
        values.put(MediaStore.Video.Media.IS_PENDING, 1);
        outputUri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
        if (outputUri == null) throw new IllegalStateException("Could not create video in Movies folder");
        outputDescriptor = getContentResolver().openFileDescriptor(outputUri, "w");
        if (outputDescriptor == null) throw new IllegalStateException("Could not open output video file");
        recorder = new MediaRecorder();
        recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setOutputFile(outputDescriptor.getFileDescriptor());
        recorder.setVideoSize(width, height);
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        recorder.setVideoFrameRate(30);
        recorder.setVideoEncodingBitRate(6_000_000);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
        recorder.setAudioSamplingRate(48000);
        recorder.setAudioEncodingBitRate(128000);
        recorder.prepare();
        virtualDisplay = projection.createVirtualDisplay("PigeonScreenRecorder", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, recorder.getSurface(), null, null);
        if (virtualDisplay == null) throw new IllegalStateException("Could not create screen display");
        recorder.start();
    }

    private Notification buildNotification() {
        Intent stop = new Intent(this, ScreenRecorderService.class).setAction(ACTION_STOP);
        PendingIntent pi = PendingIntent.getService(this, 8, stop, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL).setContentTitle("Pigeon Screen Recorder")
            .setContentText("Screen recording is active").setSmallIcon(R.drawable.ic_recorder).setOngoing(true)
            .addAction(new Notification.Action.Builder(null, "STOP", pi).build()).build();
    }
    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "Screen recording", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(c);
        }
    }
    private void stopRecording() {
        if (stopping) return;
        stopping = true;
        boolean completed = recording;
        if (recording && recorder != null) {
            try {
                recorder.stop();
            } catch (RuntimeException e) {
                completed = false;
                android.util.Log.w("PigeonRecorder", "Recording ended before a valid file was produced", e);
            }
        }
        recording = false;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_RECORDING, false).apply();
        if (virtualDisplay != null) { try { virtualDisplay.release(); } catch (Exception ignored) {} virtualDisplay = null; }
        if (recorder != null) { try { recorder.reset(); } catch (Exception ignored) {} try { recorder.release(); } catch (Exception ignored) {} recorder = null; }
        if (outputDescriptor != null) {
            try { outputDescriptor.close(); } catch (Exception ignored) {}
            outputDescriptor = null;
        }
        if (outputUri != null) {
            try {
                if (completed) {
                    ContentValues published = new ContentValues();
                    published.put(MediaStore.Video.Media.IS_PENDING, 0);
                    getContentResolver().update(outputUri, published, null, null);
                } else {
                    getContentResolver().delete(outputUri, null, null);
                }
            } catch (Exception e) {
                android.util.Log.e("PigeonRecorder", "Could not finalize saved video", e);
            }
            outputUri = null;
        }
        if (projection != null) {
            MediaProjection old = projection; projection = null;
            try { if (projectionCallback != null) old.unregisterCallback(projectionCallback); } catch (Exception ignored) {}
            projectionCallback = null;
            try { old.stop(); } catch (Exception ignored) {}
        }
        try { stopForeground(true); } catch (Exception ignored) {}
        RecorderTileService.refresh(this);
        stopSelf();
    }
    @Override public void onDestroy() { if (!stopping) stopRecording(); super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
