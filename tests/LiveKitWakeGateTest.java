package com.jerry.pet;
public final class LiveKitWakeGateTest {
    public static void main(String[] args) {
        LiveKitWakeGate g = new LiveKitWakeGate();
        if (g.add(.9f) || g.add(.49f) || g.add(.5f) || g.add(Float.NaN)) throw new AssertionError();
        if (g.add(.5f) || !g.add(.5f) || g.add(1f) || g.add(1f)) throw new AssertionError();
        LiveKitWakeGate next = new LiveKitWakeGate();
        if (next.add(Float.POSITIVE_INFINITY) || next.add(.99f) || !next.add(.51f)) throw new AssertionError();
        System.out.println("LiveKit two-frame, inclusive-cutoff, reset and one-shot gate passed");
    }
}
