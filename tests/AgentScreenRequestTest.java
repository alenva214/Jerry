package com.jerry.pet;
public final class AgentScreenRequestTest {
    public static void main(String[] args){
        AgentScreenRequest cancelled=new AgentScreenRequest(100);
        if(!cancelled.pending(90)||cancelled.pending(100))throw new AssertionError("deadline");
        if(!cancelled.complete(AgentScreenRequest.Outcome.CANCELLED)||
            cancelled.complete(AgentScreenRequest.Outcome.CAPTURED)||
            !AgentScreenRequest.receipt(cancelled.result()).contains("No screenshot"))
            throw new AssertionError("cancelled request accepted a late frame");
        AgentScreenRequest real=new AgentScreenRequest(100);
        if(!real.complete(AgentScreenRequest.Outcome.CAPTURED)||
            !AgentScreenRequest.receipt(real.result()).startsWith("Screenshot captured"))
            throw new AssertionError("verified frame receipt");
        System.out.println("v12 screenshot: deadline, cancelled late frame and verified receipt");
    }
}
