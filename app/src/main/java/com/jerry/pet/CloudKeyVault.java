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
    private static AtomicFile file(Context c){
        return new AtomicFile(new File(c.getNoBackupFilesDir(),"openrouter-key-"+ProfileScope.of(c).value+".v1"));
    }
    private static String alias(Context c){return "friday.openrouter."+ProfileScope.of(c).value+".v1";}
    private static KeyStore store() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);return ks;
    }
    private static SecretKey key(Context c,boolean create)throws Exception{
        KeyStore ks=store();String alias=alias(c);
        java.security.Key prior=ks.getKey(alias,null);
        if(prior instanceof SecretKey)return (SecretKey)prior;
        if(!create)throw new IOException("No local key");
        KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return kg.generateKey();
    }
    static boolean has(Context c){return file(c).getBaseFile().exists();}
    static synchronized boolean save(Context c,String value){
        if(!OpenRouterCloud.validKey(value))return false;
        byte[] clear=value.getBytes(StandardCharsets.UTF_8);
        try{
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key(c,true));
            byte[] iv=cipher.getIV(), data=cipher.doFinal(clear);
            if(iv.length!=12)return false;
            byte[] record=ByteBuffer.allocate(1+iv.length+data.length).put((byte)1).put(iv).put(data).array();
            AtomicFile f=file(c);FileOutputStream stream=f.startWrite();
            try{stream.write(record);f.finishWrite(stream);return true;}
            catch(IOException|RuntimeException e){f.failWrite(stream);return false;}
        }catch(Exception|LinkageError e){return false;}
        finally{Arrays.fill(clear,(byte)0);}
    }
    static synchronized String load(Context c){
        try{
            AtomicFile f=file(c);
            if(!has(c)||f.getBaseFile().length()>512)return null;
            byte[] data=f.readFully();
            if(data.length<30||data.length>512||data[0]!=1)return null;
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,key(c,false),new GCMParameterSpec(128,Arrays.copyOfRange(data,1,13)));
            byte[] clear=cipher.doFinal(data,13,data.length-13);
            try{String value=new String(clear,StandardCharsets.UTF_8);return OpenRouterCloud.validKey(value)?value:null;}
            finally{Arrays.fill(clear,(byte)0);}
        }catch(Exception|LinkageError e){return null;}
    }
    static synchronized boolean clear(Context c){
        AtomicFile f=file(c);f.delete();
        try{store().deleteEntry(alias(c));}catch(Exception ignored){}
        return !f.getBaseFile().exists();
    }
    static final String AUTOMATIC="openrouter_automatic_cloud";
    static boolean canOffer(Context c,String request){
        return has(c)&&(MessageRoute.explicit(request)||ProfileScope.prefs(c).getBoolean(AUTOMATIC,false));
    }
    static boolean hasLegacyKey(Context c){
        String profile=ProfileScope.of(c).value;
        return new File(c.getNoBackupFilesDir(),"cloud-groq-key-"+profile+".v1").exists()
            ||new File(c.getNoBackupFilesDir(),"cloud-key-"+profile+".v1").exists();
    }
    static synchronized boolean clearLegacy(Context c){
        String profile=ProfileScope.of(c).value;
        for(String legacy:new String[]{"groq","gemini"}){
            new AtomicFile(new File(c.getNoBackupFilesDir(),
                ("groq".equals(legacy)?"cloud-groq-key-":"cloud-key-")+profile+".v1")).delete();
            try{store().deleteEntry("friday."+legacy+"."+profile+".v1");}catch(Exception ignored){}
        }
        return !hasLegacyKey(c);
    }
    private CloudKeyVault(){}
}
