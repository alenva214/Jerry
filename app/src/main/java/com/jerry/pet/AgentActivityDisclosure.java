package com.jerry.pet;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared collapsed-by-default disclosure in floating and full chat. */
final class AgentActivityDisclosure {
    private AgentActivityDisclosure(){}
    static void attach(Context context,LinearLayout parent,int flags,int color){
        String summary=AgentActivitySummary.text(flags);
        if(summary.isEmpty())return;
        TextView toggle=new TextView(context);
        toggle.setText("Thinking ▸");toggle.setTextColor(color);toggle.setTextSize(13);
        toggle.setMinHeight(Math.round(48*context.getResources().getDisplayMetrics().density));
        toggle.setGravity(android.view.Gravity.CENTER_VERTICAL);
        toggle.setContentDescription("Thinking. Show activity summary");
        TextView details=new TextView(context);
        details.setText(summary);details.setTextColor(color);details.setTextSize(13);
        details.setVisibility(View.GONE);
        toggle.setOnClickListener(v->{
            boolean show=details.getVisibility()!=View.VISIBLE;
            details.setVisibility(show?View.VISIBLE:View.GONE);
            toggle.setText(show?"Thinking ▾":"Thinking ▸");
            toggle.setContentDescription(show?"Thinking. Hide activity summary":"Thinking. Show activity summary");
        });
        parent.addView(toggle);parent.addView(details);
    }
}
