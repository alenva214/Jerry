package com.jerry.pet;

import android.content.Context;

/** Profile-local read-aloud preference; never starts a microphone. */
final class TypedReplySpeech {
    private static final String KEY="speak_typed_replies";
    static boolean enabled(Context c){
        return ProfileScope.prefs(c).getBoolean(KEY,ProfileScope.of(c)==CompanionLook.JARVIS);
    }
    static void set(Context c,boolean enabled){ProfileScope.prefs(c).edit().putBoolean(KEY,enabled).apply();}
    private TypedReplySpeech(){}
}
