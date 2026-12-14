package com.jerry.pet;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;

/** Profile identity is captured for activities, services and asynchronous jobs. */
final class ProfileScope {
    static final String EXTRA="com.jerry.pet.PROFILE";
    static final String SPEECH_MOTION="orb_speech_motion";
    interface Owner { CompanionLook profile(); }
    static CompanionLook selected(Context c){
        return CompanionLook.parse(c.getApplicationContext().getSharedPreferences("pet",0).getString(CompanionLook.KEY,null));
    }
    static CompanionLook of(Context c){return c instanceof Owner?((Owner)c).profile():selected(c);}
    static CompanionLook from(Context c,Intent i){
        String key=i==null?null:i.getStringExtra(EXTRA);
        return key==null?selected(c):CompanionLook.parse(key);
    }
    static SharedPreferences prefs(Context c){return prefs(c,"pet");}
    static SharedPreferences prefs(Context c,String name){
        return c.getApplicationContext().getSharedPreferences(of(c).storageName(name),0);
    }
    static Context pin(Context c){return pin(c,of(c));}
    static Context pin(Context c,CompanionLook look){
        return new BoundContext(c.getApplicationContext(),look);
    }
    private static final class BoundContext extends ContextWrapper implements Owner {
        private final CompanionLook look;
        BoundContext(Context base,CompanionLook look){super(base);this.look=look;}
        @Override public CompanionLook profile(){return look;}
    }
    private ProfileScope(){}
}
