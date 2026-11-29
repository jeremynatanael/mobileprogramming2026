package com.learntospell.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class LoadingActivity extends AppCompatActivity {

    // Disimpan static agar MainActivity langsung memakainya & aman saat rotasi layar
    public static Map<String, List<QuestionWord>> cacheKelompokOnline = null;
    public static boolean cacheModeOffline = false;
    public static String pesanOffline = "";

    private TextView textLoadingProgres;
    private QuestionPool pembentukSoal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loading);

        textLoadingProgres = findViewById(R.id.textLoadingProgres);
        siapkanSoal();
    }

    private void siapkanSoal() {
        Map<String, List<String>> kandidat = new LinkedHashMap<>();
        kandidat.put("noun", bacaDaftarKata(R.raw.noun));
        kandidat.put("verb", bacaDaftarKata(R.raw.verb));
        kandidat.put("adjective", bacaDaftarKata(R.raw.adjective));
        for (List<String> daftar : kandidat.values()) {
            Collections.shuffle(daftar);
        }

        pembentukSoal = new QuestionPool();
        pembentukSoal.build(kandidat, new QuestionPool.Listener() {
            @Override
            public void onProgress(Map<String, Integer> jumlahPerJenis) {
                int n = jumlahPerJenis.getOrDefault("noun", 0);
                int v = jumlahPerJenis.getOrDefault("verb", 0);
                int a = jumlahPerJenis.getOrDefault("adjective", 0);
                int target = QuestionPool.TARGET_PER_KELOMPOK;
                textLoadingProgres.setText("Menyiapkan soal...\nNoun: " + n + "/" + target
                        + " | Verb: " + v + "/" + target
                        + " | Adj: " + a + "/" + target);
            }

            @Override
            public void onSelesai(boolean berhasil, Map<String, List<QuestionWord>> kelompok,
                                  int jumlahRequest) {
                Log.d("TES_KELOMPOK", "berhasil=" + berhasil + ", request=" + jumlahRequest);

                if (berhasil && kelompok != null) {
                    cacheKelompokOnline = kelompok;      // noun, verb, adjective selalu ada
                    cacheModeOffline = false;
                    pesanOffline = "";
                } else {
                    cacheKelompokOnline = null;
                    cacheModeOffline = true;
                    pesanOffline = "Gagal memuat soal online. Memakai data bawaan.";
                }

                pindahKeMainActivity();
            }
        });
    }

    // Satu kata per baris, tanpa tab
    private List<String> bacaDaftarKata(int resourceId) {
        List<String> hasil = new ArrayList<>();
        Scanner scan = new Scanner(getResources().openRawResource(resourceId));
        while (scan.hasNextLine()) {
            String k = scan.nextLine().trim();
            if (!k.isEmpty()) hasil.add(k);
        }
        scan.close();
        return hasil;
    }

    private void pindahKeMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish(); // Tutup LoadingActivity agar tombol Back tidak kembali ke layar loading
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (pembentukSoal != null) pembentukSoal.batal();
    }
}