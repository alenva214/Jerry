package com.jerry.pet;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Personal BYOK. Separate per-profile Keystore aliases and app-private, no-backup ciphertext. */
final class CloudKeyVault {
    private static AtomicFile file(Context c,GeminiChoice model){
        return new AtomicFile(new File(c.getNoBackupFilesDir(),(model.groq()?"cloud-groq-key-":"cloud-key-")+ProfileScope.of(c).value+".v1"));
    }
    private static String alias(Context c,GeminiChoice model){return (model.groq()?"friday.groq.":"friday.gemini.")+ProfileScope.of(c).value+".v1";}
    private static KeyStore store() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);return ks;
    }
    private static SecretKey key(Context c,GeminiChoice model,boolean create)throws Exception{
        KeyStore ks=store();String alias=alias(c,model);
        java.security.Key prior=ks.getKey(alias,null);
        if(prior instanceof SecretKey)return (SecretKey)prior;
        if(!create)throw new IOException("No local key");
        KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return kg.generateKey();
    }
    static boolean has(Context c,GeminiChoice model){return file(c,model).getBaseFile().exists();}
    static synchronized boolean save(Context c,GeminiChoice model,String value){
        if(!CloudGemini.validKey(value,model))return false;
        byte[] clear=value.getBytes(StandardCharsets.UTF_8);
        try{
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key(c,model,true));
            byte[] iv=cipher.getIV(), data=cipher.doFinal(clear);
            if(iv.length!=12)return false;
            byte[] record=ByteBuffer.allocate(1+iv.length+data.length).put((byte)1).put(iv).put(data).array();
            AtomicFile f=file(c,model);FileOutputStream stream=f.startWrite();
            try{stream.write(record);f.finishWrite(stream);return true;}
            catch(IOException|RuntimeException e){f.failWrite(stream);return false;}
        }catch(Exception|LinkageError e){return false;}
        finally{Arrays.fill(clear,(byte)0);}
    }
    static synchronized String load(Context c,GeminiChoice model){
        try{
            AtomicFile f=file(c,model);
            if(!has(c,model)||f.getBaseFile().length()>512)return null;
            byte[] data=f.readFully();
            if(data.length<30||data.length>512||data[0]!=1)return null;
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,key(c,model,false),new GCMParameterSpec(128,Arrays.copyOfRange(data,1,13)));
            byte[] clear=cipher.doFinal(data,13,data.length-13);
            try{String value=new String(clear,StandardCharsets.UTF_8);return CloudGemini.validKey(value,model)?value:null;}
            finally{Arrays.fill(clear,(byte)0);}
        }catch(Exception|LinkageError e){return null;}
    }
    static synchronized boolean clear(Context c,GeminiChoice model){
        AtomicFile f=file(c,model);f.delete();
        try{store().deleteEntry(alias(c,model));}catch(Exception ignored){}
        return !f.getBaseFile().exists();
    }
    static GeminiChoice model(Context c){return GeminiChoice.find(ProfileScope.prefs(c).getString("cloud_gemini_model",null));}
    static GeminiChoice pick(Context c,String request){
        GeminiChoice preferred=model(c);
        String target=MessageRoute.namedProvider(request);
        if("groq".equals(target))return preferred.groq()?preferred:GeminiChoice.GROQ;
        if("gemini".equals(target)&&preferred.groq())return GeminiChoice.LITE;
        return preferred;
    }
    static boolean canOffer(Context c,String request){
        return has(c,pick(c,request))&&(MessageRoute.explicit(request)
            ||ProfileScope.prefs(c).getBoolean("cloud_gemini_offers",false));
    }
    private CloudKeyVault(){}
}
