package com.jerry.pet;

import java.util.*;
import java.util.function.BooleanSupplier;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.state.AgentState;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;

/** LangGraph4j executes an already-reviewed plan; the planner is never a graph action. */
final class GraphWorkflowEngine {
    private static final String NEXT="next", STOP="stop";
    private static final String CANCELLED="cancelled", FAILED="step failed", ENGINE_ERROR="engine stopped";
    private static final String GATE="check_current_session", ACTION="run_reviewed_step", REPORT="finish_report";
    private GraphWorkflowEngine(){}

    static BoundedWorkflow.Report run(List<BoundedWorkflow.Step> steps,BoundedWorkflow.EvidenceAction actions,
                                      BooleanSupplier cancelled) {
        // Only an index and status enter the graph state. No serializer or checkpoint gets tools,
        // profile data or approvals. Completed outcomes stay here for partial-failure reporting.
        List<BoundedWorkflow.Outcome> outcomes=new ArrayList<>();
        String reason="";
        try{
            Map<String,String> gateRoutes=new HashMap<>();
            gateRoutes.put("run",ACTION);gateRoutes.put("report",REPORT);
            CompiledGraph<AgentState> graph=new StateGraph<AgentState>(AgentState::new)
                .addNode(GATE,node_async(state->{
                    int next=state.<Integer>value(NEXT).orElse(0);
                    if(!state.<String>value(STOP).orElse("").isEmpty()||next>=steps.size())return Collections.emptyMap();
                    return cancelled.getAsBoolean()?Collections.singletonMap(STOP,CANCELLED):Collections.emptyMap();
                }))
                .addNode(ACTION,node_async(state->{
                    // Check again at point of effect, not just when choosing the edge.
                    if(cancelled.getAsBoolean())return Collections.singletonMap(STOP,CANCELLED);
                    int index=state.<Integer>value(NEXT).orElse(0);
                    if(index!=outcomes.size()||index<0||index>=steps.size())
                        return Collections.singletonMap(STOP,ENGINE_ERROR);
                    BoundedWorkflow.Step step=steps.get(index);
                    BoundedWorkflow.Status status;
                    try{status=actions.perform(step);}
                    catch(RuntimeException failure){status=BoundedWorkflow.Status.UNVERIFIED;}
                    if(status==null)status=BoundedWorkflow.Status.UNVERIFIED;
                    outcomes.add(new BoundedWorkflow.Outcome(step,status));
                    Map<String,Object> update=new HashMap<>();
                    update.put(NEXT,index+1);
                    if(status==BoundedWorkflow.Status.FAILED)update.put(STOP,FAILED);
                    if(status==BoundedWorkflow.Status.UNVERIFIED)update.put(STOP,"effect not verified");
                    if(status==BoundedWorkflow.Status.SKIPPED)update.put(STOP,CANCELLED);
                    return update;
                }))
                .addNode(REPORT,node_async(state->Collections.singletonMap("finished",true)))
                .addEdge(START,GATE)
                .addConditionalEdges(GATE,edge_async(state->
                    state.<Integer>value(NEXT).orElse(0)<steps.size()&&state.<String>value(STOP).orElse("").isEmpty()?"run":"report"),gateRoutes)
                .addEdge(ACTION,GATE)
                .addEdge(REPORT,END)
                .compile(CompileConfig.builder().recursionLimit(20).build());
            Optional<AgentState> result=graph.invoke(Collections.emptyMap());
            if(result.isPresent()&&result.get().<Boolean>value("finished").orElse(false))reason=result.get().<String>value(STOP).orElse("");
            else reason=ENGINE_ERROR;
        }catch(Exception|LinkageError failure){
            // The engine is not retried. Earlier Android actions may already have taken effect.
            reason=ENGINE_ERROR;
        }
        for(int i=outcomes.size();i<steps.size();i++)
            outcomes.add(new BoundedWorkflow.Outcome(steps.get(i),BoundedWorkflow.Status.SKIPPED));
        return new BoundedWorkflow.Report(outcomes,reason);
    }
}
