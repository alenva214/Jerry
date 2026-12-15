package com.jerry.pet;

import android.content.Context;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Android adapter for the same bounded, user-reviewed graph in both chat surfaces. */
final class WorkflowAndroid {
    static String execute(Context c,BoundedWorkflow reviewed,BooleanSupplier live){
        return executeWithRecovery(c,reviewed,live).text;
    }
    static final class Execution{
        final String text;
        final java.util.List<String> skipped;
        Execution(String text,java.util.List<String> skipped){this.text=text;this.skipped=skipped;}
    }
    static Execution executeWithRecovery(Context c,BoundedWorkflow reviewed,BooleanSupplier live){
        if(!live.getAsBoolean())return new Execution("This session is no longer available.",java.util.Collections.emptyList());
        StringBuilder report=new StringBuilder("Workflow report");
        BoundedWorkflow.Report run=reviewed.runConfirmed(step->perform(c,step,live,detail->report.append("\n  "+detail)),
            ()->!live.getAsBoolean());
        WorkflowTimelineActivity.record(c,run);
        if(!run.reason.isEmpty())report.append(" · ").append(run.reason);
        for(BoundedWorkflow.Outcome outcome:run.outcomes){
            boolean panel=outcome.step.kind.leavesApp();
            report.append("\n").append(outcome.status==BoundedWorkflow.Status.DONE?
                panel?"Opened: ":"Done: ":outcome.status==BoundedWorkflow.Status.FAILED?"Couldn’t complete: ":"Skipped: ")
                .append(outcome.step.label());
        }
        return new Execution(report.toString(),run.skippedAfterFailure());
    }
    private static boolean perform(Context c,BoundedWorkflow.Step step,BooleanSupplier live,Consumer<String> detail){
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
                return setVolume(c,step.amount,live,detail);
            case WIFI:case BLUETOOTH:case DISPLAY:
                String action=step.kind==BoundedWorkflow.Kind.WIFI?android.provider.Settings.ACTION_WIFI_SETTINGS:
                    step.kind==BoundedWorkflow.Kind.BLUETOOTH?android.provider.Settings.ACTION_BLUETOOTH_SETTINGS:
                    android.provider.Settings.ACTION_DISPLAY_SETTINGS;
                c.startActivity(new android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));return true;
            default:return false;
        }
    }
    private static boolean setVolume(Context c,int requested,BooleanSupplier live,Consumer<String> detail){
        try{
            android.media.AudioManager audio=c.getSystemService(android.media.AudioManager.class);
            if(audio==null||audio.isVolumeFixed()){
                detail.accept("Android reports that media volume can’t be adjusted for this audio output.");
                return false;
            }
            int stream=android.media.AudioManager.STREAM_MUSIC;
            int min=android.os.Build.VERSION.SDK_INT>=28?audio.getStreamMinVolume(stream):0;
            int max=audio.getStreamMaxVolume(stream);
            if(max<=min){detail.accept("This audio output has no adjustable media volume steps.");return false;}
            int target=WorkflowVolume.index(min,max,requested);
            if(!live.getAsBoolean())return false;
            // One write only. Some audio outputs report the new level after a short delay.
            if(audio.getStreamVolume(stream)!=target)
                audio.setStreamVolume(stream,target,android.media.AudioManager.FLAG_SHOW_UI);
            int observed=WorkflowVolume.observe(target,()->audio.getStreamVolume(stream),live,
                ()->android.os.SystemClock.sleep(45));
            if(observed!=target){
                detail.accept("Android still reports "+WorkflowVolume.percent(min,max,observed)+"% media volume, not the requested level. Check the active audio output and try again.");
                return false;
            }
            boolean muted=audio.isStreamMute(stream);
            if(muted&&target>min){
                detail.accept("Android reports media is muted. Unmute it and rerun the workflow.");
                return false;
            }
            detail.accept("Verified media volume: "+WorkflowVolume.percent(min,max,observed)+"% (nearest available device step).");
            return true;
        }catch(SecurityException denied){
            detail.accept("Android blocked this volume change. Check Do Not Disturb and the active audio output.");
            return false;
        }catch(RuntimeException unavailable){
            detail.accept("Android could not change or confirm media volume for the current audio output.");
            return false;
        }
    }
    private WorkflowAndroid(){}
}
