package com.jerry.pet;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.*;
import android.widget.Toast;

/** Separate microphone foreground service exists only for an explicit hold or double-tap gesture. */
public final class MicSessionService extends Service implements ProfileScope.Owner {
    private CompanionLook look=CompanionLook.FRIDAY;
    @Override public CompanionLook profile(){return look;}
    static final int READY=1, HEARING=2, DECODING=3, DONE=4, ERROR=5;
    static final String EXTRA="com.jerry.pet.LISTEN_REPLY";
    static MicSessionService active;
    void finishCapture(){if(loop!=null)loop.finishCapture();}
    private final Handler ui=new Handler(Looper.getMainLooper());
    private ResultReceiver receiver;
    private VoiceLoop loop;
    private boolean finished;
    private String mediaTurn;
    private final Runnable timeout=()->end(ERROR,"Friday timed out. Try holding or double-tapping him again.");

    @Override public IBinder onBind(Intent i){return null;}

    @Override public int onStartCommand(Intent i,int flags,int id) {
        if(loop!=null)return START_NOT_STICKY;
        receiver=i==null?null:i.getParcelableExtra(EXTRA);
        if(receiver==null){stopSelf();return START_NOT_STICKY;}
        int token=i.getIntExtra(WakeJerryActivity.EXTRA_SESSION,0);
        PetService overlay=PetService.active;
        if(overlay==null||!overlay.wantsMic(token)){
            end(DONE,"");return START_NOT_STICKY;
        }
        look=overlay.profile();
        active=this;
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("jerry-mic","Friday microphone",NotificationManager.IMPORTANCE_LOW));
        Notification n=new Notification.Builder(this,"jerry-mic")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle(look.nameForUser()+" is listening").setContentText("Offline recording · 28-second limit")
                .setOngoing(true).build();
        try {
            if(Build.VERSION.SDK_INT>=29)startForeground(42,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            else startForeground(42,n);
        }catch(RuntimeException e){
            end(ERROR,"Android couldn’t start the microphone. Double-tap again.");
            return START_NOT_STICKY;
        }
        if(!GemmaModel.installed(this)){
            end(ERROR,"Import Gemma 4 E2B in Friday before using the microphone.");
            return START_NOT_STICKY;
        }
        // Use only the live, authorized floating session; never a chat ID passed in an Intent.
        String thread=LocalChatMedia.enabled(this)?PetService.activeChatId():null;
        mediaTurn=thread==null?null:LocalChatMedia.newTurn();
        loop=new VoiceLoop(this,thread,mediaTurn,new VoiceLoop.Events(){
            public void ready(){ui.post(()->emit(READY,null));}
            public void hearing(){ui.post(()->emit(HEARING,null));}
            public void decoding(){ui.post(()->{
                if(finished)return;
                emit(DECODING,null);
                ui.removeCallbacks(timeout);
                ui.postDelayed(timeout,120_000);
                // AudioRecord has been released before Gemma receives the clip.
                nm.notify(42,new Notification.Builder(MicSessionService.this,"jerry-mic")
                    .setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle(look.nameForUser()+" is processing")
                    .setContentText("Microphone off").setOngoing(true).build());
            });}
            public void phrase(String phrase){ui.post(()->end(DONE,phrase));}
            public void failed(String message){ui.post(()->end(ERROR,message));}
            public void saveFailed(){ui.post(()->{
                if(!finished&&LocalChatMedia.enabled(MicSessionService.this))
                    Toast.makeText(MicSessionService.this,"Couldn’t save the original voice clip.",Toast.LENGTH_SHORT).show();
            });}
        });
        ui.postDelayed(timeout,34_000);
        new Thread(loop,"Friday one-shot audio").start();
        return START_NOT_STICKY;
    }

    private void emit(int event,String text){
        if(finished||receiver==null)return;
        Bundle data=new Bundle();
        if(text!=null)data.putString("text",text);
        if(event==DONE&&mediaTurn!=null)data.putString("media_turn",mediaTurn);
        receiver.send(event,data);
    }

    private void end(int event,String text){
        if(finished)return;
        if(active==this)active=null;
        if(loop!=null)loop.close();
        stopForeground(STOP_FOREGROUND_REMOVE);
        emit(event,text); finished=true;
        stopSelf();
    }

    @Override public void onDestroy(){
        if(active==this)active=null;
        if(loop!=null)loop.close();
        if(!finished)emit(ERROR,"Listening ended. Hold or double-tap to try again.");
        finished=true;ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
