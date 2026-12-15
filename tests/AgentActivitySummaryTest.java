package com.jerry.pet;

public final class AgentActivitySummaryTest {
    public static void main(String[] args){
        int battery=AgentActivitySummary.outcome("get_battery_level",true);
        int checklist=AgentActivitySummary.outcome("read_checklist",false);
        if(!AgentActivitySummary.text(battery|checklist).equals("Read battery level\nCouldn’t read local checklist"))
            throw new AssertionError("Unexpected rendered summary");
        if(AgentActivitySummary.outcome("secret-value",true)!=0
            ||!AgentActivitySummary.text(1<<28).isEmpty()
            ||!AgentActivitySummary.text(0).isEmpty()
            ||AgentActivitySummary.flags((1<<28)|battery)!=battery)
            throw new AssertionError("Unknown activity survived sanitization");
        System.out.println("Agent summary flags and redaction passed");
    }
}
