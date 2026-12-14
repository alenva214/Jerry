package com.jerry.pet;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.*;

/** Android reports availability and locale, not a reliable male/female label. */
final class DeviceVoice {
    static final String KEY="jarvis_voice_name";
    static List<Voice> available(TextToSpeech tts){
        ArrayList<Voice> result=new ArrayList<>();
        Set<Voice> values=tts.getVoices();
        if(values!=null)for(Voice voice:values)
            if(!voice.isNetworkConnectionRequired()&&(voice.getFeatures()==null||!voice.getFeatures().contains("notInstalled")))result.add(voice);
        result.sort(Comparator.comparingInt(DeviceVoice::rank).thenComparing(v->v.getLocale().getDisplayName())
            .thenComparing(Voice::getName));
        return result;
    }
    private static int rank(Voice voice){
        Locale l=voice.getLocale();
        if(l.getLanguage().equals("en")&&l.getCountry().equals("GB"))return 0;
        if(l.equals(Locale.getDefault()))return 1;
        if(l.getLanguage().equals("en"))return 2;
        if(l.getLanguage().equals(Locale.getDefault().getLanguage()))return 3;
        return 4;
    }
    static Voice apply(Context c,TextToSpeech tts){
        List<Voice> voices=available(tts);
        String requested=c.getSharedPreferences("pet",0).getString(KEY,"");
        for(Voice v:voices)if(v.getName().equals(requested)&&prepare(tts,v))return v;
        for(Voice v:voices)if(prepare(tts,v))return v;
        style(tts);return null;
    }
    static boolean prepare(TextToSpeech tts,Voice voice){
        if(voice==null||voice.isNetworkConnectionRequired())return false;
        if(tts.setVoice(voice)!=TextToSpeech.SUCCESS)return false;
        style(tts);return true;
    }
    private static void style(TextToSpeech tts){tts.setPitch(1.28f);tts.setSpeechRate(1.04f);}
    private DeviceVoice(){}
}
