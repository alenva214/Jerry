package com.jerry.pet;

import java.util.Arrays;

final class QuietMicTest {
    private static final int FRAME = 640;
    private static void check(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
    }
    private static short[] alternating(int amplitude) {
        short[] out = new short[FRAME];
        for (int i = 0; i < out.length; i++) out[i] = (short) ((i % 2 == 0 ? 1 : -1) * amplitude);
        return out;
    }
    public static void main(String[] args) {
        QuietMic mic = new QuietMic();
        float[] out = new float[FRAME];
        short[] silence = new short[FRAME];
        for (int i = 0; i < 100; i++) check(!mic.read(silence, out), "Silence cannot start a command");
        for (float x : out) check(x == 0f, "Silence must stay silent");
        for (int i = 0; i < 100; i++) check(!mic.read(alternating(4), out), "Mic floor cannot start a command");
        check(Math.abs(out[FRAME-1]) < .0002, "Do not boost mic floor");
        short[] quiet = alternating(24);
        for (int i = 0; i < 4; i++) mic.read(quiet, out);
        check(mic.read(quiet, out), "Quiet speech level should hold the command open");
        check(Math.abs(out[FRAME-1]) > .007f && Math.abs(out[FRAME-1]) <= 16f * 24 / 32768, "Boost must be useful and bounded");
        short[] transientFrame = new short[FRAME];
        transientFrame[20] = Short.MAX_VALUE;
        mic.read(transientFrame, out);
        check(Math.abs(out[20]) <= 1, "No clipping on sudden loud arrivals");
        short[] normal = alternating(4200);
        for (int i = 0; i < 15; i++) check(mic.read(normal, out), "Normal speech should still work");
        check(Math.abs(out[FRAME-1] - normal[FRAME-1] / 32768f) < .0001f, "No steady amplification of normal speech");
        Arrays.fill(out, 1);
        check(!mic.read(silence, out), "No speech on silent frame after normal speech");
        System.out.println("QuietMic checks passed");
    }
}
