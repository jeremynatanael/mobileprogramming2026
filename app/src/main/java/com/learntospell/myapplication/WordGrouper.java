package com.learntospell.myapplication;

import android.util.Log;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class WordGrouper {
    public static final String[] JENIS_DIPAKAI = {"noun", "verb", "adjective"};

    public static Map<String, List<QuestionWord>> buatKosong() {
        Map<String, List<QuestionWord>> kelompok = new LinkedHashMap<>();
        for (String j : JENIS_DIPAKAI) kelompok.put(j, new ArrayList<>());
        return kelompok;
    }

    public static boolean semuaPenuh(Map<String, List<QuestionWord>> kelompok, int target) {
        for (List<QuestionWord> daftar : kelompok.values()) {
            if (daftar.size() < target) return false;
        }
        return true;
    }

    public static void tambahUntuk(WordEntry entry, String jenis,
                                   Map<String, List<QuestionWord>> kelompok,
                                   Set<String> sudahAda, int target) {
        if (entry == null || entry.word == null) {
            Log.d("TES_GROUP", "entry kosong atau tanpa word");
            return;
        }
        if (entry.meanings == null || entry.meanings.isEmpty()) {
            Log.d("TES_GROUP", entry.word + ": tanpa meanings");
            return;
        }
        List<QuestionWord> daftar = kelompok.get(jenis);
        if (daftar == null || daftar.size() >= target) return;

        String kunci = entry.word.toLowerCase();
        if (sudahAda.contains(kunci)) return;            // satu kata hanya di satu kelompok

        boolean adaJenis = false;
        StringBuilder jenisAda = new StringBuilder();
        for (Meaning m : entry.meanings) {
            jenisAda.append(m.partOfSpeech).append(' ');
            if (m.partOfSpeech == null || !m.partOfSpeech.equalsIgnoreCase(jenis)) continue;
            adaJenis = true;
            QuestionWord q = buatSoal(entry.word, jenis, cariAudio(entry), m);
            if (q != null) {
                daftar.add(q);
                sudahAda.add(kunci);
                Log.d("TES_GROUP", entry.word + " DITERIMA sebagai " + jenis);
                return;
            }
        }
        Log.d("TES_GROUP", entry.word + " (" + jenis + ") DITOLAK: "
                + (adaJenis ? "tanpa definisi" : "tidak punya arti " + jenis
                + ", jenis yang ada: " + jenisAda));
    }

    private static QuestionWord buatSoal(String word, String jenis, String audio, Meaning m) {
        String definisi = null;
        String contoh = null;
        String sinonim = pertama(m.synonyms);

        if (m.definitions != null) {
            for (Definition d : m.definitions) {
                if (definisi == null && ada(d.definition)) definisi = d.definition;
                if (contoh == null && ada(d.example)) contoh = d.example;
                if (sinonim == null) sinonim = pertama(d.synonyms);
            }
        }
        if (definisi == null) return null;
        return new QuestionWord(word, jenis, definisi, contoh, sinonim, audio);
    }

    private static String cariAudio(WordEntry entry) {
        if (entry.phonetics == null) return null;
        for (Phonetic p : entry.phonetics) {
            if (ada(p.audio)) {
                String url = p.audio.trim();
                if (url.startsWith("//")) {
                    url = "https:" + url;
                }
                return url;
            }
        }
        return null;
    }

    private static String pertama(List<String> daftar) {
        if (daftar == null) return null;
        for (String s : daftar) {
            if (ada(s)) return s;
        }
        return null;
    }

    private static boolean ada(String s) {
        return s != null && !s.trim().isEmpty();
    }
}