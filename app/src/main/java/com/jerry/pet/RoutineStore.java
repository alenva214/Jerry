package com.jerry.pet;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;
import org.json.*;

final class RoutineStore {
    static final int LIMIT=16;
    private static final String KEY="entries";
    private final Context context;
    RoutineStore(Context context){this.context=context;}
    private SharedPreferences prefs(){return ProfileScope.prefs(context,"jarvis_routines");}
    List<RoutineSpec> read(){
        List<RoutineSpec> result=new ArrayList<>();
        try{
            JSONArray rows=new JSONArray(prefs().getString(KEY,"[]"));
            for(int i=0;i<rows.length()&&result.size()<LIMIT;i++){
                try{
                    JSONObject j=rows.getJSONObject(i);
                    String name=j.getString("name");
                    result.add(new RoutineSpec(j.optString("id",RoutineSpec.legacyId(name)),name,j.optString("timer",name),j.getBoolean("checklist"),
                        j.getInt("minutes"),RoutineSpec.Target.valueOf(j.getString("target")),j.optInt("volume",-1)));
                }catch(RuntimeException|JSONException ignored){}
            }
        }catch(JSONException ignored){}
        return result;
    }
    RoutineSpec find(String name){
        for(RoutineSpec r:read())if(RoutineSpec.key(r.name).equals(RoutineSpec.key(name)))return r;
        return null;
    }
    boolean store(List<RoutineSpec> rows){
        JSONArray a=new JSONArray();
        try{
            for(RoutineSpec r:rows)a.put(new JSONObject().put("id",r.id).put("timer",r.timerLabel).put("name",r.name).put("checklist",r.checklist)
                .put("minutes",r.minutes).put("target",r.target.name()).put("volume",r.volume));
        }catch(JSONException e){return false;}
        return prefs().edit().putString(KEY,a.toString()).commit();
    }

    String remove(String id){
        List<RoutineSpec> rows=read();
        if(!rows.removeIf(row->row.id.equals(id)))return "This routine was already removed.";
        if(!store(rows))return "Couldn’t remove this routine.";
        RoutineShortcutActivity.disable(context,id);
        return null;
    }

    String save(RoutineSpec item,boolean replacing){
        List<RoutineSpec> rows=read();
        boolean present=false;
        for(RoutineSpec row:rows){
            if(row.id.equals(item.id))present=true;
            else if(RoutineSpec.key(row.name).equals(RoutineSpec.key(item.name)))return "That name is already used.";
        }
        if(replacing&&!present)return "This routine was removed.";
        if(!replacing&&rows.size()>=LIMIT)return "Save up to 16 routines.";
        rows.removeIf(row->row.id.equals(item.id));
        rows.add(item);
        if(!store(rows))return "Couldn’t save this routine.";
        if(replacing)RoutineShortcutActivity.update(context,item);
        return null;
    }
}
