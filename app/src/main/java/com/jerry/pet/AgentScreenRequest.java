package com.jerry.pet;

import java.util.concurrent.atomic.AtomicReference;

/** One ephemeral screen request. Only Android capture callbacks may produce CAPTURED. */
final class AgentScreenRequest {
    enum Outcome { CAPTURED, CANCELLED, FAILED, NO_LIVE_ORB }
    private final AtomicReference<Outcome> outcome=new AtomicReference<>();
    private final long deadline;
    AgentScreenRequest(long deadline){this.deadline=deadline;}
    boolean pending(long now){return now<deadline&&outcome.get()==null;}
    boolean complete(Outcome result){return outcome.compareAndSet(null,result);}
    Outcome result(){return outcome.get();}
    static String receipt(Outcome result){
        switch(result){
            case CAPTURED:return "Screenshot captured. It stays on this phone.";
            case CANCELLED:return "Screen sharing was cancelled. No screenshot was captured.";
            case NO_LIVE_ORB:return "Open the floating assistant and ask from its chat to take a screenshot.";
            default:return "No screenshot was captured.";
        }
    }
}
