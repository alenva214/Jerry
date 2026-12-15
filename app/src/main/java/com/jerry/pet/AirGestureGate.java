package com.jerry.pet;

/** Reproducible timing filter for binary near/far sensors. No data is persisted. */
final class AirGestureGate {
    enum Pattern { HOVER, DOUBLE_WAVE }
    private final Pattern pattern;
    private boolean sawFar,near;
    private long last=-1,nearAt=-1,firstWaveEnd=-1,spacing=-1;
    AirGestureGate(Pattern pattern){this.pattern=pattern;}
    boolean sample(boolean covered,long now){
        if(now<0||now<last)return false;
        last=now;
        if(!sawFar){if(!covered)sawFar=true;return false;}
        if(covered==near)return false;
        near=covered;
        if(near){nearAt=now;spacing=firstWaveEnd<0?-1:now-firstWaveEnd;return false;}
        if(nearAt<0)return false;
        long held=now-nearAt;nearAt=-1;
        if(pattern==Pattern.HOVER)return held>=720&&held<=2200;
        if(held<90||held>490){firstWaveEnd=-1;return false;}
        if(spacing>=105&&spacing<=650){firstWaveEnd=-1;return true;}
        firstWaveEnd=now;return false;
    }
    static boolean near(float value,float maximum){
        return Float.isFinite(value)&&Float.isFinite(maximum)&&maximum>0&&value>=0
            &&value<maximum&&value<Math.min(5f,maximum*.65f);
    }
}
