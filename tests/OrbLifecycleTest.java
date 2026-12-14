package com.jerry.pet;

final class OrbLifecycleTest {
    private static void check(boolean value){if(!value)throw new AssertionError("Orb lifecycle");}
    public static void main(String[] args){
        check(OrbLifecycle.opacity(0,true)==0&&OrbLifecycle.opacity(1,true)==1);
        check(OrbLifecycle.opacity(0,false)==1&&OrbLifecycle.opacity(1,false)==0);
        check(Math.abs(OrbLifecycle.scale(1,true)-1)<.00001f&&OrbLifecycle.scale(1,false)<.12f);
        check(OrbLifecycle.sweep(.6f,true)>OrbLifecycle.sweep(.2f,true));
        check(OrbLifecycle.sweep(.6f,false)<OrbLifecycle.sweep(.2f,false));
        for(boolean up:new boolean[]{true,false}){
            check(OrbLifecycle.flare(0,up)==0&&OrbLifecycle.flare(1,up)==0);
            check(OrbLifecycle.flare(.4f,up)>.45f);
            for(int i=0;i<=100;i++){
                float s=OrbLifecycle.scale(i/100f,up);
                check(s>=.09f&&s<=1.031f);
            }
        }
        System.out.println("Orb ignition: bounded boot/settle, short flare, full shutdown");
    }
}
