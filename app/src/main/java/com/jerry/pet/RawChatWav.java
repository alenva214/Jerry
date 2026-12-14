package com.jerry.pet;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Unprocessed mono PCM16 with a RIFF/WAVE header at the recorder's native sample rate. */
final class RawChatWav {
    static void write(OutputStream out,short[] pcm,int count,int rate)throws IOException{
        if(pcm==null||count<1||count>pcm.length||rate<8000||rate>48000||count>rate*28)
            throw new IllegalArgumentException("Invalid voice clip");
        int bytes=count*2;
        tag(out,"RIFF");number(out,36+bytes,4);tag(out,"WAVE");tag(out,"fmt ");
        number(out,16,4);number(out,1,2);number(out,1,2);number(out,rate,4);
        number(out,rate*2,4);number(out,2,2);number(out,16,2);tag(out,"data");number(out,bytes,4);
        byte[] buffer=new byte[8192];
        try{
            for(int i=0;i<count;){
                int samples=Math.min(buffer.length/2,count-i);
                for(int n=0;n<samples;n++,i++){short v=pcm[i];buffer[n*2]=(byte)v;buffer[n*2+1]=(byte)(v>>8);}
                out.write(buffer,0,samples*2);
            }
        }finally{java.util.Arrays.fill(buffer,(byte)0);}
    }
    private static void tag(OutputStream out,String tag)throws IOException{out.write(tag.getBytes(StandardCharsets.US_ASCII));}
    private static void number(OutputStream out,int value,int bytes)throws IOException{
        for(int i=0;i<bytes;i++)out.write(value>>>(i*8)&255);
    }
    private RawChatWav(){}
}
