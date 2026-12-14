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
        GraphConsultation.Finish finish=a->a==null?"local":"Gemma reviewed "+a;
        check(GraphConsultation.run(question,ready::get,()->"CONSULT",worker,finish).equals(
            "[Gemma + OpenRouter · test:free] Gemma reviewed draft"));
        check(GraphConsultation.run(question,ready::get,()->"LOCAL",worker,finish).equals("local"));
        check(GraphConsultation.run(question,ready::get,()->"CONSULT please",worker,finish).equals("local"));
        check(GraphConsultation.run("Could you open Wi-Fi settings",ready::get,()->"CONSULT",worker,finish).equals("local"));
        check(GraphConsultation.run("Explain a private key",ready::get,()->"CONSULT",worker,finish).equals("local"));
        check(GraphConsultation.run(question,ready::get,()->{ready.set(false);return "CONSULT";},worker,finish).equals("local"));
        check(count.get()==1);
        ready.set(true);
        check(GraphConsultation.run(question,ready::get,()->"CONSULT",q->new OpenRouterCloud.Result(null,"no quota",null,1),finish).equals("local"));
        check(GraphConsultation.run(question,ready::get,()->{throw new IOException();},worker,finish).equals("local"));
        check(count.get()==1);
        check(GraphConsultation.run(question,ready::get,()->"CONSULT",worker,a->{if(a!=null)throw new IOException();return "offline recovery";}).equals("offline recovery"));
        check(count.get()==2);
        System.out.println("Gemma supervisor: strict routing, exact payload, one worker, return to Gemma and local fallback");
    }
}
