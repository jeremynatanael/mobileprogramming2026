package com.learntospell.myapplication;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class QuestionPool {

    public static final int TARGET_PER_KELOMPOK = 15;
    private static final int MAKS_REQUEST_PER_JENIS = 60;
    private static final int MAKS_REQUEST_ISI_ULANG = 60;
    private static final int MAKS_GAGAL_BERUNTUN = 3;
    private static final long JEDA_ANTAR_REQUEST_MS = 400;

    private static final int OK = 0;
    private static final int GAGAL = 1;
    private static final int DIBATASI = 2;

    public interface Listener {
        void onProgress(Map<String, Integer> jumlahPerJenis);
        void onSelesai(boolean berhasil, Map<String, List<QuestionWord>> kelompok, int jumlahRequest);
    }

    public interface IsiUlangListener {
        void onSelesai(List<QuestionWord> baru, int jumlahRequest);
    }

    private volatile boolean dibatalkan = false;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private int ambilKata(String kata, String jenis,
                          Map<String, List<QuestionWord>> kelompok, Set<String> sudahAda) {
        for (int percobaan = 0; percobaan < 3; percobaan++) {
            try {
                Response<List<WordEntry>> res = ApiClient.getApi().getWord(kata).execute();
                Log.d("TES_API", kata + " (" + jenis + ") -> kode " + res.code());

                if (res.isSuccessful() && res.body() != null) {
                    for (WordEntry e : res.body()) {
                        WordGrouper.tambahUntuk(e, jenis, kelompok, sudahAda, TARGET_PER_KELOMPOK);
                    }
                    return OK;
                }
                if (res.code() == 404) return OK;            // kata tidak ada di kamus
                if (res.code() == 429) {                     // dibatasi: tunggu, lalu coba lagi
                    Log.w("TES_API", kata + " -> 429, menunggu " + (3 * (percobaan + 1)) + " detik");
                    Thread.sleep(3000L * (percobaan + 1));
                    continue;
                }
                return GAGAL;                                // 5xx dan lainnya
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return GAGAL;
            } catch (IOException e) {
                if (!dibatalkan) {
                    Log.w("TES_API", kata + " -> " + e.getClass().getSimpleName()
                            + ": " + e.getMessage());
                }
                return GAGAL;
            } catch (RuntimeException e) {
                Log.w("TES_API", "Gagal membaca " + kata + ": " + e);
                return GAGAL;
            }
        }
        return DIBATASI;
    }

    private boolean jeda() {
        try {
            Thread.sleep(JEDA_ANTAR_REQUEST_MS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    // Pengambilan awal: bergiliran antar kelompok, tiap kelompok dari daftarnya sendiri
    public void build(Map<String, List<String>> kandidatPerJenis, Listener listener) {
        executor.execute(() -> {
            Map<String, List<QuestionWord>> kelompok = WordGrouper.buatKosong();
            Set<String> sudahAda = new HashSet<>();
            String[] jenisList = WordGrouper.JENIS_DIPAKAI;
            int[] indeks = new int[jenisList.length];
            int[] diminta = new int[jenisList.length];
            int jumlahRequest = 0;
            int gagalBeruntun = 0;
            boolean berhenti = false;
            boolean adaKemajuan = true;

            while (adaKemajuan && !berhenti) {
                adaKemajuan = false;

                for (int j = 0; j < jenisList.length && !berhenti; j++) {
                    String jenis = jenisList[j];
                    List<String> kandidat = kandidatPerJenis.get(jenis);
                    if (kandidat == null) continue;
                    if (kelompok.get(jenis).size() >= TARGET_PER_KELOMPOK) continue;
                    if (indeks[j] >= kandidat.size() || diminta[j] >= MAKS_REQUEST_PER_JENIS) continue;

                    if (dibatalkan) return;
                    String kata = kandidat.get(indeks[j]++);
                    diminta[j]++;
                    jumlahRequest++;
                    adaKemajuan = true;

                    int status = ambilKata(kata, jenis, kelompok, sudahAda);
                    if (status == DIBATASI) {
                        Log.w("TES_API", "Dibatasi server (429) terus-menerus, berhenti");
                        berhenti = true;
                        break;
                    }
                    if (status == OK) gagalBeruntun = 0;
                    else gagalBeruntun++;

                    if (gagalBeruntun >= MAKS_GAGAL_BERUNTUN) {
                        Log.w("TES_API", "Berhenti: " + gagalBeruntun + " kegagalan berturut-turut");
                        berhenti = true;
                        break;
                    }

                    Map<String, Integer> snapshot = new LinkedHashMap<>();
                    for (Map.Entry<String, List<QuestionWord>> e : kelompok.entrySet()) {
                        snapshot.put(e.getKey(), e.getValue().size());
                    }
                    if (dibatalkan) return;
                    main.post(() -> listener.onProgress(snapshot));

                    if (!jeda()) return;
                }
            }

            int total = 0;
            for (Map.Entry<String, List<QuestionWord>> e : kelompok.entrySet()) {
                Log.d("TES_API", "Hasil " + e.getKey() + ": " + e.getValue().size() + " kata");
                total += e.getValue().size();
            }
            Log.d("TES_API", "Selesai: request=" + jumlahRequest + ", total kata=" + total);

            if (dibatalkan) return;
            boolean hasil = total > 0;
            int req = jumlahRequest;
            main.post(() -> listener.onSelesai(hasil, kelompok, req));
        });
    }

    // Isi ulang SATU kelompok dengan kata baru dari daftarnya sendiri
    public void isiUlang(String jenis, List<String> kandidat, Set<String> dipakai,
                         IsiUlangListener listener) {
        executor.execute(() -> {
            Map<String, List<QuestionWord>> sementara = WordGrouper.buatKosong();
            Set<String> sudahAda = new HashSet<>(dipakai);
            int jumlahRequest = 0;
            int gagalBeruntun = 0;

            for (String kata : kandidat) {
                if (dibatalkan) return;
                if (sementara.get(jenis).size() >= TARGET_PER_KELOMPOK) break;
                if (jumlahRequest >= MAKS_REQUEST_ISI_ULANG) break;
                jumlahRequest++;

                int status = ambilKata(kata, jenis, sementara, sudahAda);
                if (status == DIBATASI) {
                    Log.w("TES_API", "Isi ulang dibatasi server (429), berhenti");
                    break;
                }
                if (status == OK) gagalBeruntun = 0;
                else gagalBeruntun++;

                if (gagalBeruntun >= MAKS_GAGAL_BERUNTUN) {
                    Log.w("TES_API", "Isi ulang berhenti: kegagalan berturut-turut");
                    break;
                }
                if (!jeda()) return;
            }

            List<QuestionWord> baru = new ArrayList<>(sementara.get(jenis));
            Log.d("TES_API", "Isi ulang " + jenis + ": " + baru.size()
                    + " kata baru, request=" + jumlahRequest);

            if (dibatalkan) return;
            int req = jumlahRequest;
            main.post(() -> listener.onSelesai(baru, req));
        });
    }

    public void batal() {
        dibatalkan = true;
        executor.shutdownNow();
    }
}