package com.jerry.pet;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Bounds and validates the file before passing it to the native model. */
final class AudioClip {
    private static final int MAX_BYTES = 8 * 1024 * 1024;

    static byte[] read(InputStream input) throws IOException {
        if (input == null) throw new IOException("Can't open that audio file.");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = input.read(buf)) != -1;) {
            if (out.size() + n > MAX_BYTES) throw new IOException("Choose a WAV file under 8 MB.");
            out.write(buf, 0, n);
        }
        byte[] wav = out.toByteArray();
        if (wav.length < 44 || !tag(wav, 0, "RIFF") || !tag(wav, 8, "WAVE")
                || u32(wav, 4) != wav.length - 8L) throw formatError();
        boolean format = false, samples = false;
        for (int start = 12; start <= wav.length - 8;) {
            long size = u32(wav, start + 4);
            long next = start + 8L + size + (size & 1);
            if (next > wav.length) throw formatError();
            if (tag(wav, start, "fmt ")) {
                if (size < 16 || u16(wav, start + 8) != 1 || u16(wav, start + 10) != 1
                    || u32(wav, start + 12) != 16000 || u16(wav, start + 22) != 16) throw formatError();
                format = true;
            }
            if (tag(wav, start, "data")) samples = size > 0 && (size & 1) == 0;
            start = (int) next;
        }
        if (!format || !samples) throw formatError();
        return wav;
    }

    private static IOException formatError() {
        return new IOException("Choose a mono 16 kHz, 16-bit PCM WAV for the offline model.");
    }
    private static boolean tag(byte[] data, int i, String name) {
        return new String(data, i, 4, StandardCharsets.US_ASCII).equals(name);
    }
    private static int u16(byte[] data, int i) {
        return (data[i] & 255) | ((data[i + 1] & 255) << 8);
    }
    private static long u32(byte[] data, int i) {
        return u16(data, i) | ((long) u16(data, i + 2) << 16);
    }
}
