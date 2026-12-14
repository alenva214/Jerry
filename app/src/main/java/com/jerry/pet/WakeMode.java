package com.jerry.pet;

enum WakeMode {
    JARVIS(true,false,"“Hey Jarvis”"),
    FRIDAY(false,true,"“Hey Friday”"),
    BOTH(true,true,"“Hey Jarvis” or “Hey Friday”");
    final boolean jarvis,friday;
    final String label;
    WakeMode(boolean jarvis,boolean friday,String label){this.jarvis=jarvis;this.friday=friday;this.label=label;}
    CompanionLook match(boolean jarvisHit,boolean fridayHit){
        // If both models fire on the same audio packet, prefer the dedicated Jarvis model.
        return jarvis&&jarvisHit?CompanionLook.JARVIS:friday&&fridayHit?CompanionLook.FRIDAY:null;
    }
    static CompanionLook overrideLook(String value){
        if(CompanionLook.JARVIS.value.equals(value))return CompanionLook.JARVIS;
        if(CompanionLook.FRIDAY.value.equals(value))return CompanionLook.FRIDAY;
        return null;
    }
}
