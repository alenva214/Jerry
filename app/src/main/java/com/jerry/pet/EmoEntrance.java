package com.jerry.pet;

/** A tiny pause at the edge, not a teleport or a continuous slide. */
final class EmoEntrance {
    private static float clamp(float x){return Float.isFinite(x)?Math.min(1,Math.max(0,x)):0;}
    private static float smooth(float x){x=clamp(x);return x*x*(3-2*x);}
    static boolean pause(float t,boolean leaving){return leaving?t<.23f:t>=.26f&&t<.43f;}
    static float position(float t,boolean leaving,float peek){
        t=clamp(t);peek=Math.max(.12f,Math.min(.68f,peek));
        if(leaving)return smooth((t-.23f)/.77f);
        if(t<.26f)return peek*smooth(t/.26f);
        return peek+(1-peek)*smooth((t-.43f)/.57f);
    }
}
