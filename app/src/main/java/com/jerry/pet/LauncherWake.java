package com.jerry.pet;

/** A launcher action can summon the orb, but not the mic or any phone command. */
final class LauncherWake {
    static final String PREF="orb_on_launcher";
    static final String WAKE="com.jerry.pet.shortcut.WAKE";
    static final String DASHBOARD="com.jerry.pet.shortcut.DASHBOARD";
    static final String MAIN="android.intent.action.MAIN";
    static boolean shouldWake(String action,boolean launcherCategory,boolean optedIn,boolean locked){
        return !locked&&(WAKE.equals(action)||(optedIn&&launcherCategory&&MAIN.equals(action)));
    }
    private LauncherWake(){}
}
