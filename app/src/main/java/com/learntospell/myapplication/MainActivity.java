package com.learntospell.myapplication;

import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class MainActivity extends AppCompatActivity {

    private Button btnHint, btnAudio;
    private MediaPlayer mediaPlayer;
    private TextView textHint;
    private HintManager hintManager;
    private boolean hintSudahDibuka = false;

    private HashMap<String, String> kamusEasy, kamusMedium, kamusDifficult, kamus;
    private ArrayList<String> kataEasy, kataMedium, kataDifficult, kata, daftarSoalSesi;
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
    private TextView textOfflineInfo, textLoadingProgres, textPenjelasanKata, textContoh;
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
    private static final String KEY_SOAL_KE = "soal_ke";
    private static final String KEY_SUDAH_DIJAWAB = "sudah_dijawab";
    private static final String KEY_HINT_DIBUKA = "hint_dibuka";
    private static final String KEY_DAFTAR_SOAL = "daftar_soal_sesi";
    private static final String KEY_TEKS_HASIL = "teks_hasil";
    private boolean modeOffline = false;

    // Simpan hasil persiapan soal di field static agar putar layar tidak mengulang request
    private QuestionPool pembentukSoal;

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

        /*btnAudio = findViewById(R.id.btnAudio);
        btnAudio.setOnClickListener(v -> {
            QuestionWord qw = getQuestionWordSaatIni();
            if (qw != null && qw.audioUrl != null && !qw.audioUrl.isEmpty()) {
                putarAudioHint(qw.audioUrl);
            } else {
                Toast.makeText(this, "Audio tidak tersedia untuk kata ini", Toast.LENGTH_SHORT).show();
            }
        });*/

        Button btnCredit = findViewById(R.id.btnCredit);
        btnCredit.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, CreditActivity.class));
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
                if (sudahDijawab) {
                    letsPlay();
                };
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

        boolean dariRotasi = (savedInstanceState != null);

        if (dariRotasi) {
            radioGroupLevel.check(savedInstanceState.getInt(KEY_LEVEL));
        }

        radioGroupLevel.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                pilihLevel(checkedId);
                mulaiSesiBaru();
            }
        });

        /*if (savedInstanceState != null) {
            skorBenar = savedInstanceState.getInt(KEY_SKOR_BENAR);
            skorSalah = savedInstanceState.getInt(KEY_SKOR_SALAH);
            radioGroupLevel.check(savedInstanceState.getInt(KEY_LEVEL));
            updateSkor();
        }*/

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

        if (dariRotasi) {
            pulihkanStateRotasi(savedInstanceState);
        }
    }

    private void pulihkanStateRotasi(Bundle savedInstanceState) {
        skorBenar = savedInstanceState.getInt(KEY_SKOR_BENAR, 0);
        skorSalah = savedInstanceState.getInt(KEY_SKOR_SALAH, 0);
        soalKe = savedInstanceState.getInt(KEY_SOAL_KE, 1);
        soal = savedInstanceState.getString(KEY_SOAL);
        opsiJawaban = savedInstanceState.getStringArrayList(KEY_OPSI);
        daftarSoalSesi = savedInstanceState.getStringArrayList(KEY_DAFTAR_SOAL);
        sisaMs = savedInstanceState.getLong(KEY_SISA_MS, DURASI_SOAL);
        sudahDijawab = savedInstanceState.getBoolean(KEY_SUDAH_DIJAWAB, false);
        hintSudahDibuka = savedInstanceState.getBoolean(KEY_HINT_DIBUKA, false);

        updateSkor();
        textSoal.setText(soal != null ? soal : "-");
        textHasil.setText(savedInstanceState.getString(KEY_TEKS_HASIL, ""));

        if (opsiJawaban != null && soal != null) {
            adapter.setOpsi(opsiJawaban, opsiJawaban.indexOf(kamus.get(soal)));
        }

        if (hintSudahDibuka) {
            String teks = HintManager.buatTeksHint(infoSoalOnline.get(soal));
            if (teks != null) {
                textHint.setText(teks);
                textHint.setVisibility(View.VISIBLE);
            }
        } else {
            textHint.setVisibility(View.GONE);
        }
        perbaruiTombolHint();

        if (sudahDijawab) {
            hentikanTimer();
            textWaktu.setText((sisaMs + 999) / 1000 + " detik");
            tampilkanPanelPenjelasan();
        } else if (sisaMs > 0) {
            mulaiTimer(sisaMs);
        } else {
            textWaktu.setText("0 detik");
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

        /*if (!dariRotasi) {
            if (LoadingActivity.cacheKelompokOnline.containsKey("noun")) {
                radioEasy.setChecked(true);
            } else if (LoadingActivity.cacheKelompokOnline.containsKey("verb")) {
                radioMedium.setChecked(true);
            } else if (LoadingActivity.cacheKelompokOnline.containsKey("adjective")) {
                radioDifficult.setChecked(true);
            }
        }*/

        pilihLevel(radioGroupLevel.getCheckedRadioButtonId());
        if (!dariRotasi) {
            mulaiSesiBaru();
        }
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

        /*if (!dariRotasi) {
            radioEasy.setChecked(true);
        }*/

        pilihLevel(radioGroupLevel.getCheckedRadioButtonId());
        if (!dariRotasi) {
            mulaiSesiBaru();
        }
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

        daftarSoalSesi = new ArrayList<>(kata);
        Collections.shuffle(daftarSoalSesi);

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

    /*private void putarAudioHint(String url) {
        if (url == null || url.isEmpty()) {
            ucapkanDenganTTS(soal);
            return;
        }

        if (url.startsWith("//")) {
            url = "https:" + url;
        }

        final String finalUrl = url;
        new Thread(() -> {
            try {
                okhttp3.OkHttpClient client = new okhttp3.OkHttpClient();
                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url(finalUrl)
                        .header("User-Agent", "Mozilla/5.0")
                        .build();

                try (okhttp3.Response response = client.newCall(request).execute()) {
                    if (!response.isSuccessful() || response.body() == null) {
                        Log.e("AudioHint", "HTTP gagal: " + response.code() + " url=" + finalUrl);
                        return;
                    }
                }
            } catch (Exception e) {
                Log.e("AudioHint", "Gagal mengunduh audio: " + finalUrl, e);
            }
        }).start();
    }*/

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
            opsiJawaban = new ArrayList<>();
            textHasil.setText("");
            panelPenjelasan.setVisibility(View.GONE);

            soal = daftarSoalSesi.get(soalKe);

            hintSudahDibuka = false;
            textHint.setText("");
            textHint.setVisibility(View.GONE);
            perbaruiTombolHint();

            opsiJawaban.add(kamus.get(soal));
            ArrayList<String> pengecoh = new ArrayList<>(kata);
            pengecoh.remove(soal);
            Collections.shuffle(pengecoh);

            int jumlahPengecoh = Math.min(JUMLAH_OPSI - 1, pengecoh.size());
            for (int i = 0; i < jumlahPengecoh; i++) {
                opsiJawaban.add(kamus.get(pengecoh.get(i)));
            }
            Collections.shuffle(opsiJawaban);

            /*ArrayList<String> acak = new ArrayList<>(kata);
            Collections.shuffle(acak);
            soal = acak.get(0);

            int jumlahOpsiTampil = Math.min(JUMLAH_OPSI, acak.size());
            for (int i = 0; i < jumlahOpsiTampil; i++) {
                opsiJawaban.add(kamus.get(acak.get(i)));
            }
            Collections.shuffle(opsiJawaban);*/

            soalKe++;
            updateSkor();

            if (mediaPlayer != null) {
                mediaPlayer.release();
                mediaPlayer = null;
            }

            textSoal.setText(soal);
            adapter.setOpsi(opsiJawaban, opsiJawaban.indexOf(kamus.get(soal)));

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
        } else {
            skorSalah++;
            textHasil.setText("Salah. Jawaban benar: " + benar);
        }
        updateSkor();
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

        /*QuestionWord qw = infoSoalOnline.get(soal);
        if (qw != null && qw.audioUrl != null && !qw.audioUrl.isEmpty()) {
            putarAudioHint(qw.audioUrl);
        }*/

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
        /*QuestionWord qw = infoSoalOnline.get(soal);
        boolean adaAudio = (qw != null && qw.audioUrl != null && !qw.audioUrl.isEmpty());
        btnAudio.setVisibility(adaAudio ? View.VISIBLE : View.GONE);*/

        btnHint.setVisibility(View.VISIBLE);
        btnHint.setText("Hint (" + hintManager.getSisaHint() + ")");
        btnHint.setEnabled(!sudahDijawab && !hintSudahDibuka && hintManager.getSisaHint() > 0);
    }

    private void waktuHabis() {
        sudahDijawab = true;
        skorSalah++;
        updateSkor();
        adapter.tandaiWaktuHabis();
        textHasil.setText("Waktu habis. Jawaban benar: " + kamus.get(soal));
        tampilkanPanelPenjelasan();
    }

    private void tampilkanPanelPenjelasan() {
        if (modeOffline) {
            panelPenjelasan.setVisibility(View.GONE);
            hintSudahDibuka = false;
            textHint.setVisibility(View.GONE);
            perbaruiTombolHint();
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
        if (!sudahDijawab && sisaMs > 0 && layoutGame.getVisibility() == View.VISIBLE) {
            mulaiTimer(sisaMs);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        hentikanTimer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }

    @Override
    protected void onSaveInstanceState (@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_SKOR_BENAR, skorBenar);
        outState.putInt(KEY_SKOR_SALAH, skorSalah);
        outState.putInt(KEY_SOAL_KE, soalKe);
        outState.putString(KEY_SOAL, soal);
        outState.putStringArrayList(KEY_OPSI, opsiJawaban);
        outState.putStringArrayList(KEY_DAFTAR_SOAL, daftarSoalSesi);
        outState.putLong(KEY_SISA_MS, sisaMs);
        outState.putInt(KEY_LEVEL, radioGroupLevel.getCheckedRadioButtonId());
        outState.putBoolean(KEY_SUDAH_DIJAWAB, sudahDijawab);
        outState.putBoolean(KEY_HINT_DIBUKA, hintSudahDibuka);
        outState.putString(KEY_TEKS_HASIL, textHasil.getText().toString());
    }
}