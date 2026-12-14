package com.jerry.pet;

import java.util.*;

/** The model may return data for an editable proposal, never an executable action object. */
final class WorkflowProposal {
    static final String TOOL="propose_workflow";
    static final String SCHEMA="{\"name\":\""+TOOL+"\",\"description\":\"Propose an editable workflow. Does not run actions.\","
        +"\"parameters\":{\"type\":\"object\",\"properties\":{\"steps\":{\"type\":\"array\",\"items\":{\"type\":\"string\"}}},\"required\":[\"steps\"]}}";

    static String decode(String name,Map<String,?> args){
        if(!TOOL.equals(name)||args==null||args.size()!=1||!(args.get("steps") instanceof List))
            throw new IllegalArgumentException("Invalid workflow proposal.");
        List<?> raw=(List<?>)args.get("steps");
        if(raw.isEmpty()||raw.size()>4)throw new IllegalArgumentException("Invalid number of steps.");
        List<String> commands=new ArrayList<>();
        for(Object next:raw){
            if(!(next instanceof String))throw new IllegalArgumentException("Invalid step.");
            commands.add((String)next);
        }
        return validate(commands);
    }

    static String text(String raw){
        if(raw==null||raw.length()>230)throw new IllegalArgumentException("Missing or oversized draft.");
        return validate(Arrays.asList(raw.trim().split("\\r?\\n",-1)));
    }

    private static String validate(List<String> entries){
        BoundedWorkflow.draft(entries);
        return String.join("\n",entries);
    }
    private WorkflowProposal(){}
}
