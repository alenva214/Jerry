package com.jerry.pet;

import android.content.Context;
import android.content.SharedPreferences;

final class DotDraftStore {
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("pet",Context.MODE_PRIVATE);}
    static String draft(Context c){return prefs(c).getString("dot_draft","");}
    static String dotId(Context c){return prefs(c).getString("dot_target","");}
    static boolean save(Context c,String text){
        return text.length()<=DotHandoff.LIMIT&&prefs(c).edit().putString("dot_draft",text).commit();
    }
    static boolean saveTarget(Context c,String id){
        return prefs(c).edit().putString("dot_target",id).commit();
    }
}
