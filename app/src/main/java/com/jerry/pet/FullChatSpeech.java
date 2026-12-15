package com.jerry.pet;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;

/** Speaks only a newly generated reply in the still-open chat with read-aloud enabled. */
final class FullChatSpeech {
    private final Context scope;
    private final Handler main=new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private String pending="";
    private boolean ready,closed;
    FullChatSpeech(Context scope){this.scope=scope;start(VoiceEngineChoice.selected(scope));}
    private void start(String engine){
        tts=new TextToSpeech(scope,status->main.post(()->{
            if(closed)return;
            try{
                ready=status==TextToSpeech.SUCCESS&&DeviceVoice.apply(scope,tts)!=null;
                if(!ready&&engine!=null){tts.shutdown();start(null);return;}
                if(ready)play();else pending="";
            }catch(RuntimeException unavailable){ready=false;pending="";}
        }),engine);
    }
    void speak(String text){
        if(closed)return;
        pending=ChatSpeech.plain(text,TextToSpeech.getMaxSpeechInputLength());
        if(ready)play();
    }
    private void play(){
        if(pending.isEmpty())return;
        String line=pending;pending="";
        try{tts.speak(line,TextToSpeech.QUEUE_FLUSH,null,"assistant-chat");}catch(RuntimeException ignored){}
    }
    void close(){
        closed=true;pending="";
        if(tts!=null){
            try{tts.stop();tts.shutdown();}catch(RuntimeException ignored){}
            tts=null;
        }
    }
}
