package com.jerry.pet;

/** A one-shot positive latch; scores below cutoff break the consecutive run. */
final class LiveKitWakeGate {
    static final float THRESHOLD = .5f;
    static final int FRAMES = 2;
    private int consecutive;
    private boolean accepted;
    boolean add(float score) {
        if (accepted) return false;
        if (!Float.isFinite(score) || score < THRESHOLD) {
            consecutive = 0;
            return false;
        }
        if (++consecutive < FRAMES) return false;
        accepted = true;
        return true;
    }
}
