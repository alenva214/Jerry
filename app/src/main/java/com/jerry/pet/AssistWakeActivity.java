package com.jerry.pet;

import android.app.Activity;
import android.app.KeyguardManager;
import android.app.role.RoleManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

/** Optional Android assistant shortcut. Never reads assistant extras or starts a recording. */
public final class AssistWakeActivity extends Activity {
    static boolean eligible(Activity activity){
        if(Build.VERSION.SDK_INT<29)return false;
        try{
            RoleManager roles=activity.getSystemService(RoleManager.class);
            return roles!=null&&roles.isRoleAvailable(RoleManager.ROLE_ASSISTANT);
        }catch(RuntimeException unavailable){return false;}
    }
    static boolean selected(Activity activity){
        if(!eligible(activity))return false;
        try{
            RoleManager roles=activity.getSystemService(RoleManager.class);
            return roles!=null&&roles.isRoleHeld(RoleManager.ROLE_ASSISTANT);
        }catch(RuntimeException unavailable){return false;}
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        if(state==null&&getIntent()!=null&&Intent.ACTION_ASSIST.equals(getIntent().getAction())&&selected(this)){
            KeyguardManager keyguard=getSystemService(KeyguardManager.class);
            if(keyguard!=null&&!keyguard.isKeyguardLocked())
                startActivity(WakeJerryActivity.launch(this));
        }
        finish();
    }
}
