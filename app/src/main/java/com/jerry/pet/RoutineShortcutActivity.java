package com.jerry.pet;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import java.util.Collections;

/** Launcher-facing bridge. Resolves an opaque ID only on the private review screen. */
public final class RoutineShortcutActivity extends Activity {
    private static final String ACTION="com.jerry.pet.REVIEW_PINNED_ROUTINE";
    private static final String PREFIX="routine-review-";
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        try{
            if(ACTION.equals(getIntent().getAction())){
                String id=getIntent().getStringExtra(RoutineActivity.PINNED_ID);
                if(RoutineSpec.validId(id))startActivity(new Intent(this,RoutineActivity.class).putExtra(RoutineActivity.PINNED_ID,id)
                    .putExtra(ProfileScope.EXTRA,CompanionLook.parse(getIntent().getStringExtra(ProfileScope.EXTRA)).value));
            }
        }catch(RuntimeException ignored){}
        finish();
    }
    private static ShortcutInfo info(Context c,RoutineSpec r){
        Intent intent=new Intent(c,RoutineShortcutActivity.class).setAction(ACTION)
            .putExtra(RoutineActivity.PINNED_ID,r.id).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value);
        return new ShortcutInfo.Builder(c,PREFIX+r.id).setShortLabel(r.name)
            .setIcon(Icon.createWithResource(c,R.drawable.ic_emo)).setIntent(intent).build();
    }
    static boolean pin(Context c,RoutineSpec r){
        try{
            ShortcutManager manager=c.getSystemService(ShortcutManager.class);
            if(manager==null||!manager.isRequestPinShortcutSupported())return false;
            return manager.requestPinShortcut(info(c,r),null);
        }catch(RuntimeException unsupported){return false;}
    }
    static void update(Context c,RoutineSpec r){
        try{
            ShortcutManager manager=c.getSystemService(ShortcutManager.class);
            if(manager!=null&&manager.getPinnedShortcuts().stream().anyMatch(s->s.getId().equals(PREFIX+r.id)))
                manager.updateShortcuts(Collections.singletonList(info(c,r)));
        }catch(RuntimeException ignored){}
    }
    static void disable(Context c,String id){
        try{
            ShortcutManager manager=c.getSystemService(ShortcutManager.class);
            if(manager!=null)manager.disableShortcuts(Collections.singletonList(PREFIX+id),"This routine was removed.");
        }catch(RuntimeException ignored){}
    }
}
