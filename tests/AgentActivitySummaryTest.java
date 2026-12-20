package com.jerry.pet;

public final class AgentActivitySummaryTest {
    public static void main(String[] args){
        int battery=AgentActivitySummary.outcome("get_battery_level",true);
        int checklist=AgentActivitySummary.outcome("read_checklist",false);
        if(!AgentActivitySummary.text(battery|checklist).equals("Read battery level\nCouldn’t read local checklist"))
            throw new AssertionError("Unexpected rendered summary");
        if(AgentActivitySummary.outcome("secret-value",true)!=0
            ||!AgentActivitySummary.text(1<<30).isEmpty()
            ||!AgentActivitySummary.text(0).isEmpty()
            ||AgentActivitySummary.flags((1<<30)|battery)!=battery)
            throw new AssertionError("Unknown activity survived sanitization");
        int noTimer=AgentActivitySummary.timerNotStarted();
        if(AgentActivitySummary.flags(noTimer)!=noTimer
            ||!AgentActivitySummary.text(noTimer).equals("No timer was started")
            ||noTimer==AgentActivitySummary.outcome("start_assistant_timer",true))
            throw new AssertionError("Timer review without execution must be a distinct outcome");
        for(boolean ok:new boolean[]{true,false}){
            int flag=AgentActivitySummary.outcome("read_media_volume",ok);
            if(flag==0||AgentActivitySummary.flags(flag)!=flag||
                !AgentActivitySummary.text(flag).equals(ok?"Read media volume":"Couldn’t read media volume"))
                throw new AssertionError("Media volume must have a distinct sanitized receipt");
        }
        int timers=AgentActivitySummary.outcome("read_active_countdowns",true);
        if(timers==0||AgentActivitySummary.flags(timers)!=timers||
            !AgentActivitySummary.text(timers).equals("Read active assistant timers"))
            throw new AssertionError("Countdown snapshot has no safe activity receipt");
        System.out.println("Agent summary flags and redaction passed");
    }
}
