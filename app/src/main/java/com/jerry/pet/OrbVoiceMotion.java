package com.jerry.pet;

/** Audio envelope followers for a small full-orb swell, quick syllabic highlights and pitch tilt. */
final class OrbVoiceMotion {
    private float body,detail,tilt;
    void step(float dt,float energy,float pitchHz,boolean measured,boolean reduced){
        if(reduced){body=detail=tilt=0;return;}
        dt=Float.isFinite(dt)?Math.max(0,Math.min(.1f,dt)):0;
        float level=Float.isFinite(energy)?Math.max(0,Math.min(1f,energy)):0;
        if(!measured)level*=.40f;
        body=follow(body,level,dt,.046f,.16f);
        detail=follow(detail,level,dt,.022f,.087f);
        float note=measured&&pitchHz>=70&&pitchHz<=380?(pitchHz-175)/150f:0;
        tilt=follow(tilt,Math.max(-1f,Math.min(1f,note))*level,dt,.085f,.13f);
    }
    float size(){return 1+.085f*body;}
    float energy(){return body;}
    float accents(){return Math.max(0,Math.min(1f,detail+.80f*(detail-body)));}
    float tilt(){return .155f*tilt;}
    private static float follow(float value,float target,float dt,float attack,float release){
        return value+(target-value)*(float)(1-Math.exp(-dt/(Math.abs(target)>Math.abs(value)?attack:release)));
    }
}
