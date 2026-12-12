package com.lockclock;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextClock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends Activity {
    // Секретный код: 2 тапа, пауза, 2 тапа, пауза, 8 тапов
    private static final List<Integer> CODE = Arrays.asList(2, 2, 8);
    private static final long IN_GROUP_MS = 700;
    private static final long GROUP_GAP_MS = 2500;

    private final Handler handler = new Handler();
    private final List<Integer> groups = new ArrayList<>();
    private int count = 0;
    private long last = 0;

    private final Runnable evaluate = new Runnable() {
        @Override public void run() {
            if (count > 0) groups.add(count);
            boolean ok = groups.equals(CODE);
            groups.clear();
            count = 0;
            if (ok) {
                getSharedPreferences("lock", Context.MODE_PRIVATE)
                        .edit().putBoolean("active", false).commit();
                try { stopLockTask(); } catch (Exception ignored) {}
                finish();
            }
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getSharedPreferences("lock", Context.MODE_PRIVATE)
                .edit().putBoolean("active", true).commit();

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 0.03f;
        getWindow().setAttributes(lp);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        TextClock clock = new TextClock(this);
        clock.setFormat24Hour("HH:mm:ss");
        clock.setFormat12Hour("HH:mm:ss");
        clock.setTextColor(Color.rgb(150, 150, 150));
        clock.setTextSize(48);
        clock.setGravity(Gravity.CENTER);
        root.addView(clock, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        root.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) onTap();
            return true;
        });
        setContentView(root);
        hideBars();
    }

    private void onTap() {
        long now = System.currentTimeMillis();
        long gap = now - last;
        last = now;
        if (count == 0 && groups.isEmpty()) {
            count = 1;
        } else if (gap < IN_GROUP_MS) {
            count++;
        } else if (gap < GROUP_GAP_MS) {
            groups.add(count);
            count = 1;
        } else {
            groups.clear();
            count = 1;
        }
        handler.removeCallbacks(evaluate);
        handler.postDelayed(evaluate, GROUP_GAP_MS);
    }

    private void hideBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override protected void onResume() {
        super.onResume();
        hideBars();
        try { startLockTask(); } catch (Exception ignored) {}
    }

    @Override public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) hideBars();
    }

    @Override public void onBackPressed() { }
}
