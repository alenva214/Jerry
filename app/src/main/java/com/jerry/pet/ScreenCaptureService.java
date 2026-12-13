package com.jerry.pet;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.os.*;
import android.view.WindowManager;

/** A short-lived, one-frame projection. It releases the display before passing the image to Jerry. */
public final class ScreenCaptureService extends Service {
    private final Handler ui=new Handler(Looper.getMainLooper());
    private OneShotScreen capture;
    private int request;
    private boolean finished,started;
    @Override public IBinder onBind(Intent intent){return null;}

    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(started)return START_NOT_STICKY;
        started=true;
        request=intent==null?0:intent.getIntExtra(AttachmentActivity.REQUEST,0);
        Intent consent=intent==null?null:intent.getParcelableExtra(AttachmentActivity.CONSENT);
        if(consent==null||PetService.active==null||!PetService.active.isScreenRequest(request)){
            complete(null);return START_NOT_STICKY;
        }
        try{
            NotificationManager manager=getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel("jerry-screen","JARVIS screenshot",NotificationManager.IMPORTANCE_LOW));
            Notification notice=new Notification.Builder(this,"jerry-screen")
                .setContentTitle("JARVIS is taking one screenshot").setContentText("Capture ends automatically")
                .setSmallIcon(android.R.drawable.ic_menu_camera).setOngoing(true).build();
            if(Build.VERSION.SDK_INT>=29)startForeground(43,notice,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            else startForeground(43,notice);
            capture=new OneShotScreen(ui,this::complete);
            // Let the Android consent dialog and the transparent bridge leave the screen first.
            ui.postDelayed(()->{
                if(!finished&&PetService.active!=null&&PetService.active.isScreenRequest(request))
                    capture.start(this,getSystemService(WindowManager.class),consent);
                else complete(null);
            },500);
        }catch(RuntimeException e){complete(null);}
        return START_NOT_STICKY;
    }

    private void complete(Bitmap bitmap){
        if(finished){if(bitmap!=null)bitmap.recycle();return;}
        finished=true;
        stopForeground(STOP_FOREGROUND_REMOVE);
        PetService pet=PetService.active;
        if(pet!=null)pet.finishScreen(request,bitmap);
        else if(bitmap!=null)bitmap.recycle();
        stopSelf();
    }

    @Override public void onDestroy(){
        ui.removeCallbacksAndMessages(null);
        if(capture!=null)capture.cancel();
        if(!finished)complete(null);
        super.onDestroy();
    }
}
