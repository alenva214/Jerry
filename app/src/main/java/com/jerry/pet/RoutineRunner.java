package com.jerry.pet;

import android.content.*;
import android.provider.*;
import java.util.*;
import org.json.*;

final class RoutineRunner {
    private static String checklist(Context c){
        try{
            JSONArray a=new JSONArray(c.getSharedPreferences("pet",Context.MODE_PRIVATE).getString("checklist","[]"));
            List<String> rows=new ArrayList<>();
            for(int i=0;i<Math.min(25,a.length());i++)rows.add("• "+a.optString(i));
            return rows.isEmpty()?"Your checklist is empty.":String.join("\n",rows);
        }catch(JSONException e){return "Couldn’t read your checklist.";}
    }
    static String preview(Context c,RoutineSpec r){
        StringBuilder steps=new StringBuilder();
        if(r.checklist)steps.append("Review checklist:\n").append(checklist(c)).append("\n\n");
        if(r.minutes>0)steps.append("Start a ").append(r.minutes).append("-minute timer.\n");
        if(r.target!=RoutineSpec.Target.NONE)steps.append("Open ").append(r.target.label).append(".\n");
        return steps.toString().trim();
    }
    static String run(Context c,RoutineSpec r){
        if(r.minutes>0&&!TimerBell.set(c,r.timerName(),r.minutes*60,false,false)){
            return "Couldn’t start the timer. No later steps ran.";
        }
        Intent intent;
        switch(r.target){
            case WIFI:intent=new Intent(Settings.ACTION_WIFI_SETTINGS);break;
            case BLUETOOTH:intent=new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);break;
            case DISPLAY:intent=new Intent(Settings.ACTION_DISPLAY_SETTINGS);break;
            case CLOCK:intent=new Intent(AlarmClock.ACTION_SHOW_ALARMS);break;
            case CAMERA:intent=new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);break;
            default:return "Routine finished.";
        }
        try{c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return r.minutes>0?"Timer started.":"Routine finished.";}
        catch(RuntimeException e){return r.minutes>0?"Timer started; the app or panel couldn’t open.":"This app or panel couldn’t open.";}
    }
    static boolean hasActions(RoutineSpec r){return r.minutes>0||r.target!=RoutineSpec.Target.NONE;}
}
