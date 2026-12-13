package com.jerry.pet;

import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import java.io.*;

/** A manually picked image, held in memory for one local-model question. */
final class ImageHold {
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static Bitmap pending;
    private static final Runnable expiration=ImageHold::clear;
    static Bitmap decode(Context c,Uri uri)throws IOException{
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        try(InputStream in=c.getContentResolver().openInputStream(uri)){
            if(in==null)throw new IOException();
            BitmapFactory.decodeStream(in,null,bounds);
        }
        if(bounds.outWidth<1||bounds.outHeight<1||bounds.outWidth>24000||bounds.outHeight>24000)throw new IOException();
        int sample=1;while(Math.max(bounds.outWidth,bounds.outHeight)/sample>1024)sample*=2;
        BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=sample;
        try(InputStream in=c.getContentResolver().openInputStream(uri)){
            if(in==null)throw new IOException();
            Bitmap result=BitmapFactory.decodeStream(in,null,options);
            if(result==null)throw new IOException();
            return result;
        }
    }
    static void supply(Bitmap image){
        clear();pending=image;ui.postDelayed(expiration,5*60_000L);
    }
    static Bitmap consume(){
        Bitmap result=pending;pending=null;ui.removeCallbacks(expiration);return result;
    }
    static void clear(){
        ui.removeCallbacks(expiration);
        if(pending!=null&&!pending.isRecycled())pending.recycle();
        pending=null;
    }
}
