package com.jerry.pet;

import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.os.Handler;
import android.os.SystemClock;
import android.view.WindowManager;
import java.util.function.BooleanSupplier;

/** UI review is an explicit app control, not a string emitted by Gemma. */
final class AgentActionReview {
    static boolean unlocked(Context c){
        KeyguardManager manager=c.getSystemService(KeyguardManager.class);
        return manager!=null&&!manager.isKeyguardLocked();
    }
    static void action(Context c,Handler main,boolean floating,AgentActionApproval request,BooleanSupplier live){
        if(request.isVolumeThenTimer()){
            request.bindWorkflowScope(live);
            show(c,main,floating,request,live,"Run this two-step workflow?",
                "1. Set media volume to "+request.mediaPercent+"% (nearest device step).\n"+
                "2. Start an assistant timer for "+request.minutes+(request.minutes==1?" minute.":" minutes.")+
                "\nIf volume can’t be verified, the timer won’t start. Completed steps are not undone.","Run both steps");
            return;
        }
        if(request.panel!=null){
            show(c,main,floating,request,live,"Open "+request.panel.label+" settings?",
                "Android will open this panel. No settings will be changed by the assistant.","Open settings");
            return;
        }
        if(request.mediaPercent>=0){
            show(c,main,floating,request,live,"Change media volume?",
                "Set media volume to "+request.mediaPercent+"% on the current audio output (nearest available step)?","Set volume");
            return;
        }
        show(c,main,floating,request,live,"Start an assistant timer?",
            "Start a local countdown for "+request.minutes+(request.minutes==1?" minute?":" minutes?"),"Start timer");
    }
    static void show(Context c,Handler main,boolean floating,AgentActionApproval request,BooleanSupplier live,
                     String title,String message,String confirm){
        main.post(()->{
            if(!live.getAsBoolean()||!unlocked(c)||!request.pending(SystemClock.elapsedRealtime())){request.decline();return;}
            try{
                AlertDialog dialog=new AlertDialog.Builder(c)
                    .setTitle(title)
                    .setMessage(message)
                    .setNegativeButton("Cancel",(d,w)->request.decline())
                    .setPositiveButton(confirm,(d,w)->{
                        if(live.getAsBoolean()&&unlocked(c))request.approve(SystemClock.elapsedRealtime());
                        else request.decline();
                    }).create();
                if(floating)dialog.getWindow().setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
                dialog.setOnDismissListener(d->request.decline());
                dialog.show();
                Runnable watch=new Runnable(){public void run(){
                    if(!dialog.isShowing())return;
                    if(!live.getAsBoolean()||!unlocked(c)||!request.pending(SystemClock.elapsedRealtime())){
                        request.decline();dialog.dismiss();return;
                    }
                    main.postDelayed(this,200);
                }};
                main.post(watch);
            }catch(RuntimeException unavailable){request.decline();}
        });
    }
    private AgentActionReview(){}
}
