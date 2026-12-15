package com.jerry.pet;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.view.WindowManager;
import android.widget.*;
import java.util.Set;

/** Intentional speaker-by-speaker translation. No chat archive, uploads, or background capture. */
public final class VoiceTranslateActivity extends Activity implements ProfileScope.Owner {
    private static final int PERMISSION=81;
    private final VoiceTranslation flow=new VoiceTranslation();
    private CompanionLook look;
    @Override public CompanionLook profile(){return look;}
    private VoiceLoop loop;
    private TextToSpeech tts;
    private boolean ttsReady,foreground,pausedWake;
    private TextView result;
    private Spinner first,second;
    private VoiceTranslation.Turn ticket;
    static Intent launch(Context c){return new Intent(c,VoiceTranslateActivity.class).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value);}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);look=ProfileScope.from(this,getIntent());getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(1);
        root.setPadding(24,24,24,27);scroll.addView(root);setContentView(scroll);
        TextView title=new TextView(this);title.setText("Talk and translate offline");title.setTextSize(24);root.addView(title);
        TextView intro=new TextView(this);intro.setText("Choose both languages, then tap the speaker’s button. Stop after each phrase. Nothing is saved or sent.");root.addView(intro);
        first=languages(root);second=languages(root);second.setSelection(1);
        result=new TextView(this);result.setText("Ready.");result.setTextSize(17);root.addView(result);
        button(root,"Record first speaker",()->start(true));
        button(root,"Record second speaker",()->start(false));
        button(root,"Finish recording",()->{if(loop!=null)loop.finishCapture();});
        button(root,"Cancel and clear",()->clear("Cleared."));
        tts=new TextToSpeech(this,status->runOnUiThread(()->{if(!isDestroyed())ttsReady=status==TextToSpeech.SUCCESS;}));
    }
    @Override protected void onResume(){super.onResume();foreground=true;}
    @Override protected void onPause(){foreground=false;clear("Stopped.");if(pausedWake&&PetService.activeChatId()==null)HeyJarvisService.orbClosed();pausedWake=false;super.onPause();}
    @Override protected void onDestroy(){if(tts!=null)tts.shutdown();super.onDestroy();}
    private void clear(String note){
        flow.stop();ticket=null;if(loop!=null){loop.close();loop=null;}if(ttsReady&&tts!=null)tts.stop();
        if(result!=null)result.setText(note);
    }
    private void start(boolean a){
        if(!foreground||ticket!=null)return;
        if(!GemmaModel.installed(this)){result.setText("Import Gemma 4 E2B in Dashboard first.");return;}
        if(PetService.floatingBusy(PetService.activeChatId())){result.setText("Finish the floating conversation’s current turn first.");return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},PERMISSION);return;
        }
        try{flow.start((VoiceTranslation.Language)first.getSelectedItem(),(VoiceTranslation.Language)second.getSelectedItem());}
        catch(IllegalArgumentException e){result.setText(e.getMessage());return;}
        if(ttsReady&&tts!=null)tts.stop();
        HeyJarvisService.beforeManualMic(this);pausedWake=true;
        VoiceTranslation.Turn t=flow.begin(a);ticket=t;result.setText("Starting the microphone…");
        Context context=ProfileScope.pin(this);
        loop=new VoiceLoop(context,null,null,new VoiceLoop.Events(){
            public void ready(){update(t,"Listening for "+t.source.label+"… Tap Finish recording when done.");}
            public void hearing(){}
            public void decoding(){update(t,"Microphone off. Transcribing on this phone…");}
            public void failed(String message){finish(t,null,message);}
            public void phrase(String words){
                String request=t.request(words);
                if(request==null){finish(t,null,"I didn’t hear a clear phrase.");return;}
                if(!flow.pending(t))return;
                update(t,"Translating on this phone…");
                String translated;
                try{translated=GemmaBrain.ask(context,request,"",null);}
                catch(Exception|LinkageError|OutOfMemoryError e){translated=null;}
                finish(t,translated,"Gemma couldn’t translate that phrase.");
            }
        });
        new Thread(loop,"Friday explicit translation").start();
    }
    private void update(VoiceTranslation.Turn t,String text){
        runOnUiThread(()->{if(foreground&&ticket==t)result.setText(text);});
    }
    private void finish(VoiceTranslation.Turn t,String answer,String error){
        runOnUiThread(()->{
            if(!foreground||ticket!=t||!flow.finish(t))return;
            ticket=null;loop=null;
            if(answer==null||answer.trim().isEmpty()){result.setText(error);return;}
            result.setText(answer.trim());
            if(!ttsReady||tts==null)return;
            try{
                Set<Voice> voices=tts.getVoices();if(voices==null)return;
                for(Voice voice:voices)if(!voice.isNetworkConnectionRequired()&&voice.getLocale().getLanguage().equals(t.target.locale().getLanguage())
                    &&!voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)&&tts.setVoice(voice)==TextToSpeech.SUCCESS){
                    tts.speak(answer,TextToSpeech.QUEUE_FLUSH,null,"local-translation");break;
                }
            }catch(RuntimeException ignored){}
        });
    }
    private Spinner languages(LinearLayout root){
        Spinner s=new Spinner(this);
        ArrayAdapter<VoiceTranslation.Language> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,VoiceTranslation.Language.values());
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);root.addView(s);return s;
    }
    private void button(LinearLayout root,String text,Runnable run){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setOnClickListener(v->run.run());root.addView(b);
    }
}
