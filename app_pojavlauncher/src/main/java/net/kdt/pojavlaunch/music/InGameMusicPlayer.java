package net.kdt.pojavlaunch.music;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;

/**
 * Lightweight local music player for the in-game drawer.
 * Uses Android's document picker, so no broad storage permission is needed.
 */
// Native Android media player for in-game local audio.
public final class InGameMusicPlayer {
    private static final int REQUEST_PICK_AUDIO = 7412;
    private final Activity activity;
    private MediaPlayer player;
    private Uri selectedTrack;
    private String trackName = "No track selected";
    private AlertDialog dialog;
    private TextView statusView;

    public InGameMusicPlayer(Activity activity) {
        this.activity = activity;
    }

    public void show() {
        if (dialog == null) {
            TextView status = new TextView(activity);
            status.setTextColor(Color.WHITE);
            status.setTextSize(15f);
            status.setPadding(24, 24, 24, 24);
            status.setText(trackName);
            statusView = status;
            dialog = new AlertDialog.Builder(activity)
                    .setTitle("COLD MUSIC")
                    .setView(status)
                    .setPositiveButton("Choose track", null)
                    .setNeutralButton("Play / Pause", null)
                    .setNegativeButton("Stop", null)
                    .create();
            dialog.setOnShowListener(ignored -> {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.rgb(190, 115, 255));
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(Color.rgb(235, 125, 220));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.LTGRAY);
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> pickTrack());
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> togglePlayback());
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> stop());
            });
        }
        refreshStatus();
        if (!dialog.isShowing()) dialog.show();
    }

    private void pickTrack() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        activity.startActivityForResult(intent, REQUEST_PICK_AUDIO);
    }

    public boolean onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_PICK_AUDIO) return false;
        if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            selectedTrack = data.getData();
            try {
                activity.getContentResolver().takePersistableUriPermission(
                        selectedTrack, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException ignored) { }
            trackName = selectedTrack.getLastPathSegment();
            stop();
            refreshStatus();
            Toast.makeText(activity, "Track selected", Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    private void togglePlayback() {
        if (player != null) {
            if (player.isPlaying()) {
                player.pause();
                refreshStatus();
            } else {
                player.start();
                refreshStatus();
            }
            return;
        }
        if (selectedTrack == null) {
            Toast.makeText(activity, "Choose an audio track first", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setDataSource(activity, selectedTrack);
            player.setOnPreparedListener(mp -> {
                mp.start();
                refreshStatus();
            });
            player.setOnCompletionListener(mp -> refreshStatus());
            player.setOnErrorListener((mp, what, extra) -> {
                Toast.makeText(activity, "Unable to play this audio file", Toast.LENGTH_SHORT).show();
                stop();
                return true;
            });
            player.prepareAsync();
            trackName = "Loading: " + trackName;
            refreshStatus();
        } catch (IOException | IllegalStateException error) {
            Toast.makeText(activity, "Could not open this audio file", Toast.LENGTH_SHORT).show();
            stop();
        }
    }

    private void refreshStatus() {
        if (statusView == null) return;
        String state = player == null ? "Ready" : (player.isPlaying() ? "Playing" : "Paused");
        statusView.setText("♫  " + trackName + "\n\n" + state
                + "\n\nChoose an audio file stored on your device.");
    }

    private void stop() {
        if (player != null) {
            try { player.stop(); } catch (IllegalStateException ignored) { }
            player.release();
            player = null;
        }
        refreshStatus();
    }

    public void release() {
        stop();
        if (dialog != null && dialog.isShowing()) dialog.dismiss();
        dialog = null;
    }
}
