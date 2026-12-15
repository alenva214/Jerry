package com.jerry.pet;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.state.AgentState;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;

/** A bounded supervisor: decide locally, consult one text worker, return to the supervisor. */
final class GraphConsultation {
    enum Route { LOCAL, CLOUD_ASSISTED, CLOUD_FALLBACK }
    interface Decide { String get(boolean cloudEligible) throws IOException; }
    interface Draft { String plan() throws IOException; }
    interface Worker { OpenRouterCloud.Result ask(String currentText); }
    interface Finish { String reply(String draft,boolean external) throws IOException; }

    static String run(String current,BooleanSupplier allowed,Decide decide,Draft local,Worker worker,Finish finish)throws IOException {
        return run(current,allowed,decide,local,worker,finish,ignored->{});
    }
    static String run(String current,BooleanSupplier allowed,Decide decide,Draft local,Worker worker,Finish finish,
                      java.util.function.Consumer<Route> receipt)throws IOException {
        if(!MessageRoute.cloudConsultable(current))return mark(finish.reply(null,false),Route.LOCAL,receipt);
        OpenRouterCloud.Result[] advice={null};
        String[] localPlan={null};
        try {
            new StateGraph<AgentState>(AgentState::new)
                .addNode("gemma_decide",node_async(s->{
                    String next="finish";
                    try{
                        String decision=decide.get(allowed.getAsBoolean());
                        if("CONSULT".equals(decision))next=allowed.getAsBoolean()?"consult":"plan";
                        else if("PLAN".equals(decision))next="plan";
                    }catch(IOException ignored){}
                    return Collections.singletonMap("next",next);
                }))
                .addNode("cloud_advisor",node_async(s->{
                    if(allowed.getAsBoolean())advice[0]=worker.ask(current);
                    return Collections.singletonMap("next",advice[0]!=null&&advice[0].ok()?"finish":"plan");
                }))
                .addNode("gemma_plan",node_async(s->{
                    try{localPlan[0]=local.plan();}catch(IOException ignored){}
                    return Collections.emptyMap();
                }))
                .addNode("gemma_resume",node_async(s->Collections.emptyMap()))
                .addEdge(START,"gemma_decide")
                .addConditionalEdges("gemma_decide",edge_async(s->
                    s.<String>value("next").orElse("finish")),
                    Map.of("consult","cloud_advisor","plan","gemma_plan","finish","gemma_resume"))
                .addConditionalEdges("cloud_advisor",edge_async(s->s.<String>value("next").orElse("plan")),
                    Map.of("plan","gemma_plan","finish","gemma_resume"))
                .addEdge("gemma_plan","gemma_resume")
                .addEdge("gemma_resume",END)
                .compile(CompileConfig.builder().recursionLimit(8).build())
                .invoke(Collections.emptyMap());
        }catch(Exception|LinkageError ignored){ advice[0]=null; }
        OpenRouterCloud.Result used=advice[0];
        if(used==null||!used.ok()||!allowed.getAsBoolean()){
            Route route=used==null?Route.LOCAL:Route.CLOUD_FALLBACK;
            String plan=localPlan[0];
            if(plan==null||plan.trim().isEmpty())return mark(finish.reply(null,false),route,receipt);
            try{
                String planned=finalAnswer(finish.reply(plan,false));
                if(!planned.isEmpty())return mark(planned,route,receipt);
            }catch(IOException ignored){}
            return mark(finish.reply(null,false),route,receipt);
        }
        try{
            String answer=finalAnswer(finish.reply(used.text,true));
            if(!answer.isEmpty())return mark(answer,Route.CLOUD_ASSISTED,receipt);
        }catch(IOException ignored){}
        return mark(finish.reply(null,false),Route.CLOUD_FALLBACK,receipt);
    }
    private static String mark(String answer,Route route,java.util.function.Consumer<Route> receipt){
        if(answer!=null&&!answer.trim().isEmpty())receipt.accept(route);
        return answer;
    }
    static String finalAnswer(String text){
        if(text==null)return "";
        java.util.regex.Matcher match=java.util.regex.Pattern.compile(
            "(?is)<final_answer>(.*?)</final_answer>").matcher(text);
        if(!match.find())return "";
        String body=cleanDirect(match.group(1));
        return match.find()?"":body;
    }
    static String cleanDirect(String text){
        if(text==null)return "";
        String answer=text.replaceAll("(?is)<(think|thinking|analysis|reasoning|scratchpad|internal_plan)\\b[^>]*>.*?</\\1\\s*>","").trim();
        answer=answer.replaceFirst("(?i)^(?:ANSWERED|BLOCKED)\\s*\\R", "").trim();
        if(answer.matches("(?is).*</?(?:think|thinking|analysis|reasoning|scratchpad|internal_plan|final_answer)\\b.*")
            ||answer.matches("(?is)^(?:internal (?:plan|draft|notes)|chain of thought|scratchpad)\\s*:.*"))return "";
        return answer;
    }
    private GraphConsultation(){}
}
