package com.jerry.pet;

public final class WakeLatchTest {
    private static void check(boolean valid){if(!valid)throw new AssertionError();}
    public static void main(String[] args){
        WakeLatch latch=new WakeLatch();
        check(latch.check(0,true)==WakeLatch.Result.NONE);
        latch.set(100);
        check(latch.check(150,false)==WakeLatch.Result.WAIT);
        check(latch.check(30_099,true)==WakeLatch.Result.SUMMON);
        check(!latch.pending()&&latch.check(30_099,true)==WakeLatch.Result.NONE);
        latch.set(100);
        check(latch.check(30_100,true)==WakeLatch.Result.EXPIRED);
        latch.set(500);
        check(latch.check(499,true)==WakeLatch.Result.EXPIRED);
        latch.set(500);latch.clear();
        check(latch.check(501,true)==WakeLatch.Result.NONE);
        System.out.println("Wake latch: locked never summons, unlock once within 30s, late and cleared detections ignored");
    }
}
