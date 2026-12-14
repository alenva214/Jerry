package com.jerry.pet;
import java.util.*;
final class WorkflowProposalTest {
    public static void main(String[] args){
        Map<String,Object> plan=Collections.singletonMap("steps",Arrays.asList("checklist","timer 20","open display settings"));
        if(!WorkflowProposal.decode(WorkflowProposal.TOOL,plan).equals("checklist\ntimer 20\nopen display settings"))
            throw new AssertionError("expected valid draft");
        for(Object bad:new Object[]{Arrays.asList("shell x"),Arrays.asList(15),Arrays.asList("timer 0"),
                Arrays.asList("open wifi settings","checklist"),Arrays.asList("timer 2\nvolume 20"),Arrays.asList("timer 3","timer 6")}) {
            try{WorkflowProposal.decode(WorkflowProposal.TOOL,Collections.singletonMap("steps",bad));throw new AssertionError(bad);}
            catch(IllegalArgumentException expected){}
        }
        try{WorkflowProposal.decode("execute",plan);throw new AssertionError("wrong tool");}
        catch(IllegalArgumentException expected){}
        if(!"volume 25".equals(WorkflowProposal.text("volume 25")))throw new AssertionError("validated fallback");
        System.out.println("Structured workflow arguments, allowlist, ordering and fallback passed");
    }
}
