package com.jerry.pet;

import com.jerry.pet.JerryMotion.Pose;

public final class JerryMotionTest {
    private static void check(Pose got,Pose wanted){
        if(got!=wanted)throw new AssertionError("Wanted "+wanted+" but got "+got);
    }
    public static void main(String[] args){
        check(JerryMotion.select(true,true,true,true,true,true,Pose.LOVE,20,10),Pose.DRAG);
        check(JerryMotion.select(false,true,true,true,true,true,Pose.LOVE,20,10),Pose.TALK);
        check(JerryMotion.select(false,false,true,true,true,true,Pose.LOVE,20,10),Pose.LISTEN);
        check(JerryMotion.select(false,false,false,true,true,true,Pose.LOVE,20,10),Pose.THINK);
        check(JerryMotion.select(false,false,false,false,true,true,Pose.LOVE,20,10),Pose.LOVE);
        check(JerryMotion.select(false,false,false,false,true,true,Pose.LOVE,20,20),Pose.WALK);
        check(JerryMotion.select(false,false,false,false,false,true,null,0,10),Pose.SLEEP);
        check(JerryMotion.select(false,false,false,false,false,false,null,0,10),Pose.IDLE);
        if(Pose.values().length!=30||JerryMotion.tap(0)!=Pose.WAVE||JerryMotion.tap(5)!=Pose.HOP||JerryMotion.tap(10)!=Pose.WAVE)
            throw new AssertionError("Wrong gallery or tap cycle");
        if(JerryMotion.mouthFor('m')>=JerryMotion.mouthFor('i')||JerryMotion.mouthFor('o')<=JerryMotion.mouthFor('i'))
            throw new AssertionError("Closed, narrow, and rounded speech shapes should differ");
        check(JerryMotion.asked("aNNoYeD"),Pose.ANNOYED);
        check(JerryMotion.asked("jump"),Pose.HOP);
        check(JerryMotion.asked("skid stop"),Pose.SKID);
        check(JerryMotion.asked("listening"),null);
        System.out.println("JerryMotion: 30 poses, action precedence, tap cycle and voice cues passed");
    }
}
