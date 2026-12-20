package com.jerry.pet;

/** Stores only app-defined action/outcome flags, never model text or tool arguments. */
final class AgentActivitySummary {
    private static final int BATTERY_OK=1, BATTERY_FAILED=2, CHECKLIST_OK=4, CHECKLIST_FAILED=8, TIMER_OK=16, TIMER_NOT_VERIFIED=32, SCREEN_OK=64, SCREEN_DENIED=128, SCREEN_FAILED=256, CLOUD_OK=512, CLOUD_FAILED=1024, SEARCH_OK=2048, SEARCH_FAILED=4096, CLOCK_OK=8192, CLOCK_FAILED=16384, MATH_OK=32768, MATH_FAILED=65536, TIMER_NOT_STARTED=131072, MEDIA_VOLUME_OK=262144, MEDIA_VOLUME_FAILED=524288, VOLUME_SET_OK=1048576, VOLUME_SET_FAILED=2097152, VOLUME_NOT_APPLIED=4194304, TIMERS_OK=8388608, TIMERS_FAILED=16777216, SEARCH_INCOMPLETE=33554432, SETTINGS_HANDOFF=67108864, SETTINGS_NOT_OPENED=134217728, WORKFLOW_DONE=268435456, WORKFLOW_INCOMPLETE=536870912;
    private AgentActivitySummary(){}
    static int flags(int value){return value & 1073741823;}
    static int outcome(String registeredTool,boolean verified){
        if("get_battery_level".equals(registeredTool))return verified?BATTERY_OK:BATTERY_FAILED;
        if("read_checklist".equals(registeredTool))return verified?CHECKLIST_OK:CHECKLIST_FAILED;
        if("start_assistant_timer".equals(registeredTool))return verified?TIMER_OK:TIMER_NOT_VERIFIED;
        if("read_device_datetime".equals(registeredTool))return verified?CLOCK_OK:CLOCK_FAILED;
        if("read_media_volume".equals(registeredTool))return verified?MEDIA_VOLUME_OK:MEDIA_VOLUME_FAILED;
        if("set_media_volume".equals(registeredTool))return verified?VOLUME_SET_OK:VOLUME_SET_FAILED;
        if("read_active_countdowns".equals(registeredTool))return verified?TIMERS_OK:TIMERS_FAILED;
        return 0;
    }
    static int workflowOutcome(boolean verified){return verified?WORKFLOW_DONE:WORKFLOW_INCOMPLETE;}
    static int settingsHandoff(boolean requested){return requested?SETTINGS_HANDOFF:SETTINGS_NOT_OPENED;}
    static int volumeNotApplied(){return VOLUME_NOT_APPLIED;}
    static int timerNotStarted(){return TIMER_NOT_STARTED;}
    static int screenOutcome(String status){
        if("CAPTURED".equals(status))return SCREEN_OK;
        if("CANCELLED".equals(status))return SCREEN_DENIED;
        return SCREEN_FAILED;
    }
    static int cloudOutcome(boolean usable){return usable?CLOUD_OK:CLOUD_FAILED;}
    static int searchOutcome(boolean usable){return usable?SEARCH_OK:SEARCH_FAILED;}
    static int searchIncomplete(){return SEARCH_INCOMPLETE;}
    static int mathOutcome(boolean success){return success?MATH_OK:MATH_FAILED;}
    static String text(int value){
        StringBuilder out=new StringBuilder();
        append(out,value,BATTERY_OK,"Read battery level");
        append(out,value,BATTERY_FAILED,"Couldn’t read battery level");
        append(out,value,CHECKLIST_OK,"Read local checklist");
        append(out,value,CHECKLIST_FAILED,"Couldn’t read local checklist");
        append(out,value,TIMER_OK,"Verified local countdown");
        append(out,value,TIMER_NOT_VERIFIED,"Timer not verified");
        append(out,value,TIMER_NOT_STARTED,"No timer was started");
        append(out,value,SCREEN_OK,"Captured one local screenshot");
        append(out,value,SCREEN_DENIED,"Screen sharing cancelled");
        append(out,value,SCREEN_FAILED,"No screenshot captured");
        append(out,value,CLOUD_OK,"Consulted OpenRouter Free");
        append(out,value,CLOUD_FAILED,"OpenRouter Free unavailable");
        append(out,value,SEARCH_OK,"Looked up public web results");
        append(out,value,SEARCH_INCOMPLETE,"Some web search engines didn’t respond");
        append(out,value,SEARCH_FAILED,"Web search returned no usable results");
        append(out,value,CLOCK_OK,"Read device date and time");
        append(out,value,CLOCK_FAILED,"Couldn’t read device date and time");
        append(out,value,MATH_OK,"Checked arithmetic with a local specialist");
        append(out,value,MATH_FAILED,"Local specialist couldn’t calculate");
        append(out,value,MEDIA_VOLUME_OK,"Read media volume");
        append(out,value,MEDIA_VOLUME_FAILED,"Couldn’t read media volume");
        append(out,value,VOLUME_SET_OK,"Verified media volume setting");
        append(out,value,VOLUME_SET_FAILED,"Media volume change not verified");
        append(out,value,VOLUME_NOT_APPLIED,"Media volume was not changed");
        append(out,value,TIMERS_OK,"Read active assistant timers");
        append(out,value,TIMERS_FAILED,"Couldn’t read active assistant timers");
        append(out,value,SETTINGS_HANDOFF,"Requested an Android Settings panel");
        append(out,value,SETTINGS_NOT_OPENED,"No Android Settings handoff");
        append(out,value,WORKFLOW_DONE,"Verified both local workflow steps");
        append(out,value,WORKFLOW_INCOMPLETE,"Workflow was declined or not fully verified");
        return out.toString();
    }
    private static void append(StringBuilder out,int value,int mask,String label){
        if((value&mask)==0)return;
        if(out.length()>0)out.append('\n');
        out.append(label);
    }
}
