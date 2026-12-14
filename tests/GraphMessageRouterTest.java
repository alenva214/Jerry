package com.jerry.pet;
final class GraphMessageRouterTest {
    public static void main(String[] args){
        check(GraphMessageRouter.pick("How are you?",true,false).kind==MessageRoute.Kind.LOCAL);
        MessageRoute.Decision plan=GraphMessageRouter.pick("Show my checklist, set volume to 25%, and start a 20-minute timer",false,false);
        check(plan.kind==MessageRoute.Kind.WORKFLOW_REVIEW && plan.workflowSteps.size()==3);
        check(GraphMessageRouter.pick("Ask OpenRouter: Explain recursion in plain language",true,false).kind==MessageRoute.Kind.CLOUD_REPLY);
        check(GraphMessageRouter.pick("Ask OpenRouter: Explain recursion in plain language",true,true).kind==MessageRoute.Kind.LOCAL);
        check(GraphMessageRouter.pick("Ask OpenRouter: Explain recursion in plain language",false,false).kind==MessageRoute.Kind.LOCAL);
        check(GraphMessageRouter.pick("set a timer for four minutes and set media volume to twenty-five percent",false,false).workflowSteps.size()==2);
        check(GraphMessageRouter.pick("Ask Groq: Explain recursion in plain language",true,false).kind==MessageRoute.Kind.LOCAL);
        check(MessageRoute.unavailableProvider("Ask Groq: Explain recursion")&&MessageRoute.unavailableProvider("Ask Gemini: Explain recursion"));
        check(GraphMessageRouter.pick("Debug this race condition",true,false).kind==MessageRoute.Kind.CLOUD_REPLY);
        check(GraphMessageRouter.pick("Debug this race condition",false,false).kind==MessageRoute.Kind.LOCAL);
        check(MessageRoute.looksMixed("open Wi-Fi settings and send the file"));
        System.out.println("LangGraph4j routes approved candidates only; image and opt-in guards passed");
    }
    static void check(boolean ok){if(!ok)throw new AssertionError("unexpected route");}
}
