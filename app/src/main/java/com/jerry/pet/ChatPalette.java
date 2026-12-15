package com.jerry.pet;

import android.content.Context;

/** Shared UI palette. Profile accents never alter either avatar. */
final class ChatPalette {
    final int canvas=0xff101421;
    final int surface=0xff191e2b;
    final int raised=0xff20283a;
    final int border=0xff48546d;
    final int text=0xfff2f5fc;
    final int muted=0xffa9b5cd;
    final int ink=0xff101421;
    final int accent;
    private ChatPalette(CompanionLook profile){
        accent=profile==CompanionLook.JARVIS?0xffffc278:0xffa6e9ff;
    }
    static ChatPalette of(Context c){return new ChatPalette(ProfileScope.of(c));}
}
