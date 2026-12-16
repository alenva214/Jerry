package com.jerry.pet;

import android.content.Context;
import android.os.Handler;
import java.util.function.BooleanSupplier;

/** Per-turn authority for displaying and sending one exact current public text request. */
final class AgentCloudGate {
    final Context ui;
    final Handler main;
    final boolean floating;
    final BooleanSupplier session;
    AgentCloudGate(Context ui,Handler main,boolean floating,BooleanSupplier session){
        this.ui=ui;this.main=main;this.floating=floating;this.session=session;
    }
    boolean live(){return session.getAsBoolean()&&AgentActionReview.unlocked(ui);}
    void reviewSearch(AgentActionApproval approval,String origin,String exact,BooleanSupplier stillAllowed){
        AgentActionReview.show(ui,main,floating,approval,stillAllowed,
            "Search with your SearXNG server?","Send only this query to "+origin+":\n\n"+exact,"Search");
    }
    void review(AgentActionApproval approval,String exact,BooleanSupplier stillAllowed){
        AgentActionReview.show(ui,main,floating,approval,stillAllowed,
            "Send this text to OpenRouter Free?",
            "Only the text below will be sent. Chat history and attachments stay on this phone.\n\n"+exact,
            "Send text");
    }
}
