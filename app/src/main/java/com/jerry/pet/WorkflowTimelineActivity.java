package com.jerry.pet;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Profile-local receipts from reviewed workflows, without prompts, arguments or results. */
public final class WorkflowTimelineActivity extends Activity implements ProfileScope.Owner {
    private static final String PREFS="reviewed_workflow_timeline", KEY="runs";
    private static final int MAX=30, MAX_STEPS=4;
    private CompanionLook look;
    private ChatPalette palette;
    private LinearLayout rows;
    private Button clear;

    static Intent launch(Context c){
        return new Intent(c,WorkflowTimelineActivity.class).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value);
    }
    @Override public CompanionLook profile(){return look;}
    private static SharedPreferences vault(Context c){return ProfileScope.prefs(c,PREFS);}
    private static JSONArray read(SharedPreferences p){
        try{return new JSONArray(p.getString(KEY,"[]"));}
        catch(JSONException|ClassCastException invalid){return new JSONArray();}
    }
    static synchronized void record(Context c,BoundedWorkflow.Report finished){
        if(finished==null||finished.outcomes.isEmpty())return;
        try{
            JSONArray steps=new JSONArray();
            for(BoundedWorkflow.Outcome item:finished.outcomes){
                if(steps.length()>=MAX_STEPS)break;
                steps.put(new JSONObject().put("kind",item.step.kind.name()).put("status",item.status.name()));
            }
            SharedPreferences p=vault(c);
            JSONArray latest=new JSONArray().put(new JSONObject().put("time",System.currentTimeMillis()).put("steps",steps));
            JSONArray old=read(p);
            for(int i=0;i<Math.min(MAX-1,old.length());i++){
                JSONObject entry=old.optJSONObject(i);
                if(entry!=null)latest.put(entry);
            }
            p.edit().putString(KEY,latest.toString()).apply();
        }catch(JSONException|RuntimeException unavailable){/* A receipt failure cannot change the workflow outcome. */}
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);look=ProfileScope.from(this,getIntent());palette=ChatPalette.of(this);
        getWindow().setStatusBarColor(palette.canvas);getWindow().setNavigationBarColor(palette.canvas);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(palette.canvas);
        LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);
        int pad=dp(18);shell.setPadding(pad,pad,pad,pad);scroll.addView(shell);setContentView(scroll);
        button(shell,"‹ Back",this::finish);
        TextView heading=label(shell,look.nameForUser()+" task activity",24);heading.setTextColor(palette.accent);
        label(shell,"Recent workflows you approved. Only step types and outcomes are saved on this phone.",14);
        clear=button(shell,"Clear this profile’s activity",()->new AlertDialog.Builder(this)
            .setTitle("Clear task activity?")
            .setMessage("Only this profile’s workflow receipts will be removed. Chats and tasks stay as they are.")
            .setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->{clearHistory(this);render();}).show());
        rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);shell.addView(rows);
    }
    private static synchronized void clearHistory(Context c){vault(c).edit().remove(KEY).apply();}
    @Override protected void onResume(){super.onResume();render();}
    private void render(){
        rows.removeAllViews();
        JSONArray receipts=read(vault(this));
        int visible=0;
        for(int i=0;i<Math.min(MAX,receipts.length());i++){
            JSONObject item=receipts.optJSONObject(i);
            if(item==null)continue;
            JSONArray steps=item.optJSONArray("steps");
            if(steps==null)continue;
            StringBuilder summary=new StringBuilder();
            for(int k=0;k<Math.min(MAX_STEPS,steps.length());k++){
                JSONObject step=steps.optJSONObject(k);
                if(step==null)continue;
                try{
                    BoundedWorkflow.Kind kind=BoundedWorkflow.Kind.valueOf(step.optString("kind"));
                    BoundedWorkflow.Status outcome=BoundedWorkflow.Status.valueOf(step.optString("status"));
                    if(summary.length()>0)summary.append('\n');
                    summary.append(outcome==BoundedWorkflow.Status.FAILED?"Failed: ":outcome==BoundedWorkflow.Status.SKIPPED?"Skipped: ":kind.leavesApp()?"Launch requested: ":"Done: ").append(kind.label);
                }catch(IllegalArgumentException bad){/* Never echo unrecognized stored content. */}
            }
            if(summary.length()==0||item.optLong("time",0)<=0)continue;
            visible++;
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12),dp(5),dp(12),dp(5));
            android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
            bg.setColor(palette.surface);bg.setStroke(dp(1),palette.border);bg.setCornerRadius(dp(16));card.setBackground(bg);
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.topMargin=dp(8);rows.addView(card,params);
            label(card,java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT)
                .format(new java.util.Date(item.optLong("time"))),16).setTextColor(palette.muted);
            label(card,summary.toString(),14);
        }
        clear.setEnabled(receipts.length()>0);
        if(visible==0)label(rows,"No workflow activity yet.",15);
    }
    private TextView label(LinearLayout into,String text,int size){
        TextView view=new TextView(this);view.setText(text);view.setTextSize(size);view.setTextColor(palette.text);
        view.setPadding(0,dp(6),0,dp(6));into.addView(view);return view;
    }
    private Button button(LinearLayout into,String text,Runnable action){
        Button view=new Button(this);view.setText(text);view.setAllCaps(false);view.setMinHeight(dp(48));
        view.setTextColor(palette.text);view.setOnClickListener(v->action.run());into.addView(view);return view;
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
