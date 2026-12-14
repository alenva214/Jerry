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
        GraphConsultation.Finish finish=(a,external)->a==null?"local":"Gemma reviewed "+a;
        check(GraphConsultation.run(question,ready::get,()->"CONSULT",local,worker,finish).equals(
            "[Gemma + OpenRouter · test:free] Gemma reviewed draft"));
        check(GraphConsultation.run(question,ready::get,()->"LOCAL",local,worker,finish).equals("local"));
        check(GraphConsultation.run(question,ready::get,()->"CONSULT please",local,worker,finish).equals("local"));
        check(GraphConsultation.run("Could you open Wi-Fi settings",ready::get,()->"CONSULT",local,worker,finish).equals("local"));
        check(GraphConsultation.run("Explain a private key",ready::get,()->"CONSULT",local,worker,finish).equals("local"));
        check(GraphConsultation.run(question,ready::get,()->{ready.set(false);return "CONSULT";},local,worker,finish).equals("Gemma reviewed offline plan"));
        check(count.get()==1);
        ready.set(true);
        check(GraphConsultation.run(question,ready::get,()->"PLAN",local,worker,finish).equals("Gemma reviewed offline plan"));
        check(GraphConsultation.run(question,ready::get,()->"CONSULT",local,q->new OpenRouterCloud.Result(null,"no quota",null,1),finish).equals("Gemma reviewed offline plan"));
        check(GraphConsultation.run(question,ready::get,()->{throw new IOException();},local,worker,finish).equals("local"));
        check(count.get()==1);
        check(GraphConsultation.run(question,ready::get,()->"CONSULT",local,worker,(a,external)->{if(a!=null)throw new IOException();return "offline recovery";}).equals("offline recovery"));
        check(count.get()==2);
        System.out.println("Gemma supervisor: strict routing, exact payload, one worker, return to Gemma and local fallback");
    }
}
