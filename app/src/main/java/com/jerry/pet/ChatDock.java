package com.jerry.pet;

/** Pure bounds logic shared by floating chat placement, dragging and resizing. */
final class ChatDock {
    final int x,y,w,h;
    private ChatDock(int x,int y,int w,int h){this.x=x;this.y=y;this.w=w;this.h=h;}
    static int defaultWidth(int available,int compact,int preferred){
        return Math.max(1,Math.min(available,Math.max(compact,Math.min(preferred,Math.round(available*.70f)))));
    }
    static ChatDock clamp(int left,int top,int right,int bottom,int x,int y,int w,int h,int minW,int minH){
        int areaW=Math.max(1,right-left),areaH=Math.max(1,bottom-top);
        w=Math.max(Math.min(minW,areaW),Math.min(areaW,w));
        h=Math.max(Math.min(minH,areaH),Math.min(areaH,h));
        return new ChatDock(Math.max(left,Math.min(right-w,x)),Math.max(top,Math.min(bottom-h,y)),w,h);
    }
}
