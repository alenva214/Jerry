package com.jerry.pet;
final class WakeModeTest {
    public static void main(String[] args){
        if(WakeMode.BOTH.match(true,false)!=CompanionLook.JARVIS||
           WakeMode.BOTH.match(false,true)!=CompanionLook.FRIDAY||
           WakeMode.BOTH.match(false,false)!=null||
           WakeMode.BOTH.match(true,true)!=CompanionLook.JARVIS)throw new AssertionError("both mode");
        if(WakeMode.FRIDAY.match(true,false)!=null||WakeMode.JARVIS.match(false,true)!=null)
            throw new AssertionError("single mode");
        if(WakeMode.overrideLook("jarvis")!=CompanionLook.JARVIS||WakeMode.overrideLook("friday")!=CompanionLook.FRIDAY||
           WakeMode.overrideLook(null)!=null||WakeMode.overrideLook("unsupported")!=null)
            throw new AssertionError("session-only route");
        System.out.println("Wake mode: both phrases, collision priority and session-only look override passed");
    }
}
