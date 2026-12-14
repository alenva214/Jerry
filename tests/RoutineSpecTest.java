package com.jerry.pet;
public final class RoutineSpecTest {
    public static void main(String[] args){
        check("Morning".equals(RoutineSpec.request("Run routine Morning.")));
        check(RoutineSpec.request("Run routine Morning; open Chrome")==null);
        check(RoutineSpec.request("Jarvis run routine Morning")==null);
        check(RoutineSpec.request("Run routine Morning\nthen call")==null);
        check(new RoutineSpec("Morning",true,5,RoutineSpec.Target.WIFI).timerName().equals("Routine: Morning"));
        invalid(()->new RoutineSpec("Gone",false,121,RoutineSpec.Target.NONE));
        invalid(()->new RoutineSpec("Empty",false,0,RoutineSpec.Target.NONE));
        invalid(()->new RoutineSpec("Bad; open browser",true,0,RoutineSpec.Target.NONE));
        System.out.println("Routine exact opt-in grammar and allowlisted steps passed");
    }
    private static void check(boolean value){if(!value)throw new AssertionError();}
    private static void invalid(Runnable r){try{r.run();throw new AssertionError();}catch(IllegalArgumentException expected){}}
}
