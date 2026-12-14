package com.jerry.pet;

/** Conservative gate in addition to the device's live emergency-number check. */
final class DirectCallPolicy {
    static boolean ordinary(String canonical){
        return canonical!=null&&canonical.matches("(?:[0-9]{7,15}|\\+[1-9][0-9]{6,14})");
    }
    private DirectCallPolicy(){}
}
