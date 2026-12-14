package com.jerry.pet;

import android.content.Context;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Android adapter for the same bounded, user-reviewed graph in both chat surfaces. */
final class WorkflowAndroid {
    static String execute(Context c,BoundedWorkflow reviewed,BooleanSupplier live){
        if(!live.getAsBoolean())return "This session is no longer available.";
        StringBuilder report=new StringBuilder("Workflow report");
        BoundedWorkflow.Report run=reviewed.runConfirmed(step->perform(c,step,detail->report.append("\n  "+detail)),
            ()->!live.getAsBoolean());
        if(!run.reason.isEmpty())report.append(" · ").append(run.reason);
        for(BoundedWorkflow.Outcome outcome:run.outcomes){
            boolean panel=outcome.step.kind.leavesApp();
            report.append("\n").append(outcome.status==BoundedWorkflow.Status.DONE?
                panel?"Opened: ":"Done: ":outcome.status==BoundedWorkflow.Status.FAILED?"Couldn’t complete: ":"Skipped: ")
                .append(outcome.step.label());
        }
        return report.toString();
    }
    private static boolean perform(Context c,BoundedWorkflow.Step step,Consumer<String> detail){
        switch(step.kind){
            case CHECKLIST:
                try{
                    org.json.JSONArray list=new org.json.JSONArray(ProfileScope.prefs(c).getString("checklist","[]"));
                    java.util.ArrayList<String> lines=new java.util.ArrayList<>();
                    for(int i=0;i<Math.min(12,list.length());i++)lines.add(list.getString(i));
                    detail.accept(lines.isEmpty()?"Checklist is empty.":String.join(" · ",lines));return true;
                }catch(org.json.JSONException e){return false;}
            case TIMER:
                return TimerBell.set(c,"Workflow",step.amount*60,false,false);
            case VOLUME:
                android.media.AudioManager audio=c.getSystemService(android.media.AudioManager.class);
                if(audio==null||audio.isVolumeFixed())return false;
                int max=audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC);
                if(max<=0)return false;
                int volume=Math.round(max*step.amount/100f);
                if(android.os.Build.VERSION.SDK_INT>=28)volume=Math.max(audio.getStreamMinVolume(android.media.AudioManager.STREAM_MUSIC),volume);
                audio.setStreamVolume(android.media.AudioManager.STREAM_MUSIC,volume,0);
                return audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)==volume;
            case WIFI:case BLUETOOTH:case DISPLAY:
                String action=step.kind==BoundedWorkflow.Kind.WIFI?android.provider.Settings.ACTION_WIFI_SETTINGS:
                    step.kind==BoundedWorkflow.Kind.BLUETOOTH?android.provider.Settings.ACTION_BLUETOOTH_SETTINGS:
                    android.provider.Settings.ACTION_DISPLAY_SETTINGS;
                c.startActivity(new android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));return true;
            default:return false;
        }
    }
    private WorkflowAndroid(){}
}
