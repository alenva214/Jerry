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
        RoutineSpec prior=new RoutineSpec("Morning",true,0,RoutineSpec.Target.NONE);
        RoutineSpec renamed=new RoutineSpec(prior.id,"Daily",prior.timerLabel,true,0,RoutineSpec.Target.NONE);
        check(renamed.id.equals(prior.id)&&renamed.timerName().equals(prior.timerName()));
        check(!prior.id.equals(new RoutineSpec("Morning",true,0,RoutineSpec.Target.NONE).id));
        check(RoutineSpec.validId(RoutineSpec.legacyId("Before")));
        RoutineSpec phone = new RoutineSpec("Tea",false,5,RoutineSpec.Target.CLOCK);
        RoutineSpec local = new RoutineSpec("Focus",false,25,RoutineSpec.Target.NONE);
        RoutineSpec open = new RoutineSpec("Clock",false,0,RoutineSpec.Target.CLOCK);
        if(!phone.phoneTimer()||phone.jarvisTimer()||local.phoneTimer()||!local.jarvisTimer()
            ||open.phoneTimer()||open.jarvisTimer())throw new AssertionError("Routine timer routing");
        System.out.println("Routine exact opt-in grammar and allowlisted steps passed");
    }
    private static void check(boolean value){if(!value)throw new AssertionError();}
    private static void invalid(Runnable r){try{r.run();throw new AssertionError();}catch(IllegalArgumentException expected){}}
}
