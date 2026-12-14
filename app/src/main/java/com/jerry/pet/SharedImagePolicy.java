package com.jerry.pet;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** Pure validation shared by the Activity and host tests. */
final class SharedImagePolicy {
    private static final long PICKER_LIMIT_MS=120_000L;

    static boolean pickerKeepsChat(String pickerChat,String chat,long since,long now){
        return pickerChat!=null&&pickerChat.equals(chat)&&now>=since&&now-since<PICKER_LIMIT_MS;
    }

    static final int MAX_BYTES=24*1024*1024;
    static final int MAX_SIDE=8192;
    static final long MAX_PIXELS=42_000_000L;
    static boolean imageMime(String mime){
        return mime!=null&&mime.trim().toLowerCase(Locale.ROOT).matches("image/(?:\\*|[a-z0-9][a-z0-9.+_-]{0,60})");
    }
    static boolean contentUri(String scheme,String authority){
        return "content".equals(scheme)&&authority!=null&&!authority.isEmpty();
    }
    static boolean dimensions(int w,int h){
        return w>0&&h>0&&w<=MAX_SIDE&&h<=MAX_SIDE&&(long)w*h<=MAX_PIXELS;
    }
    static int sampleSize(int w,int h){
        if(!dimensions(w,h))throw new IllegalArgumentException("Image too large");
        int sample=1, longest=Math.max(w,h);
        while((long)longest>(long)sample*1280)sample*=2;
        return sample;
    }
    static InputStream bounded(InputStream source,int max){
        if(source==null||max<1)throw new IllegalArgumentException();
        return new FilterInputStream(source){
            private int left=max;
            @Override public int read()throws IOException{
                int b=in.read();if(b>=0)use(1);return b;
            }
            @Override public int read(byte[] bytes,int start,int length)throws IOException{
                if(length==0)return in.read(bytes,start,length);
                int n=in.read(bytes,start,Math.min(length,left+1));if(n>0)use(n);return n;
            }
            @Override public long skip(long length)throws IOException{
                long n=in.skip(Math.min(length,(long)left+1));if(n>0)use(n);return n;
            }
            @Override public boolean markSupported(){return false;}
            @Override public synchronized void mark(int limit){}
            @Override public synchronized void reset()throws IOException{throw new IOException("Cannot reset this stream");}
            @Override public int available()throws IOException{return Math.min(left,in.available());}
            private void use(long n)throws IOException{
                if(n>left){left=0;throw new IOException("Image is over 24 MB");}
                left-=(int)n;
            }
        };
    }
    private SharedImagePolicy(){}
}
