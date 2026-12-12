package net.kdt.pojavlaunch.services;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

/** Small transparent consent trampoline for the APKTool-built original launcher. */
public final class RecorderConsentActivity extends Activity {
    private static final int REQUEST_CAPTURE = 982;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            MediaProjectionManager manager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            if (manager == null) throw new IllegalStateException("Screen recording is not available");
            startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
        } catch (Throwable error) {
            Log.e("ColdScreenRecorder", "Unable to request capture permission", error);
            Toast.makeText(this, "Recorder unavailable: " + error.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CAPTURE) return;
        if (resultCode == RESULT_OK && data != null) {
            Intent start = new Intent(this, ScreenRecorderService.class);
            start.setAction(ScreenRecorderService.ACTION_START);
            start.putExtra(ScreenRecorderService.EXTRA_RESULT_CODE, resultCode);
            start.putExtra(ScreenRecorderService.EXTRA_RESULT_DATA, data);
            try {
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(start);
                else startService(start);
                Toast.makeText(this, "Recording started. Use the notification to stop.", Toast.LENGTH_LONG).show();
            } catch (Throwable error) {
                Log.e("ColdScreenRecorder", "Unable to start recording", error);
                Toast.makeText(this, "Could not start recording: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, "Screen recording permission cancelled.", Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
