package com.learntospell.myapplication;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.util.Log;

import java.io.IOException;

public class AudioPlayer {

    public interface Listener {
        void onMemuat();      // sedang mengunduh/buffering
        void onMulaiMain();   // audio mulai terdengar
        void onGagal();       // URL salah atau tidak ada internet
    }

    private MediaPlayer player;
    private final Listener listener;

    public AudioPlayer(Listener listener) {
        this.listener = listener;
    }

    public void putar(String url) {
        berhenti(); // pastikan tidak ada audio lama yang masih jalan

        // Kadang API mengembalikan URL tanpa skema, misalnya "//ssl.gstatic.com/..."
        if (url.startsWith("//")) {
            url = "https:" + url;
        }

        player = new MediaPlayer();
        player.setAudioAttributes(new AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build());

        try {
            player.setDataSource(url);
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            Log.w("AUDIO", "setDataSource gagal: " + e);
            berhenti();
            listener.onGagal();
            return;
        }

        player.setOnPreparedListener(mp -> {
            mp.start();
            listener.onMulaiMain();
        });

        player.setOnErrorListener((mp, what, extra) -> {
            Log.w("AUDIO", "error what=" + what + " extra=" + extra);
            berhenti();
            listener.onGagal();
            return true; // true = error sudah kita tangani
        });

        listener.onMemuat();
        player.prepareAsync(); // async: UI tidak membeku saat mengunduh
    }

    // Aman dipanggil kapan saja dan berkali-kali
    public void berhenti() {
        if (player != null) {
            player.setOnPreparedListener(null);
            player.setOnErrorListener(null);
            player.release(); // wajib, kalau tidak memori bocor
            player = null;
        }
    }
}