package com.jerry.pet;

/** Smoothed speech animation envelope with a 10% hard cap and no geometric motion in reduced mode. */
final class SpeechPulse {
    private float amount;
    float step(float seconds,float energy,float pitchHz,boolean reduced){
        if(reduced){amount=0;return 1;}
        float volume=unit(energy);
        float register=pitchHz>=70&&pitchHz<=380?unit((pitchHz-90)/175):0;
        float target=volume*(.080f+.020f*register);
        float dt=Float.isFinite(seconds)?Math.max(0,Math.min(seconds,.1f)):0;
        float smooth=(float)(1-Math.exp(-dt/(target>amount?.055:.135)));
        amount+=smooth*(target-amount);
        return 1+amount;
    }
    private static float unit(float v){return Float.isFinite(v)?Math.max(0,Math.min(1,v)):0;}
}
