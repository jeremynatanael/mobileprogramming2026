package com.learntospell.myapplication;

import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    // Hint
    private Button btnHint;
    private TextView textHint;
    private HintManager hintManager;
    private boolean hintSudahDibuka = false;

    // Audio
    private Button btnAudio;
    private ProgressBar progressAudio;
    private MediaPlayer mediaPlayer;
    private boolean menungguAudio = false;
    private Call panggilanAudio;
    private final OkHttpClient klienAudio = new OkHttpClient.Builder()
            .callTimeout(20, TimeUnit.SECONDS)
            .build();

    private HashMap<String, String> kamusEasy, kamusMedium, kamusDifficult, kamus;
    private ArrayList<String> kataEasy, kataMedium, kataDifficult, kata;
    private HashMap<String, QuestionWord> infoSoalOnline = new HashMap<>();

    int JUMLAH_OPSI = 5;
    int JUMLAH_SOAL = 15;
    private int soalKe = 0;

    private RecyclerView rvOpsi;
    private OpsiAdapter adapter;
    private TextView textHasil, textSkor, textWaktu, textSoal;
    private RadioGroup radioGroupLevel;
    private RadioButton radioEasy, radioMedium, radioDifficult;
    private Button tombolBerikutnya;

    // UI Loading, Offline, dan Panel Penjelasan
    private LinearLayout layoutOfflineBanner, panelPenjelasan;
    private ConstraintLayout layoutGame;
    private TextView textOfflineInfo, textPenjelasanKata, textContoh;
    private Button btnCobaOnline;

    private String soal;
    private ArrayList<String> opsiJawaban;
    private int skorBenar = 0;
    private int skorSalah = 0;

    private static final String TAG_LC = "Lifecycle";
    private static final String TAG_TIMER = "Timer";
    private static final long DURASI_SOAL = 15000;

    private CountDownTimer timer;
    private long sisaMs = DURASI_SOAL;
    private boolean sudahDijawab = false;

    private static final String KEY_SKOR_BENAR = "skor_benar";
    private static final String KEY_SKOR_SALAH = "skor_salah";
    private static final String KEY_SOAL = "soal";
    private static final String KEY_OPSI = "opsi";
    private static final String KEY_SISA_MS = "sisa_ms";
    private static final String KEY_LEVEL = "level";
    private boolean modeOffline = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Log.d(TAG_LC, "onCreate, savedInstanceState " + (savedInstanceState == null ? "null" : "ada"));

        textSoal = findViewById(R.id.vocab);
        textHasil = findViewById(R.id.hasil);
        textSkor = findViewById(R.id.skor);
        textWaktu = findViewById(R.id.waktu);
        rvOpsi = findViewById(R.id.opsi);
        radioGroupLevel = findViewById(R.id.radioGroupLevel);
        radioEasy = findViewById(R.id.radioEasy);
        radioMedium = findViewById(R.id.radioMedium);
        radioDifficult = findViewById(R.id.radioDifficult);
        tombolBerikutnya = findViewById(R.id.tombolBerikutnya);

        layoutOfflineBanner = findViewById(R.id.layoutOfflineBanner);
        textOfflineInfo = findViewById(R.id.textOfflineInfo);
        btnCobaOnline = findViewById(R.id.btnCobaOnline);
        layoutGame = findViewById(R.id.layoutGame);

        panelPenjelasan = findViewById(R.id.panelPenjelasan);
        textPenjelasanKata = findViewById(R.id.textPenjelasanKata);
        textContoh = findViewById(R.id.textContoh);

        btnHint = findViewById(R.id.btnHint);
        textHint = findViewById(R.id.textHint);
        hintManager = new HintManager(this);

        btnHint.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                bukaHint();
            }
        });

        btnAudio = findViewById(R.id.btnAudio);
        progressAudio = findViewById(R.id.progressAudio);

        btnAudio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                putarAudio();
            }
        });

        rvOpsi.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OpsiAdapter(new OpsiAdapter.OnOpsiClickListener() {
            @Override
            public void onOpsiClick(int position) {
                if (!sudahDijawab) {
                    periksaJawaban(position);
                }
            }
        });
        rvOpsi.setAdapter(adapter);

        tombolBerikutnya.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                letsPlay();
            }
        });

        btnCobaOnline.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                LoadingActivity.cacheKelompokOnline = null;
                LoadingActivity.cacheModeOffline = false;
                startActivity(new Intent(MainActivity.this, LoadingActivity.class));
                finish();
            }
        });

        kamus = new HashMap<>();
        kata = new ArrayList<>();
        kamusEasy = new HashMap<>();
        kataEasy = new ArrayList<>();
        kamusMedium = new HashMap<>();
        kataMedium = new ArrayList<>();
        kamusDifficult = new HashMap<>();
        kataDifficult = new ArrayList<>();

        readFromFile(R.raw.vocab_easy, kamusEasy, kataEasy);
        readFromFile(R.raw.vocab_medium, kamusMedium, kataMedium);
        readFromFile(R.raw.vocab_difficult, kamusDifficult, kataDifficult);

        radioGroupLevel.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                pilihLevel(checkedId);
                mulaiSesiBaru();
            }
        });

        if (savedInstanceState != null) {
            skorBenar = savedInstanceState.getInt(KEY_SKOR_BENAR);
            skorSalah = savedInstanceState.getInt(KEY_SKOR_SALAH);
            radioGroupLevel.check(savedInstanceState.getInt(KEY_LEVEL));
            updateSkor();
        }

        if (!LoadingActivity.cacheModeOffline
                && LoadingActivity.cacheKelompokOnline != null
                && !LoadingActivity.cacheKelompokOnline.isEmpty()) {
            masukModeOnline(savedInstanceState != null);
        } else {
            String pesan = LoadingActivity.pesanOffline.isEmpty()
                    ? "Mode offline: memakai data bawaan."
                    : LoadingActivity.pesanOffline;
            masukModeOffline(pesan, savedInstanceState != null);
        }
    }

    private void masukModeOnline(boolean dariRotasi) {
        modeOffline = false;
        layoutOfflineBanner.setVisibility(View.GONE);
        textSkor.setVisibility(View.VISIBLE);
        textWaktu.setVisibility(View.VISIBLE);
        layoutGame.setVisibility(View.VISIBLE);
        radioGroupLevel.setVisibility(View.VISIBLE);
        tombolBerikutnya.setVisibility(View.VISIBLE);

        radioEasy.setText("Noun");
        radioEasy.setVisibility(LoadingActivity.cacheKelompokOnline.containsKey("noun") ? View.VISIBLE : View.GONE);

        radioMedium.setText("Verb");
        radioMedium.setVisibility(LoadingActivity.cacheKelompokOnline.containsKey("verb") ? View.VISIBLE : View.GONE);

        radioDifficult.setText("Adjective");
        radioDifficult.setVisibility(LoadingActivity.cacheKelompokOnline.containsKey("adjective") ? View.VISIBLE : View.GONE);

        if (!dariRotasi) {
            if (LoadingActivity.cacheKelompokOnline.containsKey("noun")) {
                radioEasy.setChecked(true);
            } else if (LoadingActivity.cacheKelompokOnline.containsKey("verb")) {
                radioMedium.setChecked(true);
            } else if (LoadingActivity.cacheKelompokOnline.containsKey("adjective")) {
                radioDifficult.setChecked(true);
            }
        }

        pilihLevel(radioGroupLevel.getCheckedRadioButtonId());
        mulaiSesiBaru();
    }

    private void masukModeOffline(String pesan, boolean dariRotasi) {
        modeOffline = true;
        layoutOfflineBanner.setVisibility(View.VISIBLE);
        textOfflineInfo.setText(pesan);
        panelPenjelasan.setVisibility(View.GONE);

        textSkor.setVisibility(View.VISIBLE);
        textWaktu.setVisibility(View.VISIBLE);
        layoutGame.setVisibility(View.VISIBLE);
        radioGroupLevel.setVisibility(View.VISIBLE);
        tombolBerikutnya.setVisibility(View.VISIBLE);

        radioEasy.setVisibility(View.VISIBLE);
        radioEasy.setText("Easy");
        radioMedium.setVisibility(View.VISIBLE);
        radioMedium.setText("Medium");
        radioDifficult.setVisibility(View.VISIBLE);
        radioDifficult.setText("Difficult");

        if (!dariRotasi) {
            radioEasy.setChecked(true);
        }

        pilihLevel(radioGroupLevel.getCheckedRadioButtonId());
        mulaiSesiBaru();
    }

    private void pilihLevel(int checkedId) {
        if (modeOffline) {
            if (checkedId == R.id.radioEasy) {
                kamus = kamusEasy;
                kata = kataEasy;
            } else if (checkedId == R.id.radioMedium) {
                kamus = kamusMedium;
                kata = kataMedium;
            } else if (checkedId == R.id.radioDifficult) {
                kamus = kamusDifficult;
                kata = kataDifficult;
            }
        } else if (LoadingActivity.cacheKelompokOnline != null) {
            String jenis = "noun";
            if (checkedId == R.id.radioMedium) jenis = "verb";
            else if (checkedId == R.id.radioDifficult) jenis = "adjective";

            List<QuestionWord> daftar = LoadingActivity.cacheKelompokOnline.get(jenis);
            kamus = new HashMap<>();
            kata = new ArrayList<>();
            infoSoalOnline = new HashMap<>();

            if (daftar != null) {
                for (QuestionWord qw : daftar) {
                    kamus.put(qw.word, qw.definition);
                    kata.add(qw.word);
                    infoSoalOnline.put(qw.word, qw);
                }
            }
        }

        JUMLAH_SOAL = Math.min(15, kata.size());
    }

    private String kodeLevel() {
        int id = radioGroupLevel.getCheckedRadioButtonId();
        if (modeOffline) {
            if (id == R.id.radioEasy) return "Easy";
            if (id == R.id.radioMedium) return "Medium";
            return "Difficult";
        } else {
            if (id == R.id.radioEasy) return "Noun";
            if (id == R.id.radioMedium) return "Verb";
            return "Adjective";
        }
    }

    private void mulaiSesiBaru() {
        soalKe = 0;
        skorBenar = 0;
        skorSalah = 0;
        hintManager.resetSesi();
        letsPlay();
    }

    private void selesaiSesi() {
        hentikanTimer();
        sudahDijawab = true;
        Intent intent = new Intent(this, RingkasanHasil.class);
        intent.putExtra("JUMLAH_BENAR", skorBenar);
        intent.putExtra("JUMLAH_SALAH", skorSalah);
        intent.putExtra("JUMLAH_SOAL", JUMLAH_SOAL);
        intent.putExtra("LEVEL", kodeLevel());
        startActivity(intent);

        mulaiSesiBaru();
    }

    private void letsPlay() {
        if (kata == null || kata.isEmpty()) {
            hentikanTimer();
            textSoal.setText("-");
            textHasil.setText("Kategori ini belum punya kata. Pilih kategori lain");
            adapter.setOpsi(new ArrayList<>(), -1);
            return;
        }

        if (soalKe < JUMLAH_SOAL) {
            sudahDijawab = false;

            // Reset hint dan audio untuk soal baru
            lepasAudio();
            hintSudahDibuka = false;
            textHint.setVisibility(View.GONE);

            opsiJawaban = new ArrayList<>();
            soal = null;
            textHasil.setText("");
            panelPenjelasan.setVisibility(View.GONE);

            ArrayList<String> acak = new ArrayList<>(kata);
            Collections.shuffle(acak);
            soal = acak.get(0);

            int jumlahOpsiTampil = Math.min(JUMLAH_OPSI, acak.size());
            for (int i = 0; i < jumlahOpsiTampil; i++) {
                opsiJawaban.add(kamus.get(acak.get(i)));
            }
            Collections.shuffle(opsiJawaban);

            soalKe++;
            updateSkor();

            textSoal.setText(soal);
            adapter.setOpsi(opsiJawaban, opsiJawaban.indexOf(kamus.get(soal)));

            // Atur visibilitas Hint & Audio sejak soal ditampilkan
            perbaruiTombolHint();
            if (!modeOffline) {
                QuestionWord qw = infoSoalOnline.get(soal);
                boolean adaAudio = qw != null && qw.audioUrl != null && !qw.audioUrl.trim().isEmpty();
                btnAudio.setVisibility(adaAudio ? View.VISIBLE : View.GONE);
            } else {
                btnAudio.setVisibility(View.GONE);
            }

            sisaMs = DURASI_SOAL;
            mulaiTimer(sisaMs);
        } else {
            selesaiSesi();
        }
    }

    private void periksaJawaban(int position) {
        sudahDijawab = true;
        hentikanTimer();
        adapter.tandaiJawaban(position);
        String benar = kamus.get(soal);
        String diklik = opsiJawaban.get(position);
        if (diklik.equals(benar)) {
            skorBenar++;
            textHasil.setText("Benar!");
            if (hintManager.catatJawabanBenar()) {
                Toast.makeText(this, "Streak 3 benar! Bonus +1 hint", Toast.LENGTH_SHORT).show();
            }
        } else {
            skorSalah++;
            textHasil.setText("Salah. Jawaban benar: " + benar);
            hintManager.catatJawabanSalah();
        }
        updateSkor();
        perbaruiTombolHint();
        tampilkanPanelPenjelasan();
    }

    private void bukaHint() {
        if (sudahDijawab || hintSudahDibuka) return;

        String teks = HintManager.buatTeksHint(infoSoalOnline.get(soal));
        if (teks == null) {
            textHint.setText("Hint tidak tersedia untuk soal ini.");
            textHint.setVisibility(View.VISIBLE);
            return; // jatah tidak dikurangi
        }

        if (hintManager.pakaiHint()) {
            hintSudahDibuka = true;
            textHint.setText(teks);
            textHint.setVisibility(View.VISIBLE);
        }
        perbaruiTombolHint();
    }

    private void perbaruiTombolHint() {
        if (modeOffline) {
            btnHint.setVisibility(View.GONE);
            return;
        }
        btnHint.setVisibility(View.VISIBLE);
        btnHint.setText("Hint (" + hintManager.getSisaHint() + ")");
        btnHint.setEnabled(!sudahDijawab && !hintSudahDibuka && hintManager.getSisaHint() > 0);
    }

    private void waktuHabis() {
        sudahDijawab = true;
        skorSalah++;
        hintManager.catatJawabanSalah();
        updateSkor();
        adapter.tandaiWaktuHabis();
        textHasil.setText("Waktu habis. Jawaban benar: " + kamus.get(soal));
        perbaruiTombolHint();
        tampilkanPanelPenjelasan();
    }

    private void tampilkanPanelPenjelasan() {
        if (modeOffline) {
            panelPenjelasan.setVisibility(View.GONE);
            btnAudio.setVisibility(View.GONE);
            return;
        }

        QuestionWord qw = infoSoalOnline.get(soal);
        if (qw != null) {
            panelPenjelasan.setVisibility(View.VISIBLE);
            textPenjelasanKata.setText(qw.word + " (" + qw.partOfSpeech + ")");

            if (qw.example != null && !qw.example.trim().isEmpty()) {
                textContoh.setVisibility(View.VISIBLE);
                textContoh.setText("Contoh: \"" + qw.example + "\"");
            } else {
                textContoh.setVisibility(View.GONE);
            }
        }
    }

    // ===== AUDIO =====

    private void putarAudio() {
        QuestionWord qw = infoSoalOnline.get(soal);
        if (qw == null || qw.audioUrl == null || qw.audioUrl.trim().isEmpty()) return;

        // Sebagian URL dari API diawali "//" tanpa https
        String url = qw.audioUrl.trim();
        if (url.startsWith("//")) url = "https:" + url;

        lepasAudio();
        btnAudio.setEnabled(false);
        btnAudio.setText("Memuat...");
        progressAudio.setVisibility(View.VISIBLE);
        menungguAudio = true;
        hentikanTimer(); // jeda timer selama loading

        File file = new File(getCacheDir(), "audio_" + url.hashCode() + ".mp3");
        if (file.exists()) {
            mainkanFile(file);
            return;
        }

        Log.d("AUDIO", "mengunduh " + url);
        panggilanAudio = klienAudio.newCall(new Request.Builder().url(url).build());
        panggilanAudio.enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    if (call == panggilanAudio) audioGagal("unduh: " + e);
                });
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (Response r = response) {
                    if (!r.isSuccessful()) throw new IOException("kode " + r.code());
                    byte[] data = r.body().bytes();
                    runOnUiThread(() -> {
                        if (call != panggilanAudio) return; // soal sudah ganti
                        try (FileOutputStream out = new FileOutputStream(file)) {
                            out.write(data);
                        } catch (IOException e) {
                            file.delete();
                            audioGagal("simpan: " + e);
                            return;
                        }
                        mainkanFile(file);
                    });
                } catch (IOException e) {
                    onFailure(call, e);
                }
            }
        });
    }

    private void mainkanFile(File file) {
        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(file.getAbsolutePath());
            mediaPlayer.setOnPreparedListener(mp -> {
                Log.d("AUDIO", "diputar, durasi " + mp.getDuration() + " ms");
                menungguAudio = false;
                progressAudio.setVisibility(View.GONE);
                btnAudio.setText("Memutar...");
                mp.start();
                lanjutkanTimer();
            });
            mediaPlayer.setOnCompletionListener(mp -> resetTombolAudio());
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                file.delete();
                audioGagal("putar: " + what + "/" + extra);
                return true;
            });
            mediaPlayer.prepareAsync();
        } catch (IOException e) {
            file.delete();
            audioGagal("putar: " + e);
        }
    }

    private void audioGagal(String sebab) {
        Log.w("AUDIO", sebab);
        lepasAudio();
        lanjutkanTimer();
        Toast.makeText(this, "Audio tidak dapat diputar.", Toast.LENGTH_SHORT).show();
    }

    private void resetTombolAudio() {
        btnAudio.setEnabled(true);
        btnAudio.setText("Putar pelafalan");
        progressAudio.setVisibility(View.GONE);
    }

    private void lepasAudio() {
        menungguAudio = false;
        if (panggilanAudio != null) {
            Call lama = panggilanAudio;
            panggilanAudio = null;
            lama.cancel();
        }
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        resetTombolAudio();
    }

    private void lanjutkanTimer() {
        if (!sudahDijawab && sisaMs > 0) mulaiTimer(sisaMs);
    }

    // ===== LAINNYA =====

    public QuestionWord getQuestionWordSaatIni() {
        return infoSoalOnline.get(soal);
    }

    private void readFromFile(int resourceId, HashMap<String, String> kamus, ArrayList<String> kata) {
        Scanner scan = new Scanner(getResources().openRawResource(resourceId));
        while (scan.hasNextLine()) {
            String[] t = scan.nextLine().split("\t");
            if (t.length >= 2) {
                kamus.put(t[0].trim(), t[1].trim());
                kata.add(t[0].trim());
            }
        }
        scan.close();
    }

    private void updateSkor() {
        textSkor.setText("Soal: " + soalKe + "/" + JUMLAH_SOAL + "  Benar: " + skorBenar + "  Salah: " + skorSalah);
    }

    private void mulaiTimer(long durasi) {
        hentikanTimer();
        timer = new CountDownTimer(durasi, 1000) {
            @Override
            public void onTick(long ms) {
                sisaMs = ms;
                textWaktu.setText((ms + 999) / 1000 + " detik");
                Log.d(TAG_TIMER, "tick " + (ms + 999) / 1000
                        + " dari activity " + Integer.toHexString(MainActivity.this.hashCode()));
            }

            @Override
            public void onFinish() {
                sisaMs = 0;
                textWaktu.setText("0 detik");
                waktuHabis();
            }
        }.start();
    }

    private void hentikanTimer() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG_LC, "onStart");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG_LC, "onRestart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!menungguAudio && !sudahDijawab && sisaMs > 0 && layoutGame.getVisibility() == View.VISIBLE) {
            mulaiTimer(sisaMs);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        hentikanTimer();
    }

    @Override
    protected void onStop() {
        super.onStop();
        lepasAudio();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        lepasAudio();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_SKOR_BENAR, skorBenar);
        outState.putInt(KEY_SKOR_SALAH, skorSalah);
        outState.putString(KEY_SOAL, soal);
        outState.putStringArrayList(KEY_OPSI, opsiJawaban);
        outState.putLong(KEY_SISA_MS, sisaMs);
        outState.putInt(KEY_LEVEL, radioGroupLevel.getCheckedRadioButtonId());
    }
}