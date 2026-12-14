package com.jerry.pet;

/** Cosmetic choice only. Never changes model, wake settings, package or conversation storage. */
enum CompanionLook {
    FRIDAY("friday", "Friday robot"), JARVIS("jarvis", "Jarvis orb");
    static final String KEY="companion_appearance";
    final String value,label;
    CompanionLook(String value,String label){this.value=value;this.label=label;}
    static CompanionLook parse(String value){return JARVIS.value.equals(value)?JARVIS:FRIDAY;}
}
