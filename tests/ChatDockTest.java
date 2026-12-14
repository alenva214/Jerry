package com.jerry.pet;
final class ChatDockTest {
    static void is(ChatDock d,int x,int y,int w,int h){
        if(d.x!=x||d.y!=y||d.w!=w||d.h!=h)throw new AssertionError(d.x+","+d.y+","+d.w+","+d.h);
    }
    public static void main(String[] args){
        is(ChatDock.clamp(0,24,400,800,40,60,300,250,240,190),40,60,300,250);
        is(ChatDock.clamp(0,24,400,800,385,740,300,250,240,190),100,550,300,250);
        is(ChatDock.clamp(10,20,260,185,-200,-100,900,1000,240,190),10,20,250,165);
        is(ChatDock.clamp(10,20,410,800,40,60,90,100,240,190),40,60,240,190);
        if(ChatDock.defaultWidth(360,224,276)!=252||ChatDock.defaultWidth(600,224,276)!=276||
            ChatDock.defaultWidth(180,224,276)!=180)throw new AssertionError("compact default");
        System.out.println("Mini chat bounds: dragged, resized, rotation and small-display clamping passed");
    }
}
