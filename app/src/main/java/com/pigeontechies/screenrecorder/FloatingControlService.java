package com.pigeontechies.screenrecorder;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.*;
import android.widget.*;

public class FloatingControlService extends Service {
    private WindowManager windowManager;
    private View bubble;
    private WindowManager.LayoutParams params;

    @Override public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) {
            stopSelf(); return;
        }
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        TextView button = new TextView(this);
        button.setText("●");
        button.setTextSize(25);
        button.setTextColor(0xFFFFFFFF);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundColor(0xDD222222);
        button.setOnClickListener(v -> showControls());

        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        // FLAG_SECURE asks Android not to include this overlay in screenshots/captures.
        // Verify on target devices; some OEM capture implementations may behave differently.
        params = new WindowManager.LayoutParams(
            58, 58, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
            WindowManager.LayoutParams.FLAG_SECURE,
            PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 20; params.y = 220;
        bubble = button;
        windowManager.addView(bubble, params);
    }

    private void showControls() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(18, 12, 18, 12);
        panel.setBackgroundColor(0xEE171717);

        Button stop = new Button(this);
        stop.setText("STOP RECORDING");
        stop.setOnClickListener(v -> {
            Intent i = new Intent(this, ScreenRecorderService.class);
            i.setAction(ScreenRecorderService.ACTION_STOP);
            startService(i);
            stopSelf();
        });
        Button close = new Button(this);
        close.setText("CLOSE");
        close.setOnClickListener(v -> {
            try { windowManager.removeView(panel); } catch (Exception ignored) {}
        });
        panel.addView(stop);
        panel.addView(close);

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_SECURE,
            PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END;
        p.x = 20; p.y = 290;
        windowManager.addView(panel, p);
    }

    @Override public void onDestroy() {
        try { if (bubble != null) windowManager.removeView(bubble); } catch (Exception ignored) {}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
