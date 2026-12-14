package com.jerry.pet;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.io.IOException;
final class GraphConsultationTest {
    static void check(boolean yes){if(!yes)throw new AssertionError();}
    public static void main(String[] args)throws IOException{
        final String question="Analyze time and memory trade-offs in two database index designs.";
        var ready=new AtomicBoolean(true);
        var count=new AtomicInteger();
        GraphConsultation.Worker worker=q->{
            check(question.equals(q)); count.incrementAndGet();
            return new OpenRouterCloud.Result("draft",null,"test:free",1);
        };
        GraphConsultation.Draft local=()->"offline plan";
        GraphConsultation.Finish finish=(a,external)->a==null?"local":"ANSWERED\nGemma reviewed "+a;
        check(GraphConsultation.run(question,ready::get,eligible->"CONSULT",local,worker,finish).equals(
            "[Gemma + OpenRouter · test:free] [Answered] Gemma reviewed draft"));
        check(GraphConsultation.run(question,ready::get,eligible->"LOCAL",local,worker,finish).equals("local"));
        check(GraphConsultation.run(question,ready::get,eligible->"CONSULT please",local,worker,finish).equals("local"));
        check(GraphConsultation.run("Could you open Wi-Fi settings",ready::get,eligible->"CONSULT",local,worker,finish).equals("local"));
        check(GraphConsultation.run("Explain a private key",ready::get,eligible->"CONSULT",local,worker,finish).equals("local"));
        check(GraphConsultation.run(question,ready::get,eligible->{check(eligible);ready.set(false);return "CONSULT";},local,worker,finish).equals("[Answered] Gemma reviewed offline plan"));
        check(count.get()==1);
        check(GraphConsultation.run(question,ready::get,eligible->{check(!eligible);return "PLAN";},local,worker,finish).equals("[Answered] Gemma reviewed offline plan"));
        ready.set(true);
        check(GraphConsultation.run(question,ready::get,eligible->"PLAN",local,worker,finish).equals("[Answered] Gemma reviewed offline plan"));
        check(GraphConsultation.run(question,ready::get,eligible->"CONSULT",local,q->new OpenRouterCloud.Result(null,"no quota",null,1),finish).equals("[Answered] Gemma reviewed offline plan"));
        check(GraphConsultation.run(question,ready::get,eligible->{throw new IOException();},local,worker,finish).equals("local"));
        check(count.get()==1);
        check(GraphConsultation.run(question,ready::get,eligible->"CONSULT",local,worker,(a,external)->{if(a!=null)throw new IOException();return "offline recovery";}).equals("offline recovery"));
        check(count.get()==2);
        check(GraphConsultation.run(question,ready::get,eligible->"PLAN",local,worker,
            (a,external)->"BLOCKED\nI need the dataset dimensions.").equals("[Needs follow-up] I need the dataset dimensions."));
        check(GraphConsultation.run(question,ready::get,eligible->"PLAN",local,worker,
            (a,external)->"Unmarked result.").equals("[Completion not verified] Unmarked result."));
        System.out.println("Gemma supervisor: strict routing, exact payload, one worker, return to Gemma and local fallback");
    }
}
