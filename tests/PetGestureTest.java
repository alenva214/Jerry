package com.jerry.pet;
import static com.jerry.pet.PetGesture.Action.*;
final class PetGestureTest {
    private static void check(PetGesture.Action actual,PetGesture.Action expected){
        if(actual!=expected)throw new AssertionError("Expected "+expected+" got "+actual);
    }
    private static void tap(PetGesture p,long at){ check(p.down(at),NONE);check(p.up(at+50),NONE); }
    public static void main(String[] args){
        PetGesture p=new PetGesture();
        tap(p,0);check(p.advance(330),NONE);check(p.advance(340),REACT);
        check(p.down(1000),NONE);check(p.advance(1309),NONE);check(p.advance(1310),TALK_START);
        check(p.up(2000),TALK_STOP);
        tap(p,3000);tap(p,3150);check(p.advance(3489),NONE);check(p.advance(3490),LOCK_START);
        p.lock(true);check(p.down(3550),NONE);check(p.advance(4000),NONE);check(p.up(4000),LOCK_STOP);p.lock(false);
        tap(p,5000);check(p.down(5200),NONE);check(p.advance(7199),NONE);check(p.advance(7200),SCREEN);check(p.up(7240),NONE);check(p.advance(9000),NONE);
        tap(p,10000);tap(p,10100);check(p.down(10200),NONE);check(p.up(10260),CLEAR);check(p.advance(10600),NONE);
        check(p.down(11000),NONE);p.drag();check(p.advance(12100),NONE);check(p.up(12500),NONE);
        check(p.down(13000),NONE);check(p.advance(13400),TALK_START);check(p.cancel(),TALK_CANCEL);check(p.up(13500),NONE);
        tap(p,14000);check(p.down(14100),NONE);check(p.cancel(),NONE);check(p.advance(17000),NONE);
        p.lock(true);check(p.down(17500),NONE);p.drag();check(p.up(17600),NONE);p.lock(false);
        System.out.println("Pet gestures: press/release, locked mic, screenshot, triple clear, drag, and cancellation passed");
    }
}
