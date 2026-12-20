package com.jerry.pet;

import android.content.Context;
import static com.jerry.pet.BoundedWorkflow.Status.*;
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
        final boolean verified;
        Execution(String text,java.util.List<String> skipped,boolean verified){this.text=text;this.skipped=skipped;this.verified=verified;}
    }
    static Execution executeWithRecovery(Context c,BoundedWorkflow reviewed,BooleanSupplier live){
        if(!live.getAsBoolean())return new Execution("This session is no longer available.",java.util.Collections.emptyList(),false);
        StringBuilder report=new StringBuilder("Workflow report");
        BoundedWorkflow.Report run=reviewed.runConfirmedWithEvidence(step->perform(c,step,live,detail->report.append("\n  "+detail)),
            ()->!live.getAsBoolean());
        WorkflowTimelineActivity.record(c,run);
        if(!run.reason.isEmpty())report.append(" · ").append(run.reason);
        for(BoundedWorkflow.Outcome outcome:run.outcomes){
            report.append("\n").append(outcome.status.label(outcome.step.kind)).append(outcome.step.label());
        }
        boolean verified=!run.outcomes.isEmpty()&&run.outcomes.stream().allMatch(item->item.status==DONE);
        return new Execution(report.toString(),run.skippedAfterFailure(),verified);
    }
    private static BoundedWorkflow.Status perform(Context c,BoundedWorkflow.Step step,BooleanSupplier live,Consumer<String> detail){
        switch(step.kind){
            case CHECKLIST:
                try{
                    org.json.JSONArray list=new org.json.JSONArray(ProfileScope.prefs(c).getString("checklist","[]"));
                    java.util.ArrayList<String> lines=new java.util.ArrayList<>();
                    for(int i=0;i<Math.min(12,list.length());i++)lines.add(list.getString(i));
                    detail.accept(lines.isEmpty()?"Checklist is empty.":String.join(" · ",lines));return DONE;
                }catch(org.json.JSONException e){return FAILED;}
            case TIMER:
                return setTimer(c,step.amount,live,detail);
            case VOLUME:
                return setVolume(c,step.amount,live,detail);
            case WIFI:return openPanel(c,AgentActionApproval.Panel.WIFI,live,detail);
            case BLUETOOTH:return openPanel(c,AgentActionApproval.Panel.BLUETOOTH,live,detail);
            case DISPLAY:return openPanel(c,AgentActionApproval.Panel.DISPLAY,live,detail);
            default:return FAILED;
        }
    }
    static BoundedWorkflow.Status openPanel(Context c,AgentActionApproval.Panel panel,BooleanSupplier live,Consumer<String> detail){
        final String action;
        if(panel==null)return FAILED;
        switch(panel){
            case WIFI:action=android.provider.Settings.ACTION_WIFI_SETTINGS;break;
            case BLUETOOTH:action=android.provider.Settings.ACTION_BLUETOOTH_SETTINGS;break;
            case DISPLAY:action=android.provider.Settings.ACTION_DISPLAY_SETTINGS;break;
            default:return FAILED;
        }
        if(!live.getAsBoolean())return SKIPPED;
        try{
            c.startActivity(new android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
            return HANDOFF; // A successful API call does not prove the panel became visible.
        }catch(android.content.ActivityNotFoundException|SecurityException unavailable){
            detail.accept("Android could not launch that settings panel. Open it manually if needed.");
            return FAILED;
        }
    }
    static BoundedWorkflow.Status setTimer(Context c,int minutes,BooleanSupplier live,Consumer<String> detail){
        final String name="Workflow";
        Context scope=ProfileScope.pin(c);
        long duration=minutes*60_000L;
        boolean attempted=false;
        try{
            TimerBook.Entry existing=TimerBook.lookup(TimerBell.read(scope),name);
            if(existing!=null&&existing.due>android.os.SystemClock.elapsedRealtime()){
                detail.accept("A Workflow timer is already running. Ask “List my timers” or cancel it before trying again.");
                return FAILED;
            }
            if(!live.getAsBoolean())return SKIPPED;
            long before=android.os.SystemClock.elapsedRealtime();
            attempted=true;
            if(!TimerBell.set(scope,name,minutes*60,false,false)){
                TimerBook.Entry current=TimerBook.lookup(TimerBell.read(scope),name);
                detail.accept(current!=null&&current.due>android.os.SystemClock.elapsedRealtime()?
                    "A Workflow timer is already running. No second timer was started.":
                    "Couldn’t confirm the timer was saved. Ask “List my timers” before repeating it.");
                return UNVERIFIED;
            }
            TimerBook.Entry saved=TimerBook.lookup(TimerBell.read(scope),name);
            long after=android.os.SystemClock.elapsedRealtime();
            if(saved==null||saved.focus||saved.reminder||saved.due<before+duration||saved.due>after+duration||saved.due<=after){
                detail.accept("Couldn’t confirm the countdown. Ask “List my timers” before starting it again.");
                return UNVERIFIED;
            }
            detail.accept("Confirmed the assistant countdown. Ask “List my timers” to check the remaining time.");
            return DONE;
        }catch(RuntimeException unavailable){
            detail.accept("Timer setup or verification failed. It may already be listed. Ask “List my timers” before trying again.");
            return attempted?UNVERIFIED:FAILED;
        }
    }
    static BoundedWorkflow.Status setVolume(Context c,int requested,BooleanSupplier live,Consumer<String> detail){
        if(requested<0||requested>100)return FAILED;
        boolean attempted=false;
        try{
            android.media.AudioManager audio=c.getSystemService(android.media.AudioManager.class);
            if(audio==null||audio.isVolumeFixed()){
                detail.accept("Android reports that media volume can’t be adjusted for this audio output.");
                return FAILED;
            }
            int stream=android.media.AudioManager.STREAM_MUSIC;
            int min=android.os.Build.VERSION.SDK_INT>=28?audio.getStreamMinVolume(stream):0;
            int max=audio.getStreamMaxVolume(stream);
            if(max<=min){detail.accept("This audio output has no adjustable media volume steps.");return FAILED;}
            int target=WorkflowVolume.index(min,max,requested);
            if(!live.getAsBoolean())return SKIPPED;
            // One write only. Some audio outputs report the new level after a short delay.
            if(audio.getStreamVolume(stream)!=target){
                attempted=true;
                audio.setStreamVolume(stream,target,android.media.AudioManager.FLAG_SHOW_UI);
            }
            int observed=WorkflowVolume.observe(target,()->audio.getStreamVolume(stream),live,
                ()->android.os.SystemClock.sleep(45));
            if(observed!=target){
                detail.accept("Android still reports "+WorkflowVolume.percent(min,max,observed)+"% media volume, not the requested level. Check the active audio output before trying again.");
                return attempted?UNVERIFIED:FAILED;
            }
            boolean muted=audio.isStreamMute(stream);
            if(muted&&target>min){
                detail.accept("Android reports media is muted. Check the volume and mute state before repeating.");
                return attempted?UNVERIFIED:FAILED;
            }
            detail.accept("Verified media volume: "+WorkflowVolume.percent(min,max,observed)+"% (nearest available device step).");
            return DONE;
        }catch(SecurityException denied){
            detail.accept("Android denied volume access. Check Do Not Disturb and the active output before repeating.");
            return attempted?UNVERIFIED:FAILED;
        }catch(RuntimeException unavailable){
            detail.accept("Android could not change or confirm media volume for the current audio output.");
            return attempted?UNVERIFIED:FAILED;
        }
    }
    private WorkflowAndroid(){}
}
