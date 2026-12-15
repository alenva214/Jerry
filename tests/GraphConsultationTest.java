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
        GraphConsultation.Finish finish=(a,external)->a==null?"local":"internal notes\n<final_answer>Gemma reviewed "+a+"</final_answer>";
        check(GraphConsultation.run(question,ready::get,eligible->"CONSULT",local,worker,finish).equals(
            "Gemma reviewed draft"));
        check(GraphConsultation.run(question,ready::get,eligible->"LOCAL",local,worker,finish).equals("local"));
        check(GraphConsultation.run(question,ready::get,eligible->"CONSULT please",local,worker,finish).equals("local"));
        check(GraphConsultation.run("Could you open Wi-Fi settings",ready::get,eligible->"CONSULT",local,worker,finish).equals("local"));
        check(GraphConsultation.run("Explain a private key",ready::get,eligible->"CONSULT",local,worker,finish).equals("local"));
        check(GraphConsultation.run(question,ready::get,eligible->{check(eligible);ready.set(false);return "CONSULT";},local,worker,finish).equals("Gemma reviewed offline plan"));
        check(count.get()==1);
        check(GraphConsultation.run(question,ready::get,eligible->{check(!eligible);return "PLAN";},local,worker,finish).equals("Gemma reviewed offline plan"));
        ready.set(true);
        check(GraphConsultation.run(question,ready::get,eligible->"PLAN",local,worker,finish).equals("Gemma reviewed offline plan"));
        check(GraphConsultation.run(question,ready::get,eligible->"CONSULT",local,q->new OpenRouterCloud.Result(null,"no quota",null,1),finish).equals("Gemma reviewed offline plan"));
        check(GraphConsultation.run(question,ready::get,eligible->{throw new IOException();},local,worker,finish).equals("local"));
        check(count.get()==1);
        check(GraphConsultation.run(question,ready::get,eligible->"CONSULT",local,worker,(a,external)->{if(a!=null)throw new IOException();return "offline recovery";}).equals("offline recovery"));
        check(count.get()==2);
        check(GraphConsultation.run(question,ready::get,eligible->"PLAN",local,worker,
            (a,external)->a==null?"local":"<final_answer>I need the dataset dimensions.</final_answer>").equals("I need the dataset dimensions."));
        check(GraphConsultation.run(question,ready::get,eligible->"PLAN",local,worker,
            (a,external)->a==null?"clean fallback":"Unmarked result.").equals("clean fallback"));
        check(GraphConsultation.finalAnswer("<final_answer>1. Get ingredients\n2. Cook</final_answer>").startsWith("1. Get"));
        check(GraphConsultation.cleanDirect("<think>secret</think>Visible answer").equals("Visible answer"));
        check(GraphConsultation.cleanDirect("<think>unclosed").isEmpty());
        check(GraphConsultation.finalAnswer("<final_answer>unfinished").isEmpty());
        java.util.List<GraphConsultation.Route> routes=new java.util.ArrayList<>();
        GraphConsultation.run(question,ready::get,eligible->"CONSULT",local,worker,finish,routes::add);
        GraphConsultation.run(question,ready::get,eligible->"LOCAL",local,worker,finish,routes::add);
        GraphConsultation.run(question,ready::get,eligible->"CONSULT",local,
            q->new OpenRouterCloud.Result(null,"no quota",null,1),finish,routes::add);
        check(routes.equals(java.util.List.of(GraphConsultation.Route.CLOUD_ASSISTED,
            GraphConsultation.Route.LOCAL,GraphConsultation.Route.CLOUD_FALLBACK)));
        System.out.println("Gemma supervisor: strict routing, exact payload, one worker, return to Gemma and local fallback");
    }
}
