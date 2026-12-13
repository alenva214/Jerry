package com.jerry.pet;

/** Bounded, in-memory front end for the 16 kHz microphone stream. */
final class QuietMic {
    private static final double MIN_NOISE = 0.00010;
    private static final double MAX_GAIN = 16.0;
    private double noise = MIN_NOISE;
    private double envelope;
    private double gain = 1.0;
    private double level;
    private boolean aboveNoise;

    // One frame (normally 40 ms). Preserve the original signal for the fast wake model.
    boolean read(short[] input, float[] output) { return read(input, output, null); }

    boolean read(short[] input, float[] output, float[] raw) {
        double squares = 0;
        float peak = 0;
        for (int i = 0; i < output.length; i++) {
            float value = input[i] / 32768f;
            output[i] = value;
            if (raw != null) raw[i] = value;
            squares += value * value;
            peak = Math.max(peak, Math.abs(value));
        }
        double rms = Math.sqrt(squares / output.length);
        // Learn the background from low-energy frames, not from the command itself.
        if (rms < noise * 2.5) {
            noise = Math.max(MIN_NOISE, noise + (rms - noise) * (rms < noise ? .13 : .018));
        } else if (rms < .004) {
            noise += .000002; // Slowly follow a newly raised floor without swallowing a phrase.
        }
        envelope = Math.max(rms, envelope * .87);
        double aboveFloor = Math.max(0, Math.min(1, (envelope / noise - 1.5) / 2));
        double boost = Math.max(1, Math.min(MAX_GAIN, .035 / Math.max(envelope, MIN_NOISE)));
        double desired = 1 + (boost - 1) * aboveFloor;
        double nextGain = gain + (desired - gain) * (desired > gain ? .65 : .38);
        // Back off immediately on a sudden loud sound rather than clipping the input.
        double limit = Math.max(1, .98 / Math.max(peak, MIN_NOISE));
        double previous = Math.min(gain, limit);
        gain = Math.min(nextGain, limit);
        for (int i = 0; i < output.length; i++) {
            output[i] *= (float) (previous + (gain - previous) * (i + 1) / output.length);
        }
        level = rms;
        aboveNoise = rms > Math.max(.00024, noise * 1.9);
        return aboveNoise && rms * ((previous + gain) / 2) > .004;
    }

    boolean aboveNoise() { return aboveNoise; }
    boolean ordinaryVolume() { return level > .035; }
}
