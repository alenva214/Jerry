package com.jerry.pet;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;

/** Every capture starts here with fresh system consent. No token is retained. */
public final class AttachmentActivity extends Activity {
    static final String REQUEST="com.jerry.pet.SCREEN_REQUEST";
    static final String CONSENT="com.jerry.pet.SCREEN_CONSENT";
    private static final int PICK=6;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null)return;
        try{startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),PICK);}
        catch(RuntimeException e){fail();finish();}
    }
    @Override public void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK)return;
        int id=getIntent().getIntExtra(REQUEST,0);
        try{
            if(result==RESULT_OK&&data!=null&&PetService.active!=null&&PetService.active.isScreenRequest(id)){
                startForegroundService(new Intent(this,ScreenCaptureService.class).putExtra(REQUEST,id).putExtra(CONSENT,data));
            }else fail();
        }catch(RuntimeException ex){fail();}
        finish();
    }
    private void fail(){
        PetService pet=PetService.active;
        if(pet!=null)pet.finishScreen(getIntent().getIntExtra(REQUEST,0),null);
    }
}
