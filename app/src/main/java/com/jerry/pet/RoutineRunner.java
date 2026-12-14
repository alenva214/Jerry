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
        if(r.volume>=0)steps.append("Set media volume to ").append(r.volume).append("%.\n");
        if(r.phoneTimer())steps.append("Ask Phone Clock to start a ").append(r.minutes).append("-minute timer. Check Clock for the countdown.\n");
        if(r.jarvisTimer())steps.append("Start a ").append(r.minutes).append("-minute Friday timer. Say “List my timers” to check it.\n");
        if(r.target!=RoutineSpec.Target.NONE&&!r.phoneTimer())steps.append("Open ").append(r.target.label).append(".\n");
        return steps.toString().trim();
    }
    static String run(Context c,RoutineSpec r){
        List<String> outcomes=new ArrayList<>();
        if(r.volume>=0)DeviceControls.run(c,"Set media volume to "+r.volume+" percent",outcomes::add);
        if(r.phoneTimer()){
            try{
                c.startActivity(NativeClockActivity.routineTimer(c,r.minutes));
                outcomes.add("Opened the "+r.minutes+"-minute Phone Clock handoff. Check Clock for the countdown.");
            }catch(RuntimeException e){outcomes.add("Couldn’t send the timer request to Phone Clock.");}
            return String.join("\n",outcomes);
        }
        if(r.jarvisTimer()){
            try{
                if(!TimerBell.set(c,r.timerName(),r.minutes*60,false,false)){
                    outcomes.add("Couldn’t start the Friday timer. Check if it’s already running. No later steps ran.");
                    return String.join("\n",outcomes);
                }
                outcomes.add(r.minutes+"-minute Friday timer started. Say “List my timers” to check it.");
            }catch(RuntimeException e){
                outcomes.add("Couldn’t verify the Friday timer. No later steps ran.");
                return String.join("\n",outcomes);
            }
        }
        Intent intent;
        switch(r.target){
            case WIFI:intent=new Intent(Settings.ACTION_WIFI_SETTINGS);break;
            case BLUETOOTH:intent=new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);break;
            case DISPLAY:intent=new Intent(Settings.ACTION_DISPLAY_SETTINGS);break;
            case DND:intent=new Intent("android.settings.ZEN_MODE_SETTINGS");break;
            case BATTERY:intent=new Intent(Intent.ACTION_POWER_USAGE_SUMMARY);break;
            case CLOCK:intent=new Intent(AlarmClock.ACTION_SHOW_ALARMS);break;
            case CAMERA:intent=new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);break;
            default:return outcomes.isEmpty()?"Routine finished.":String.join("\n",outcomes);
        }
        try{
            c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            outcomes.add("Opened "+r.target.label+"."+(r.target==RoutineSpec.Target.CLOCK?" No timer was requested.":""));
        }catch(RuntimeException e){outcomes.add("Couldn’t open "+r.target.label+".");}
        return String.join("\n",outcomes);
    }
    static boolean hasActions(RoutineSpec r){return r.volume>=0||r.minutes>0||r.target!=RoutineSpec.Target.NONE;}
}
