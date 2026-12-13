package com.jerry.pet;

import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicBoolean;

/** Pin the published generic multimedia bundle, not a device-specific or text-only conversion. */
final class GemmaModel {
    static final long SIZE=2_588_147_712L;
    static final String URL="https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/0cf3bf1bda4b23e529296ca85ea8ba97807e027c/gemma-4-E2B-it.litertlm?download=true";
    private static final String SHA="181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c";
    static final AtomicBoolean importing=new AtomicBoolean();
    static File path(Context c){return new File(c.getFilesDir(),"gemma-4-E2B-it.litertlm");}
    static boolean installed(Context c){return path(c).isFile()&&path(c).length()==SIZE;}
    static boolean voiceEnabled(Context c){return installed(c)&&c.getSharedPreferences("pet",0).getBoolean("gemma_voice_experimental",false);}
    static void enableVoice(Context c,boolean on){c.getSharedPreferences("pet",0).edit().putBoolean("gemma_voice_experimental",on).apply();}

    static void install(Context c,Uri uri)throws Exception{
        File target=path(c),temp=new File(c.getFilesDir(),"gemma-import.part");
        if(temp.exists()&&!temp.delete())throw new IOException("Couldn’t clear an incomplete import.");
        if(c.getFilesDir().getUsableSpace()<SIZE+150_000_000L)
            throw new IOException("Free at least 2.8 GB more on the phone to import this model.");
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        try{
            long count=0;
            try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(temp)){
                if(in==null)throw new IOException("Couldn’t read the selected model.");
                byte[] chunk=new byte[1024*1024];
                for(int n;(n=in.read(chunk))!=-1;){
                    count+=n;
                    if(count>SIZE)throw new IOException("Choose the official 2.59 GB Gemma 4 E2B model.");
                    hash.update(chunk,0,n);out.write(chunk,0,n);
                }
                if(count!=SIZE)throw new IOException("That isn’t the complete 2.59 GB model. Download it again.");
                StringBuilder actual=new StringBuilder();
                for(byte b:hash.digest())actual.append(Character.forDigit((b>>>4)&15,16)).append(Character.forDigit(b&15,16));
                if(!SHA.contentEquals(actual))throw new IOException("This file doesn’t match the official Jerry download.");
                out.getFD().sync();
            }
            if(!temp.renameTo(target))throw new IOException("Couldn’t save the verified model.");

        }finally{temp.delete();}
    }
    private GemmaModel(){}
}
