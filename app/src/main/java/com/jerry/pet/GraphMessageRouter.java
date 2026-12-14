package com.jerry.pet;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.state.AgentState;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;

/** LangGraph4j routes a classification to an entry point. No network or tools in this graph. */
final class GraphMessageRouter {
    private static CompiledGraph<AgentState> graph;
    private static synchronized CompiledGraph<AgentState> graph()throws Exception{
        if(graph!=null)return graph;
        Map<String,String> routes=new HashMap<>();
        for(MessageRoute.Kind k:MessageRoute.Kind.values())routes.put(k.name(),k.name());
        StateGraph<AgentState> select=new StateGraph<AgentState>(AgentState::new)
            .addNode("route",node_async(s->Collections.emptyMap()))
            .addEdge(START,"route")
            .addConditionalEdges("route",edge_async(s->s.<String>value("candidate").orElse("LOCAL")),routes);
        for(MessageRoute.Kind k:MessageRoute.Kind.values())
            select.addNode(k.name(),node_async(s->Collections.singletonMap("selected",k.name())))
                .addEdge(k.name(),END);
        graph=select.compile(CompileConfig.builder().recursionLimit(8).build());return graph;
    }
    static MessageRoute.Decision pick(String text,boolean cloudReady,boolean hasImage){
        if(hasImage)return MessageRoute.decide(null,false);
        MessageRoute.Decision candidate=MessageRoute.decide(text,cloudReady);
        try{
            Optional<AgentState> choice=graph().invoke(Collections.singletonMap("candidate",candidate.kind.name()));
            if(choice.isPresent()&&candidate.kind.name().equals(choice.get().<String>value("selected").orElse(null)))
                return candidate;
        }catch(Exception|LinkageError ignored){}
        return MessageRoute.decide(null,false); // Fail closed: no network or multi-action workflow.
    }
    private GraphMessageRouter(){}
}
