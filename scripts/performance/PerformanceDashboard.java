package com.craftstudio.cslauncher.game;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import java.util.Locale;

public final class PerformanceDashboard {
    private static final int BG = Color.rgb(9, 7, 17);
    private static final int PANEL = Color.rgb(23, 16, 34);
    private static final int PURPLE = Color.rgb(194, 103, 255);
    private static final int PINK = Color.rgb(255, 91, 190);
    private static final int WHITE = Color.rgb(246, 239, 255);
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    private PerformanceDashboard() {}

    public static void show(final Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        final LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(activity, 13), dp(activity, 12), dp(activity, 13), dp(activity, 10));
        root.setBackground(round(BG, PURPLE, dp(activity, 2), dp(activity, 22)));

        TextView heading = text(activity, "COLD LAUNCHER", 18, WHITE, true);
        root.addView(heading);
        TextView sub = text(activity, "PERFORMANCE CENTER  •  LIVE DEVICE MONITOR", 9, 0xFFD3A9F2, true);
        sub.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams subLp = params(-1, -2);
        subLp.topMargin = dp(activity, 3);
        root.addView(sub, subLp);

        LinearLayout metrics = new LinearLayout(activity);
        metrics.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams metricsLp = params(-1, -2);
        metricsLp.topMargin = dp(activity, 9);
        root.addView(metrics, metricsLp);

        TextView fps = metric(activity, "GAME FPS", "Renderer connection pending");
        TextView frame = metric(activity, "FRAME TIME", "Renderer connection pending");
        TextView ram = metric(activity, "RAM USAGE", "Reading…");
        TextView refresh = metric(activity, "DISPLAY REFRESH", "Reading…");
        TextView thermal = metric(activity, "THERMAL STATUS", "Reading…");
        TextView battery = metric(activity, "BATTERY TEMPERATURE", "Reading…");

        LinearLayout row1 = row(activity); row1.addView(fps, weight(activity)); row1.addView(frame, weight(activity));
        LinearLayout row2 = row(activity); row2.addView(ram, weight(activity)); row2.addView(refresh, weight(activity));
        LinearLayout row3 = row(activity); row3.addView(thermal, weight(activity)); row3.addView(battery, weight(activity));
        metrics.addView(row1); metrics.addView(row2); metrics.addView(row3);

        TextView modeTitle = text(activity, "PERFORMANCE PROFILE", 12, WHITE, true);
        LinearLayout.LayoutParams titleLp = params(-1, -2); titleLp.topMargin = dp(activity, 11);
        root.addView(modeTitle, titleLp);
        TextView note = text(activity, "Profiles are presets only until connected to game settings. No overclocking.", 9, 0xFFB9AFC4, false);
        root.addView(note);

        final TextView selected = text(activity, "CURRENT PROFILE: " + getMode(activity).toUpperCase(Locale.US), 11, 0xFFE4B9FF, true);
        LinearLayout.LayoutParams selectedLp = params(-1, -2); selectedLp.topMargin = dp(activity, 8);
        root.addView(selected, selectedLp);

        LinearLayout modes = row(activity);
        String[] names = {"ECO", "BALANCED", "PERFORMANCE", "TURBO"};
        for (final String name : names) {
            Button b = new Button(activity);
            b.setText(name);
            b.setTextSize(9);
            b.setAllCaps(false);
            b.setTextColor(WHITE);
            b.setPadding(dp(activity, 2), 0, dp(activity, 2), 0);
            b.setBackground(round(PANEL, name.equals(getMode(activity)) ? PINK : PURPLE, dp(activity, 1), dp(activity, 12)));
            b.setOnClickListener(v -> {
                activity.getSharedPreferences("cl_performance", Context.MODE_PRIVATE).edit().putString("profile", name.toLowerCase(Locale.US)).apply();
                selected.setText("CURRENT PROFILE: " + name);
                for (int i = 0; i < modes.getChildCount(); i++) {
                    View child = modes.getChildAt(i);
                    String label = ((Button) child).getText().toString().toUpperCase(Locale.US);
                    child.setBackground(round(PANEL, label.equals(name) ? PINK : PURPLE, dp(activity, 1), dp(activity, 12)));
                }
            });
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, dp(activity, 42), 1);
            bp.setMargins(dp(activity, 2), dp(activity, 8), dp(activity, 2), 0);
            modes.addView(b, bp);
        }
        root.addView(modes);

        TextView footer = text(activity, "FPS needs the game renderer hook. Device readings update live.", 8, 0xFFAA9BB8, false);
        LinearLayout.LayoutParams footerLp = params(-1, -2); footerLp.topMargin = dp(activity, 14);
        root.addView(footer, footerLp);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(root);

        final AlertDialog dialog = new AlertDialog.Builder(activity).create();
        dialog.setView(scroll, 0, 0, 0, 0);
        dialog.setOnShowListener(d -> {
            Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                w.setLayout(Math.min(activity.getResources().getDisplayMetrics().widthPixels - dp(activity, 40), dp(activity, 560)), (int)(activity.getResources().getDisplayMetrics().heightPixels * 0.78f));
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                WindowManager.LayoutParams a = w.getAttributes(); a.dimAmount = 0.72f; w.setAttributes(a);
            }
        });
        dialog.setOnDismissListener(d -> HANDLER.removeCallbacksAndMessages(dialog));
        dialog.show();

        final Runnable updater = new Runnable() {
            @Override public void run() {
                if (!dialog.isShowing() || activity.isFinishing()) return;
                ram.setText("RAM USAGE\n" + readRam(activity));
                refresh.setText("DISPLAY REFRESH\n" + readRefresh(activity));
                thermal.setText("THERMAL STATUS\n" + readThermal(activity));
                battery.setText("BATTERY TEMPERATURE\n" + readBatteryTemp(activity));
                HANDLER.postAtTime(this, dialog, android.os.SystemClock.uptimeMillis() + 1000);
            }
        };
        HANDLER.post(updater);
    }

    private static String getMode(Activity a) {
        return a.getSharedPreferences("cl_performance", Context.MODE_PRIVATE).getString("profile", "balanced");
    }
    private static String readRam(Activity a) {
        try {
            ActivityManager.MemoryInfo i = new ActivityManager.MemoryInfo();
            ((ActivityManager)a.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(i);
            long used = i.totalMem - i.availMem;
            return String.format(Locale.US, "%.1f / %.1f GB", used / 1073741824.0, i.totalMem / 1073741824.0);
        } catch (Throwable t) { return "Unavailable"; }
    }
    private static String readRefresh(Activity a) {
        try {
            WindowManager wm = (WindowManager)a.getSystemService(Context.WINDOW_SERVICE);
            return String.format(Locale.US, "%.0f Hz", wm.getDefaultDisplay().getRefreshRate());
        } catch (Throwable t) { return "Unavailable"; }
    }
    private static String readThermal(Activity a) {
        if (Build.VERSION.SDK_INT < 29) return "API not supported";
        try {
            PowerManager p = (PowerManager)a.getSystemService(Context.POWER_SERVICE);
            int s = p.getCurrentThermalStatus();
            String[] labels = {"Nominal", "Light", "Moderate", "Severe", "Critical", "Emergency", "Shutdown"};
            return labels[Math.max(0, Math.min(s, labels.length - 1))];
        } catch (Throwable t) { return "Unavailable"; }
    }
    private static String readBatteryTemp(Activity a) {
        try {
            Intent i = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return "Unavailable";
            int t = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
            return t < 0 ? "Unavailable" : String.format(Locale.US, "%.1f °C", t / 10.0);
        } catch (Throwable t) { return "Unavailable"; }
    }
    private static TextView metric(Activity a, String title, String value) {
        TextView v = text(a, title + "\n" + value, 12, WHITE, true);
        v.setPadding(dp(a, 9), dp(a, 7), dp(a, 7), dp(a, 7));
        v.setBackground(round(PANEL, 0xFF7540A1, dp(a, 1), dp(a, 12)));
        LinearLayout.LayoutParams p = params(-1, dp(a, 58));
        p.setMargins(dp(a, 3), dp(a, 3), dp(a, 3), dp(a, 3));
        v.setLayoutParams(p);
        return v;
    }
    private static LinearLayout row(Activity a) {
        LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams p = params(-1, -2); p.topMargin = dp(a, 2); l.setLayoutParams(p); return l;
    }
    private static LinearLayout.LayoutParams weight(Activity a) { return new LinearLayout.LayoutParams(0, dp(a, 58), 1); }
    private static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL); return t;
    }
    private static LinearLayout.LayoutParams params(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    private static int dp(Context c, float v) { return (int)(v * c.getResources().getDisplayMetrics().density + 0.5f); }
    private static GradientDrawable round(int color, int stroke, int width, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius);
        d.setStroke(width, stroke); return d;
    }
}
