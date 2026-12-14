package com.jerry.pet;

import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import java.io.*;

/** The latest user-picked or consented screenshot, in RAM only. Main-thread owned. */
final class ImageHold {
    private static Bitmap pending;
    private static long version;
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
    static void supply(Bitmap image){clear();pending=image;}
    static boolean hasImage(){return pending!=null&&!pending.isRecycled();}
    static long version(){return version;}
    static Bitmap snapshot(){
        if(pending==null||pending.isRecycled())return null;
        try{return pending.copy(Bitmap.Config.ARGB_8888,false);}
        catch(RuntimeException|OutOfMemoryError e){return null;}
    }
    static void clear(){
        version++;
        if(pending!=null&&!pending.isRecycled())pending.recycle();
        pending=null;
    }
}
