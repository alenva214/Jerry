package com.jerry.pet;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import java.util.*;

/** Selects an installed Android TTS engine without changing the system-wide voice. */
final class VoiceEngineChoice {
    static final String PREF="jarvis_tts_engine";
    static final String SHERPA="com.k2fsa.sherpa.onnx.tts.engine";
    private static final String DOCS="https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html";
    private static final String OFFICIAL="https://huggingface.co/csukuangfj2/sherpa-onnx-apk/resolve/main/tts-engine-new/2.0.3/";
    static String selected(Context c){
        String saved=c.getSharedPreferences("pet",0).getString(PREF,"");
        return installed(c,saved)?saved:null;
    }
    static boolean installed(Context c,String packageName){
        if(packageName==null||packageName.isEmpty())return false;
        for(android.content.pm.ResolveInfo info:c.getPackageManager().queryIntentServices(new Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE),0))
            if(info.serviceInfo!=null&&packageName.equals(info.serviceInfo.packageName))return true;
        return false;
    }
    static void save(Context c,String packageName){
        c.getSharedPreferences("pet",0).edit().putString(PREF,packageName==null?"":packageName).apply();
    }
    static List<TextToSpeech.EngineInfo> installed(TextToSpeech tts){
        ArrayList<TextToSpeech.EngineInfo> result=new ArrayList<>();
        List<TextToSpeech.EngineInfo> all=tts.getEngines();
        if(all!=null)result.addAll(all);
        result.sort(Comparator.comparing(i->i.label==null?i.name:i.label,String.CASE_INSENSITIVE_ORDER));
        return result;
    }
    static Uri downloadLink(){
        for(String abi:Build.SUPPORTED_ABIS)
            if("arm64-v8a".equals(abi)||"x86_64".equals(abi))
                return Uri.parse(OFFICIAL+"sherpa-onnx-2.0.3-"+abi+"-eng-tts-engine-vits-piper-en_GB-northern_english_male-medium.apk");
        return Uri.parse(DOCS);
    }
    private VoiceEngineChoice(){}
}
