package com.jerry.pet;

/** Quadratic movement within the safe screen rectangle, plus explicit off-screen endpoints. */
final class EmoRoute {
    final float x0,y0,x1,y1,cx,cy;
    EmoRoute(int x,int y,int endX,int endY,int left,int top,int right,int bottom,float bend){
        x0=x;y0=y;x1=endX;y1=endY;
        float dx=endX-x,dy=endY-y;
        float length=(float)Math.hypot(dx,dy);
        float offset=length<1||!Float.isFinite(bend)?0:Math.min(length*.35f,Math.abs(bend))*Math.signum(bend);
        float divisor=Math.max(1,length);
        cx=clamp((x0+x1)*.5f-dy*offset/divisor,Math.min(left,Math.min(x,endX)),Math.max(right,Math.max(x,endX)));
        cy=clamp((y0+y1)*.5f+dx*offset/divisor,Math.min(top,Math.min(y,endY)),Math.max(bottom,Math.max(y,endY)));
    }
    int x(float progress){return point(x0,cx,x1,progress);}
    int y(float progress){return point(y0,cy,y1,progress);}
    private static int point(float a,float b,float c,float t){
        t=Float.isFinite(t)?clamp(t,0,1):0;
        float s=1-t;
        return Math.round(s*s*a+2*s*t*b+t*t*c);
    }
    private static float clamp(float x,float min,float max){return Math.max(min,Math.min(max,x));}
}
