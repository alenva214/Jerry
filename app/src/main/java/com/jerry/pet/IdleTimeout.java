package com.jerry.pet;

/** Single persisted timeout for the floating core; clock values are elapsed time, not wall time. */
final class IdleTimeout {
    static final String KEY="idle_seconds";
    static final int MIN=5, MAX=60, DEFAULT=60;
    static int clamp(int seconds){return Math.max(MIN,Math.min(MAX,seconds));}
    static boolean elapsed(long now,long last,int seconds){return now-last>=1000L*clamp(seconds);}
    private IdleTimeout(){}
}
