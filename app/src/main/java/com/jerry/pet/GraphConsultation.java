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
    interface Decide { String get() throws IOException; }
    interface Worker { OpenRouterCloud.Result ask(String currentText); }
    interface Finish { String reply(String advisoryText) throws IOException; }

    static String run(String current,BooleanSupplier allowed,Decide decide,Worker worker,Finish finish)throws IOException {
        if(!MessageRoute.cloudConsultable(current)||!allowed.getAsBoolean())return finish.reply(null);
        OpenRouterCloud.Result[] advice={null};
        try {
            new StateGraph<AgentState>(AgentState::new)
                .addNode("gemma_decide",node_async(s->{
                    boolean consult=false;
                    try{consult="CONSULT".equals(decide.get());}catch(IOException ignored){}
                    return Collections.singletonMap("consult",consult);
                }))
                .addNode("cloud_advisor",node_async(s->{
                    if(allowed.getAsBoolean())advice[0]=worker.ask(current);
                    return Collections.emptyMap();
                }))
                .addNode("gemma_resume",node_async(s->Collections.emptyMap()))
                .addEdge(START,"gemma_decide")
                .addConditionalEdges("gemma_decide",edge_async(s->
                    s.<Boolean>value("consult").orElse(false)?"yes":"no"),
                    Map.of("yes","cloud_advisor","no","gemma_resume"))
                .addEdge("cloud_advisor","gemma_resume")
                .addEdge("gemma_resume",END)
                .compile(CompileConfig.builder().recursionLimit(8).build())
                .invoke(Collections.emptyMap());
        }catch(Exception|LinkageError ignored){ advice[0]=null; }
        OpenRouterCloud.Result used=advice[0];
        if(used==null||!used.ok()||!allowed.getAsBoolean())return finish.reply(null);
        String answer;
        try{answer=finish.reply(used.text);}catch(IOException failed){return finish.reply(null);}
        if(answer==null||answer.isBlank())return finish.reply(null);
        return "[Gemma + OpenRouter · "+used.model+"] "+answer;
    }
    private GraphConsultation(){}
}
