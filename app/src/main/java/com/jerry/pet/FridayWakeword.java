package com.jerry.pet;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

/** Local keyword-only decoder. It does not use command transcription, networking or audio files. */
final class FridayWakeword implements AutoCloseable {
    private static final String ROOT = "vosk-model-small-en-us-0.15/";
    private static final Set<String> FILES = new java.util.HashSet<>(java.util.Arrays.asList(
        "am/final.mdl", "graph/disambig_tid.int", "graph/HCLr.fst", "graph/Gr.fst",
        "graph/phones/word_boundary.int", "conf/model.conf", "conf/mfcc.conf",
        "ivector/splice.conf", "ivector/final.dubm", "ivector/global_cmvn.stats",
        "ivector/final.ie", "ivector/online_cmvn.conf", "ivector/final.mat"));
    private final Model model;
    private final Recognizer recognizer;

    FridayWakeword(Context context, BooleanSupplier alive) throws IOException {
        model = new Model(prepare(context, alive));
        boolean ready = false;
        try {
            Recognizer candidate = new Recognizer(model, 16000f, FridayPhrase.GRAMMAR);
            try { candidate.setWords(true); }
            catch (RuntimeException | LinkageError e) { candidate.close(); throw e; }
            recognizer = candidate;
            ready = true;
        } finally {
            if (!ready) model.close();
        }
    }

    boolean accept(short[] pcm) throws JSONException {
        if (!recognizer.acceptWaveForm(pcm, pcm.length)) return false;
        JSONObject result = new JSONObject(recognizer.getResult());
        JSONArray words = result.optJSONArray("result");
        if (words == null || words.length() != 2) return false;
        JSONObject first = words.optJSONObject(0), second = words.optJSONObject(1);
        return first != null && second != null && FridayPhrase.matches(result.optString("text"),
            first.optString("word"), first.optDouble("conf"), second.optString("word"), second.optDouble("conf"));
    }

    @Override public void close() {
        try { recognizer.close(); } finally { model.close(); }
    }

    private static synchronized String prepare(Context context, BooleanSupplier alive) throws IOException {
        File dir = new File(context.getNoBackupFilesDir(), "friday-vosk-en-0.15-30f26242");
        File ready = new File(dir, ".ready");
        if (ready.isFile()) {
            boolean complete = true;
            for (String name : FILES) if (new File(dir, name).length() == 0) complete = false;
            if (complete) return dir.getPath();
            if (!ready.delete()) throw new IOException("Could not reset model");
        }
        Set<String> missing = new java.util.HashSet<>(FILES);
        long total = 0;
        try (ZipInputStream archive = new ZipInputStream(context.getAssets().open("voice/wake/friday-vosk.zip"))) {
            byte[] buffer = new byte[65536];
            for (ZipEntry entry; (entry = archive.getNextEntry()) != null;) {
                if (!alive.getAsBoolean()) throw new IOException("Voice wake stopped");
                String path = entry.getName();
                if (entry.isDirectory() || !path.startsWith(ROOT)) continue;
                String name = path.substring(ROOT.length());
                if (!missing.remove(name)) continue;
                File file = new File(dir, name);
                if (!file.getParentFile().isDirectory() && !file.getParentFile().mkdirs())
                    throw new IOException("No model directory");
                try (FileOutputStream out = new FileOutputStream(file)) {
                    for (int n; (n = archive.read(buffer)) != -1;) {
                        if (!alive.getAsBoolean() || (total += n) > 80000000L)
                            throw new IOException("Voice wake model unpacking stopped");
                        out.write(buffer, 0, n);
                    }
                }
                if (file.length() == 0) throw new IOException("Empty model file");
            }
        }
        if (!missing.isEmpty() || !alive.getAsBoolean() || !ready.createNewFile())
            throw new IOException("Incomplete model");
        return dir.getPath();
    }
}
