package com.jerry.pet;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.os.*;
import android.view.WindowManager;
import java.util.Objects;

/** A short-lived, one-frame projection. It releases the display before passing the image to Jerry. */
public final class ScreenCaptureService extends Service implements ProfileScope.Owner {
    private CompanionLook look=CompanionLook.FRIDAY;
    @Override public CompanionLook profile(){return look;}
    private final Handler ui=new Handler(Looper.getMainLooper());
    private OneShotScreen capture;
    private int request;
    private String requestedThread;
    private PetService acceptedOwner;
    private boolean finished,started;
    @Override public IBinder onBind(Intent intent){return null;}

    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(started)return START_NOT_STICKY;
        started=true;
        request=intent==null?0:intent.getIntExtra(AttachmentActivity.REQUEST,0);
        Intent consent=intent==null?null:intent.getParcelableExtra(AttachmentActivity.CONSENT);
        acceptedOwner=PetService.active;
        if(consent==null||acceptedOwner==null||!acceptedOwner.isScreenRequest(request)){
            complete(null);return START_NOT_STICKY;
        }
        look=acceptedOwner.profile();
        requestedThread=PetService.activeChatId();
        try{
            NotificationManager manager=getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel("jerry-screen","Friday screenshot",NotificationManager.IMPORTANCE_LOW));
            Notification notice=new Notification.Builder(this,"jerry-screen")
                .setContentTitle("Friday is taking one screenshot").setContentText("Capture ends automatically")
                .setSmallIcon(android.R.drawable.ic_menu_camera).setOngoing(true).build();
            if(Build.VERSION.SDK_INT>=29)startForeground(43,notice,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            else startForeground(43,notice);
            capture=new OneShotScreen(ui,requestedThread!=null&&acceptedOwner.screenshotTurn(request)!=null&&LocalChatMedia.enabled(this),this::captureIsSafe,this::complete);
            // Let the Android consent dialog and the transparent bridge leave the screen first.
            ui.postDelayed(()->{
                if(!finished&&captureIsSafe())
                    capture.start(this,getSystemService(WindowManager.class),consent);
                else complete(null);
            },500);
        }catch(RuntimeException e){complete(null);}
        return START_NOT_STICKY;
    }

    private boolean isCurrentRequest(){
        PetService pet=PetService.active;
        return pet!=null&&pet==acceptedOwner&&pet.isScreenRequest(request)
            &&Objects.equals(requestedThread,PetService.activeChatId());
    }

    private boolean captureIsSafe(){
        return isCurrentRequest()&&acceptedOwner.isScreenCaptureSafe(request);
    }

    private void complete(OneShotScreen.Frame frame){
        if(finished){if(frame!=null)frame.release();return;}
        finished=true;
        stopForeground(STOP_FOREGROUND_REMOVE);
        PetService pet=PetService.active;
        if(!captureIsSafe()){
            if(frame!=null)frame.release();
            // The old request may still need to clear its transient UI, but never receive an image.
            if(pet!=null&&pet==acceptedOwner&&pet.isScreenRequest(request))pet.finishScreen(request,null);
        }else{
            if(frame!=null&&frame.original!=null){
                if(requestedThread!=null&&LocalChatMedia.enabled(this))enqueueSave(ProfileScope.pin(this),requestedThread,pet.screenshotTurn(request),frame.original);
                else frame.original.recycle();
            }
            pet.finishScreen(request,frame==null?null:frame.vision);
        }
        stopSelf();
    }

    private static void enqueueSave(Context application,String thread,String turn,Bitmap original){
        try{
            new Thread(()->{
                try{
                    if(LocalChatMedia.enabled(application))LocalChatMedia.saveScreenshot(application,thread,turn,original);
                }catch(RuntimeException|OutOfMemoryError ignored){
                    // A storage error must not block the vision response.
                }finally{original.recycle();}
            },"Friday screenshot archive").start();
        }catch(RuntimeException|OutOfMemoryError e){original.recycle();}
    }

    @Override public void onDestroy(){
        ui.removeCallbacksAndMessages(null);
        if(capture!=null)capture.cancel();
        if(!finished)complete(null);
        super.onDestroy();
    }
}
