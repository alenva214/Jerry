package com.jerry.pet;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.media.projection.MediaProjectionConfig;
import android.os.Build;
import android.os.Bundle;

/** Every capture starts here with fresh system consent. No token is retained. */
public final class AttachmentActivity extends Activity {
    static final String REQUEST="com.jerry.pet.SCREEN_REQUEST";
    static final String CONSENT="com.jerry.pet.SCREEN_CONSENT";
    private static final int PICK=6;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null)return;
        try{
            MediaProjectionManager manager=getSystemService(MediaProjectionManager.class);
            PetService pet=PetService.active;
            int request=getIntent().getIntExtra(REQUEST,0);
            if(pet==null||!pet.isScreenRequest(request)){finish();return;}
            boolean guide=pet!=null&&pet.isGuideScreenRequest(request);
            Intent prompt=guide&&Build.VERSION.SDK_INT>=34
                ? manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
                : manager.createScreenCaptureIntent();
            startActivityForResult(prompt,PICK);
        }
        catch(RuntimeException e){fail();finish();}
    }
    @Override public void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK)return;
        int id=getIntent().getIntExtra(REQUEST,0);
        try{
            if(result==RESULT_OK&&data!=null&&PetService.active!=null&&PetService.active.isScreenRequest(id)){
                startForegroundService(new Intent(this,ScreenCaptureService.class).putExtra(REQUEST,id).putExtra(CONSENT,data));
            }else if(result==RESULT_CANCELED&&PetService.active!=null){
                PetService.active.cancelScreenConsent(id);
            }else fail();
        }catch(RuntimeException ex){fail();}
        finish();
    }
    private void fail(){
        PetService pet=PetService.active;
        if(pet!=null)pet.finishScreen(getIntent().getIntExtra(REQUEST,0),null);
    }
}
