package com.jerry.pet;

/** Holds only a timestamp, never audio. A locked detection cannot unlock Android. */
final class WakeLatch {
    static final long WAIT_MS=30_000;
    enum Result { NONE, WAIT, SUMMON, EXPIRED }
    private long time=-1;
    boolean pending(){return time>=0;}
    void set(long now){time=now;}
    void clear(){time=-1;}
    Result check(long now,boolean unlocked){
        if(!pending())return Result.NONE;
        if(now<time||now-time>=WAIT_MS){clear();return Result.EXPIRED;}
        if(!unlocked)return Result.WAIT;
        clear();return Result.SUMMON;
    }
}
