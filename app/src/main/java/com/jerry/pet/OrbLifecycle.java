package com.jerry.pet;

/** Deterministic boot and shutdown envelopes. No geometry or window position changes. */
final class OrbLifecycle {
    private static float clamp(float t){return Float.isFinite(t)?Math.min(1,Math.max(0,t)):0;}
    private static float ease(float t){t=clamp(t);return t*t*(3-2*t);}
    static float scale(float t,boolean entering){
        t=clamp(t);
        if(entering)return t<.68f?.18f+.85f*ease(t/.68f):1.03f-.03f*ease((t-.68f)/.32f);
        return 1f-.90f*ease(t);
    }
    static float opacity(float t,boolean entering){
        t=clamp(t);
        return entering?ease(t/.55f):1f-ease((t-.12f)/.88f);
    }
    static float sweep(float t,boolean entering){
        float travel=ease(t);
        return entering?travel:1f-travel;
    }
    static float flare(float t,boolean entering){
        t=clamp(t);
        if(entering)return .8f*ease(t/.38f)*(1f-ease((t-.41f)/.59f));
        return .52f*ease(t/.32f)*(1f-ease((t-.41f)/.50f));
    }
}
