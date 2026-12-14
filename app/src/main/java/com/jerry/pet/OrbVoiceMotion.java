package com.jerry.pet;

/** Bounded speech envelope. Reduced motion overrides the user strength. */
final class OrbVoiceMotion {
    static final int DEFAULT_STRENGTH=65;
    private float body,detail,tilt;
    private float strength=DEFAULT_STRENGTH*.01f;
    void setStrength(int percent){
        strength=Math.max(0,Math.min(100,percent))*.01f;
        if(strength==0)body=detail=tilt=0;
    }
    float strength(){return strength;}
    void step(float dt,float energy,float pitchHz,boolean measured,boolean reduced){
        if(reduced||strength==0){body=detail=tilt=0;return;}
        dt=Float.isFinite(dt)?Math.max(0,Math.min(.1f,dt)):0;
        float level=Float.isFinite(energy)?Math.max(0,Math.min(1f,energy)):0;
        if(!measured)level*=.38f;
        body=follow(body,level,dt,.033f,.16f);
        detail=follow(detail,level,dt,.012f,.074f);
        float note=measured&&pitchHz>=70&&pitchHz<=380?(pitchHz-175)/150f:0;
        tilt=follow(tilt,Math.max(-1f,Math.min(1f,note))*level,dt,.07f,.13f);
    }
    float size(){return 1+strength*(.16f*body+.04f*transientPeak());}
    float energy(){return Math.min(1f,body*strength*1.65f);}
    float accents(){return Math.min(1f,strength*(1.15f*detail+1.40f*transientPeak()));}
    float tilt(){return .26f*strength*tilt;}
    private float transientPeak(){return Math.max(0f,detail-body);}
    private static float follow(float value,float target,float dt,float attack,float release){
        return value+(target-value)*(float)(1-Math.exp(-dt/(Math.abs(target)>Math.abs(value)?attack:release)));
    }
}
