package com.jerry.pet;

/** The dust layer breathes independently. Nothing here moves the shell, rails, or touch target. */
final class OrbHalo {
    static final float BASE_LIMIT=90f, SAFE_LIMIT=97f;
    private OrbHalo(){}
    static float radius(float base,float energy,float accent,float stagger,boolean reduced){
        float r=Math.max(0f,Math.min(BASE_LIMIT,base));
        if(reduced)return r;
        float burst=unit(.86f*unit(energy)+.44f*unit(accent));
        float outer=unit((r-37f)/42f);
        return Math.min(SAFE_LIMIT,r+burst*outer*(13f+15f*unit(stagger)));
    }
    private static float unit(float value){return Float.isFinite(value)?Math.max(0f,Math.min(1f,value)):0f;}
}
