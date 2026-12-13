package com.jerry.pet;

/** Place Jerry's feet on the screen coordinate, clamping only to keep him onscreen. */
final class MoveTarget {
    static final float FOOT_X=104f/196f,FOOT_Y=177f/196f;
    final int left,top,actualFootX,actualFootY;
    private MoveTarget(int x,int y,int w,int h){
        left=x;top=y;actualFootX=x+Math.round(w*FOOT_X);actualFootY=y+Math.round(h*FOOT_Y);
    }
    static MoveTarget at(int x,int y,int left,int top,int right,int bottom,int w,int h){
        int toX=clamp(x-Math.round(w*FOOT_X),left,right-w);
        int toY=clamp(y-Math.round(h*FOOT_Y),top,bottom-h);
        return new MoveTarget(toX,toY,w,h);
    }
    private static int clamp(int value,int lo,int hi){return Math.max(lo,Math.min(Math.max(lo,hi),value));}
    static long duration(int dx,int dy,float density){
        return Math.max(300,Math.min(1200,Math.round(Math.hypot(dx,dy)/Math.max(1f,density)*1.45+265)));
    }
}
