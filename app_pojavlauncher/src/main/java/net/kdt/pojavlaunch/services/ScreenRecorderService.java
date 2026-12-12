package net.kdt.pojavlaunch.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Point;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import androidx.annotation.Nullable;

import java.io.File;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * First-stage screen recording engine. Captures the game display to an AVC MP4.
 * Audio capture and the in-game floating control are added in later stages.
 */
public final class ScreenRecorderService extends Service {
    public static final String ACTION_START = "net.kdt.pojavlaunch.recorder.START";
    public static final String ACTION_STOP = "net.kdt.pojavlaunch.recorder.STOP";
    public static final String EXTRA_RESULT_CODE = "projection_result_code";
    public static final String EXTRA_RESULT_DATA = "projection_result_data";
    private static final String CHANNEL_ID = "cold_screen_recorder";
    private static final int NOTIFICATION_ID = 7814;
    private final AtomicBoolean stopping = new AtomicBoolean(false);

    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private MediaCodec encoder;
    private MediaMuxer muxer;
    private Thread drainThread;
    private volatile boolean running;
    private boolean muxerStarted;
    private int videoTrack = -1;
    private File outputFile;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;
        if (ACTION_STOP.equals(intent.getAction())) {
            stopCapture();
            return START_NOT_STICKY;
        }
        if (!ACTION_START.equals(intent.getAction())) return START_NOT_STICKY;
        try {
            startForegroundCompat();
            int resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0);
            Intent resultData = getResultData(intent);
            if (resultData == null || resultCode == 0) throw new IllegalArgumentException("Screen capture permission was not supplied");
            MediaProjectionManager manager = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            projection = manager.getMediaProjection(resultCode, resultData);
            if (projection == null) throw new IllegalStateException("Screen capture permission expired");
            startCapture();
        } catch (Throwable error) {
            android.util.Log.e("ColdScreenRecorder", "Could not start screen recording", error);
            stopCapture();
        }
        return START_NOT_STICKY;
    }

    @SuppressWarnings("deprecation")
    private Intent getResultData(Intent intent) {
        if (Build.VERSION.SDK_INT >= 33) return intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent.class);
        return intent.getParcelableExtra(EXTRA_RESULT_DATA);
    }

    private void startForegroundCompat() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "Screen recorder", NotificationManager.IMPORTANCE_LOW));
        }
        Intent stop = new Intent(this, ScreenRecorderService.class).setAction(ACTION_STOP);
        android.app.PendingIntent stopPending = android.app.PendingIntent.getService(this, 7815, stop,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? android.app.PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        Notification notification = builder.setSmallIcon(android.R.drawable.presence_video_online)
                .setContentTitle("COLD LAUNCHER screen recorder")
                .setContentText("Recording gameplay")
                .setOngoing(true)
                .addAction(android.R.drawable.ic_media_pause, "Stop", stopPending)
                .build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void startCapture() throws Exception {
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.Display display = getDisplay();
            if (display == null) display = wm.getDefaultDisplay();
            display.getRealMetrics(metrics);
        } else {
            wm.getDefaultDisplay().getRealMetrics(metrics);
        }
        int width = Math.max(2, metrics.widthPixels & ~1);
        int height = Math.max(2, metrics.heightPixels & ~1);
        int density = metrics.densityDpi;
        int fps = 30;
        int bitrate = Math.max(2_000_000, Math.min(8_000_000, width * height * 4));

        MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        format.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);
        encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        android.view.Surface inputSurface = encoder.createInputSurface();
        encoder.start();

        File folder = new File(getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES), "COLD LAUNCHER");
        if (!folder.exists() && !folder.mkdirs()) throw new IllegalStateException("Could not create recording folder");
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        outputFile = new File(folder, "ColdLauncher_" + stamp + ".mp4");
        muxer = new MediaMuxer(outputFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        virtualDisplay = projection.createVirtualDisplay("ColdLauncherRecorder", width, height, density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, inputSurface, null, null);
        if (virtualDisplay == null) throw new IllegalStateException("Could not create display capture");
        projection.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() { stopCapture(); }
        }, null);
        running = true;
        drainThread = new Thread(this::drainEncoder, "ColdLauncher-Recorder");
        drainThread.start();
    }

    private void drainEncoder() {
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        try {
            while (running || encoder != null) {
                MediaCodec local = encoder;
                if (local == null) break;
                int index = local.dequeueOutputBuffer(info, 10_000);
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (muxerStarted) throw new IllegalStateException("Encoder format changed twice");
                    videoTrack = muxer.addTrack(local.getOutputFormat());
                    muxer.start();
                    muxerStarted = true;
                } else if (index >= 0) {
                    ByteBuffer buffer = local.getOutputBuffer(index);
                    if (buffer != null && info.size > 0 && muxerStarted && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        buffer.position(info.offset);
                        buffer.limit(info.offset + info.size);
                        muxer.writeSampleData(videoTrack, buffer, info);
                    }
                    local.releaseOutputBuffer(index, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
                if (!running && index == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    try { Thread.sleep(10); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); break; }
                }
            }
        } catch (Throwable error) {
            android.util.Log.e("ColdScreenRecorder", "Encoder drain failed", error);
        } finally {
            releaseCapture();
        }
    }

    private void stopCapture() {
        if (!stopping.compareAndSet(false, true)) return;
        running = false;
        try { if (virtualDisplay != null) virtualDisplay.release(); } catch (Throwable ignored) {}
        virtualDisplay = null;
        try { if (projection != null) projection.stop(); } catch (Throwable ignored) {}
        projection = null;
        try { if (encoder != null) encoder.signalEndOfInputStream(); } catch (Throwable ignored) {}
        if (drainThread == null || !drainThread.isAlive()) releaseCapture();
    }

    private synchronized void releaseCapture() {
        try { if (virtualDisplay != null) virtualDisplay.release(); } catch (Throwable ignored) {}
        virtualDisplay = null;
        try { if (encoder != null) { encoder.stop(); encoder.release(); } } catch (Throwable ignored) {}
        encoder = null;
        try { if (muxer != null) { if (muxerStarted) muxer.stop(); muxer.release(); } } catch (Throwable ignored) {}
        muxer = null;
        muxerStarted = false;
        try { if (projection != null) projection.stop(); } catch (Throwable ignored) {}
        projection = null;
        if (outputFile != null && outputFile.exists() && outputFile.length() > 0) {
            android.util.Log.i("ColdScreenRecorder", "Saved recording: " + outputFile.getAbsolutePath());
        } else if (outputFile != null) {
            // Do not leave an empty/broken clip behind.
            //noinspection ResultOfMethodCallIgnored
            outputFile.delete();
        }
        stopForeground(true);
        stopSelf();
    }

    @Nullable @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() { stopCapture(); super.onDestroy(); }
}