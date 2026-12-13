package net.kdt.pojavlaunch.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.io.File;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/** Screen recorder with a hardware-capability checked 30/60/120 FPS AVC encoder. */
public final class ScreenRecorderService extends Service {
    public static final String ACTION_START = "net.kdt.pojavlaunch.recorder.START";
    public static final String ACTION_STOP = "net.kdt.pojavlaunch.recorder.STOP";
    public static final String EXTRA_RESULT_CODE = "projection_result_code";
    public static final String EXTRA_RESULT_DATA = "projection_result_data";
    public static final String EXTRA_FPS = "recording_fps";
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
    private int actualFps = 30;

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
            int requestedFps = intent.getIntExtra(EXTRA_FPS, 60);
            if (requestedFps != 30 && requestedFps != 60 && requestedFps != 120) requestedFps = 60;
            startCapture(requestedFps);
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
                .setContentText("Preparing recording")
                .setOngoing(true)
                .addAction(android.R.drawable.ic_media_pause, "Stop", stopPending)
                .build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void updateRecordingNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        Intent stop = new Intent(this, ScreenRecorderService.class).setAction(ACTION_STOP);
        android.app.PendingIntent stopPending = android.app.PendingIntent.getService(this, 7815, stop,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? android.app.PendingIntent.FLAG_IMMUTABLE : 0));
        Notification n = builder.setSmallIcon(android.R.drawable.presence_video_online)
                .setContentTitle("COLD LAUNCHER screen recorder")
                .setContentText("Recording at " + actualFps + " FPS")
                .setOngoing(true)
                .addAction(android.R.drawable.ic_media_pause, "Stop", stopPending)
                .build();
        manager.notify(NOTIFICATION_ID, n);
    }

    private void startCapture(int requestedFps) throws Exception {
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        wm.getDefaultDisplay().getRealMetrics(metrics);
        int width = Math.max(2, metrics.widthPixels & ~1);
        int height = Math.max(2, metrics.heightPixels & ~1);
        int density = metrics.densityDpi;

        MediaCodecInfo selectedCodec = null;
        int[] candidates = requestedFps == 120 ? new int[]{120, 60, 30}
                : requestedFps == 60 ? new int[]{60, 30} : new int[]{30};
        for (int candidate : candidates) {
            MediaCodecInfo found = findAvcEncoder(width, height, candidate);
            if (found != null) {
                selectedCodec = found;
                actualFps = candidate;
                break;
            }
        }
        if (selectedCodec == null) {
            throw new IllegalStateException("This device has no AVC encoder supporting this screen size at 30 FPS");
        }

        int bitrate = Math.max(2_000_000, Math.min(24_000_000, (width * height * actualFps) / 12));
        MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        format.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, actualFps);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);
        encoder = MediaCodec.createByCodecName(selectedCodec.getName());
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        android.view.Surface inputSurface = encoder.createInputSurface();
        encoder.start();

        File folder = new File(getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES), "COLD LAUNCHER");
        if (!folder.exists() && !folder.mkdirs()) throw new IllegalStateException("Could not create recording folder");
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        outputFile = new File(folder, "ColdLauncher_" + stamp + ".mp4");
        muxer = new MediaMuxer(outputFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        // Android 14+ requires callback registration before createVirtualDisplay().
        projection.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() { stopCapture(); }
        }, null);
        virtualDisplay = projection.createVirtualDisplay("ColdLauncherRecorder", width, height, density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, inputSurface, null, null);
        if (virtualDisplay == null) throw new IllegalStateException("Could not create display capture");
        updateRecordingNotification();
        android.util.Log.i("ColdScreenRecorder", "Requested FPS=" + requestedFps + ", selected encoder FPS=" + actualFps
                + ", codec=" + selectedCodec.getName() + ", size=" + width + "x" + height);
        running = true;
        drainThread = new Thread(this::drainEncoder, "ColdLauncher-Recorder");
        drainThread.start();
    }

    private MediaCodecInfo findAvcEncoder(int width, int height, int fps) {
        MediaCodecList list = new MediaCodecList(MediaCodecList.REGULAR_CODECS);
        for (MediaCodecInfo info : list.getCodecInfos()) {
            if (!info.isEncoder()) continue;
            for (String type : info.getSupportedTypes()) {
                if (!MediaFormat.MIMETYPE_VIDEO_AVC.equalsIgnoreCase(type)) continue;
                try {
                    MediaCodecInfo.CodecCapabilities caps = info.getCapabilitiesForType(type);
                    boolean surface = false;
                    for (int color : caps.colorFormats) {
                        if (color == MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface) {
                            surface = true;
                            break;
                        }
                    }
                    if (surface && caps.getVideoCapabilities().areSizeAndRateSupported(width, height, fps)) return info;
                } catch (Throwable ignored) {
                    // Skip codecs with incomplete or inconsistent capability reports.
                }
            }
        }
        return null;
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
            //noinspection ResultOfMethodCallIgnored
            outputFile.delete();
        }
        stopForeground(true);
        stopSelf();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() { stopCapture(); super.onDestroy(); }
}
