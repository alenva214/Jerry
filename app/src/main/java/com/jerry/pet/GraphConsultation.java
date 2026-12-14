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
    interface Decide { String get(boolean cloudEligible) throws IOException; }
    interface Draft { String plan() throws IOException; }
    interface Worker { OpenRouterCloud.Result ask(String currentText); }
    interface Finish { String reply(String draft,boolean external) throws IOException; }

    static String run(String current,BooleanSupplier allowed,Decide decide,Draft local,Worker worker,Finish finish)throws IOException {
        if(!MessageRoute.cloudConsultable(current))return finish.reply(null,false);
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
            String plan=localPlan[0];
            if(plan==null||plan.trim().isEmpty())return finish.reply(null,false);
            String planned=finish.reply(plan,false);
            return planned==null||planned.trim().isEmpty()?finish.reply(null,false):completion(planned);
        }
        String answer;
        try{answer=finish.reply(used.text,true);}catch(IOException failed){return finish.reply(null,false);}
        if(answer==null||answer.trim().isEmpty())return finish.reply(null,false);
        return "[Gemma + OpenRouter · "+used.model+"] "+completion(answer);
    }
    private static String completion(String text){
        String answer=text.trim();
        int newline=answer.indexOf('\n');
        if(newline>0){
            String state=answer.substring(0,newline).trim();
            String body=answer.substring(newline+1).trim();
            if(!body.isEmpty()){
                if("ANSWERED".equals(state))return "[Answered] "+body;
                if("BLOCKED".equals(state))return "[Needs follow-up] "+body;
            }
        }
        return "[Completion not verified] "+answer;
    }
    private GraphConsultation(){}
}
