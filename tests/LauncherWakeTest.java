package com.jerry.pet;

final class LauncherWakeTest {
    private static void check(boolean expected,String action,boolean category,boolean opt,boolean locked){
        if(LauncherWake.shouldWake(action,category,opt,locked)!=expected)throw new AssertionError(action);
    }
    public static void main(String[] args){
        check(false,LauncherWake.MAIN,true,false,false);
        check(true,LauncherWake.MAIN,true,true,false);
        check(false,LauncherWake.MAIN,false,true,false);
        check(false,LauncherWake.MAIN,true,true,true);
        check(true,LauncherWake.WAKE,false,false,false);
        check(false,LauncherWake.WAKE,false,true,true);
        check(false,LauncherWake.DASHBOARD,true,true,false);
        check(false,null,true,true,false);
        System.out.println("Launcher wake: opt-in, legitimate launcher action, locked refusal, separate Dashboard");
    }
}
