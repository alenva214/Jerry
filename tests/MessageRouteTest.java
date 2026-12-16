package com.jerry.pet;
import java.util.*;
final class MessageRouteTest {
    static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
       String longAsk="Compare SQL and document databases in a small office, and explain which is easier to maintain over five years.";
       for(String s:new String[]{null,"hello","show checklist","checklist then timer 500","timer 5 then timer 6","open wifi settings then timer 5","checklist then tap Google","what does 'timer 5 then checklist' mean?","checklist then call mom","Ask OpenRouter: my password is pass14","Ask OpenRouter: email a@b.co","Ask OpenRouter: pull my files","Ask OpenRouter: explain https://private.example","“Ask OpenRouter: compare two fruits”"})
           check(MessageRoute.decide(s,true).kind==MessageRoute.Kind.LOCAL);
       check(MessageRoute.decide(longAsk,false).kind==MessageRoute.Kind.LOCAL);
       check(MessageRoute.decide("Ask OpenRouter: explain why the sky is blue",false).kind==MessageRoute.Kind.LOCAL);
       check(MessageRoute.decide(longAsk,true).kind==MessageRoute.Kind.LOCAL);
       check(MessageRoute.cloudConsultable(longAsk));
       check("explain why the sky is blue".equals(MessageRoute.decide("Ask OpenRouter: explain why the sky is blue",true).cloudText));
       var route=MessageRoute.decide("Please show my checklist, then set a 25-minute timer and set media volume to 50 percent then open Wi-Fi settings.",true);
       check(route.kind==MessageRoute.Kind.WORKFLOW_REVIEW);
       check(route.cloudText==null);
       check(route.workflowSteps.equals(Arrays.asList("checklist","timer 25","volume 50","open wifi settings")));
       try{route.workflowSteps.add("timer 30");throw new AssertionError();}catch(UnsupportedOperationException expected){}
       String publicQuestion="How does rainfall affect pasture growth?";
       if(!publicQuestion.equals(MessageRoute.reviewedCloudPayload(publicQuestion,true))
          ||!publicQuestion.equals(MessageRoute.reviewedCloudPayload("Ask OpenRouter: "+publicQuestion,false))
          ||MessageRoute.reviewedCloudPayload(publicQuestion,false)!=null
          ||MessageRoute.reviewedCloudPayload("Ask OpenRouter: What is my API key?",true)!=null
          ||MessageRoute.reviewedCloudPayload("Ask OpenRouter: Open Wi-Fi settings",true)!=null
          ||MessageRoute.reviewedCloudPayload("Can you please send my screenshot",true)!=null)throw new AssertionError("Cloud review boundary");
       System.out.println("Message route checks passed.");
    }
}
