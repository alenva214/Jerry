package com.jerry.pet;

/** Detect brief low-energy utterances worth checking with offline speech recognition. */
final class QuietWake {
    static final int CAPACITY = 16000 * 4;
    private static final int MIN_VOICE = 16000 * 16 / 100; // 160 ms total speech
    private static final int END_GAP = 16000 / 2;
    private static final int MAX_UTTERANCE = 16000 * 7 / 2;
    private int length, speech, quiet;
    private boolean blocked;

    void clear() { length = speech = quiet = 0; blocked = false; }

    // Returns a window length (including lead-in) only for a brief quiet utterance.
    int frame(int n, boolean aboveNoise, boolean ordinaryVolume) {
        if (aboveNoise) quiet = 0;
        else quiet = Math.min(END_GAP, quiet + n);
        if (ordinaryVolume) blocked = true;
        if (blocked) {
            if (quiet >= END_GAP) clear();
            return 0;
        }
        if (aboveNoise) speech += n;
        if (speech == 0) return 0;
        length += n;
        if (length >= MAX_UTTERANCE) {
            clear();
            blocked = true;
        } else if (quiet >= END_GAP) {
            int window = speech >= MIN_VOICE ? length + 16000 / 4 : 0;
            clear();
            return window;
        }
        return 0;
    }
}
