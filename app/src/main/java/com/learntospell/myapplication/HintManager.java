package com.learntospell.myapplication;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.regex.Pattern;

public class HintManager {

    public static final int JATAH_PER_SESI = 5;

    private static final String NAMA_PREF = "hint_prefs";
    private static final String KEY_SISA = "sisa_hint";
    private static final String KEY_TOTAL = "total_hint_dipakai";

    private final SharedPreferences prefs;

    public HintManager(Context context) {
        prefs = context.getSharedPreferences(NAMA_PREF, Context.MODE_PRIVATE);
    }

    public int getSisaHint() {
        return prefs.getInt(KEY_SISA, JATAH_PER_SESI);
    }

    public int getTotalDipakai() {
        return prefs.getInt(KEY_TOTAL, 0);
    }

    // Mengembalikan true jika hint berhasil dipakai, false jika jatah habis
    public boolean pakaiHint() {
        int sisa = getSisaHint();
        if (sisa <= 0) return false;

        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(KEY_SISA, sisa - 1);
        editor.putInt(KEY_TOTAL, getTotalDipakai() + 1);
        editor.apply();
        return true;
    }

    // Dipanggil saat sesi baru dimulai
    public void resetSesi() {
        prefs.edit().putInt(KEY_SISA, JATAH_PER_SESI).apply();
    }

    // Ganti kata jawaban di dalam kalimat contoh dengan ____
    public static String samarkanKata(String kalimat, String kata) {
        if (kalimat == null || kata == null) return kalimat;
        return kalimat.replaceAll("(?i)\\b" + Pattern.quote(kata) + "\\w*", "____");
    }

    // Teks hint untuk satu soal; null jika tidak ada hint sama sekali
    public static String buatTeksHint(QuestionWord qw) {
        if (qw == null) return null;
        if (qw.example != null && !qw.example.trim().isEmpty()) {
            return "Hint: \"" + samarkanKata(qw.example, qw.word) + "\"";
        }
        if (qw.synonym != null && !qw.synonym.trim().isEmpty()) {
            return "Hint (sinonim): " + qw.synonym;
        }
        return null;
    }
}