package com.jerry.pet;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import java.util.UUID;

/** A single-use handoff to the explicitly opened manual chat. Main thread, RAM only. */
final class SharedImageDraft {
    static final String EXTRA="com.jerry.pet.IMAGE_DRAFT";
    private static final Handler UI=new Handler(Looper.getMainLooper());
    private static final long TIMEOUT=45_000;
    private static Bitmap pending;
    private static String nonce;

    static String stage(Bitmap bitmap){
        purge();
        nonce=UUID.randomUUID().toString();
        pending=bitmap;
        String token=nonce;
        UI.postDelayed(()->discard(token),TIMEOUT);
        return token;
    }
    static Bitmap take(String token){
        if(token==null||!token.equals(nonce))return null;
        Bitmap result=pending;pending=null;nonce=null;return result;
    }
    static void discard(String token){
        if(token!=null&&token.equals(nonce))purge();
    }
    private static void purge(){
        if(pending!=null&&!pending.isRecycled())pending.recycle();
        pending=null;nonce=null;
    }
    private SharedImageDraft(){}
}
