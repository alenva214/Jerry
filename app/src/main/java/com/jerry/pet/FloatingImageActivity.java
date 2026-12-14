package com.jerry.pet;

import android.content.Context;
import android.content.Intent;

/** Private entry point from the floating companion to the system's single-photo picker. */
public final class FloatingImageActivity extends SharedImageActivity {
    private static final String CHAT="com.jerry.pet.FLOATING_PICK_CHAT";

    static Intent launch(Context context,String chat){
        return new Intent(context,FloatingImageActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(CHAT,chat);
    }

    @Override String floatingPickerChat(){return getIntent().getStringExtra(CHAT);}

    @Override protected void onDestroy(){
        if(!isChangingConfigurations()){
            PetService pet=PetService.active;
            if(pet!=null)pet.releaseFloatingImagePicker(floatingPickerChat());
        }
        super.onDestroy();
    }
}
