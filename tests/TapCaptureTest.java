package com.jerry.pet;

import static com.jerry.pet.TapCapture.Next.*;

final class TapCaptureTest {
    static void check(Object actual,Object wanted){
        if(!actual.equals(wanted))throw new AssertionError("Expected "+wanted+", got "+actual);
    }
    static TapCapture.Next advance(TapCapture gate,int n,boolean spoken){
        TapCapture.Next result=WAIT;
        for(int i=0;i<n;i++)result=gate.frame(TapCapture.CHUNK,spoken);
        return result;
    }
    public static void main(String[] args){
        TapCapture gate=new TapCapture();
        check(advance(gate,174,false),WAIT);
        check(advance(gate,1,false),EMPTY);
        gate=new TapCapture();
        check(advance(gate,2,true),WAIT);
        check(advance(gate,1,false),WAIT);
        check(advance(gate,3,true),STARTED);
        check(advance(gate,19,false),WAIT);
        check(advance(gate,1,true),WAIT);
        check(advance(gate,19,false),WAIT);
        check(advance(gate,1,false),DONE);
        gate=new TapCapture();
        check(advance(gate,3,true),STARTED);
        check(advance(gate,320,true),WAIT);
        check(advance(gate,1,true),DONE);
        System.out.println("TapCapture: silence, bounce, end gap and time limit passed");
    }
}
