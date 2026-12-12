package com.craftstudio.cslauncher.game;

import android.app.Activity;
import android.content.Intent;
import net.kdt.pojavlaunch.services.RecorderConsentActivity;

/** Bridges the original APK's in-game menu to the recorder consent screen. */
public final class RecorderMenuEntry {
    private RecorderMenuEntry() {}
    public static void launch(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        activity.startActivity(new Intent(activity, RecorderConsentActivity.class));
    }
}
