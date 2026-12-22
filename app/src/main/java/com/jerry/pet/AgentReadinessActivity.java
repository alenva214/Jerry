package com.jerry.pet;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Read-only diagnostics; opening this page does not run tools or contact a provider. */
public final class AgentReadinessActivity extends Activity implements ProfileScope.Owner {
    private CompanionLook look;
    private ChatPalette palette;
    private LinearLayout body;
    private TextView snapshot,probeResult,exampleTitle,exampleQuery,exampleHint;
    private java.util.concurrent.atomic.AtomicBoolean activeProbe;
    static Intent launch(Context c){
        return new Intent(c,AgentReadinessActivity.class).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value);
    }
    @Override public CompanionLook profile(){return look;}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);look=ProfileScope.from(this,getIntent());palette=ChatPalette.of(this);
        getWindow().setStatusBarColor(palette.canvas);getWindow().setNavigationBarColor(palette.canvas);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(palette.canvas);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(18),dp(14),dp(18),dp(18));
        scroll.addView(body);setContentView(scroll);
        button("‹ Back",this::finish);
        label(look.nameForUser()+" agent readiness",24,palette.accent);
        label("Opening this screen runs no actions or cloud requests.",14,palette.muted);
        snapshot=label("",15,palette.text);
        button("Refresh local status",this::refresh);
        label("v12 Android integration probe",20,palette.accent);
        label("Uses local Gemma and one read-only battery tool. No cloud requests or changes to your phone.",14,palette.muted);
        button("Test the local agent with battery status",this::probe);
        probeResult=label("",14,palette.muted);
        android.widget.Switch useAgent=new android.widget.Switch(this);
        useAgent.setText("Enable v12 chat preview");
        useAgent.setTextColor(palette.text);
        useAgent.setChecked(AgentAndroidChat.enabled(this));
        useAgent.setOnCheckedChangeListener((control,allowed)->{AgentAndroidChat.setEnabled(this,allowed);refresh();});
        body.addView(useAgent);
        label("Applies to this profile’s voice, mini and full chat. Timers and screenshots require review; screenshots need an active floating chat. Image questions stay local and can’t invoke phone or cloud tools. Turn off to return to the regular assistant.",14,palette.muted);
        button("Configure web search (SearXNG)",this::configureSearch);
        exampleTitle=label("",20,palette.accent);
        exampleQuery=label("",15,palette.text);
        exampleHint=label("",14,palette.muted);
    }
    @Override protected void onResume(){super.onResume();refresh();}
    @Override protected void onStop(){if(activeProbe!=null)activeProbe.set(false);super.onStop();}
    private void probe(){
        if(activeProbe!=null&&activeProbe.get())return;
        final java.util.concurrent.atomic.AtomicBoolean probeLive=new java.util.concurrent.atomic.AtomicBoolean(true);
        activeProbe=probeLive;
        probeResult.setText("Testing local Gemma…");
        Context scope=ProfileScope.pin(this);
        new Thread(()->{
            String answer;
            try{answer=AgentAndroidProbe.run(scope,probeLive::get);}
            catch(java.io.IOException unavailable){answer=unavailable.getMessage();}
            final String result=answer;
            runOnUiThread(()->{
                if(!probeLive.getAndSet(false)||isFinishing()||isDestroyed())return;
                probeResult.setText(result);
            });
        },"Friday ADK probe").start();
    }
    private void configureSearch(){
        android.widget.EditText input=new android.widget.EditText(this);
        input.setSingleLine(true);input.setHint("https://search.example.org");
        input.setText(ProfileScope.prefs(this).getString(SearxPreview.ORIGIN,""));
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setTitle("Use your own SearXNG server")
            .setMessage("Enter an HTTPS origin with JSON search enabled. Leave blank to disable. The app asks before sending each query.")
            .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String text=input.getText().toString().trim();
            String origin=SearxPreview.origin(text);
            if(!text.isEmpty()&&origin==null){input.setError("Enter an HTTPS hostname with no path, port or credentials.");return;}
            if(origin==null)ProfileScope.prefs(this).edit().remove(SearxPreview.ORIGIN).apply();
            else ProfileScope.prefs(this).edit().putString(SearxPreview.ORIGIN,origin).apply();
            dialog.dismiss();refresh();
        }));
        dialog.show();
    }
    private void refresh(){
        boolean preview=AgentAndroidChat.enabled(this);
        exampleTitle.setText(preview?"Try one reviewed action":"Try a reviewed workflow");
        exampleQuery.setText(preview?"Start a 2-minute assistant timer.":"Show my checklist, set a 2-minute timer, then open Wi-Fi settings.");
        exampleHint.setText(preview
            ?"The preview asks before starting a timer. It doesn’t yet run multi-action plans or open Settings from a chat request."
            :"Review the proposed steps first, then check the outcome in Task activity.");
        snapshot.setText("Gemma model: "+(GemmaModel.installed(this)?"imported (not tested here)":"not imported")+
            "\nFloating tools: "+(Settings.canDrawOverlays(this)?"overlay allowed":"overlay not allowed")+
            "\nOpenRouter key: "+(CloudKeyVault.has(this)?"saved (connection not tested here)":"not set")+
            "\nAutomatic cloud advice: "+(ProfileScope.prefs(this).getBoolean(CloudKeyVault.AUTOMATIC,false)?"enabled for eligible text":"off")+
            "\nSearXNG: "+(ProfileScope.prefs(this).contains(SearxPreview.ORIGIN)?"configured (not tested here)":"off")+
            "\nLast text model route: "+CompanionConsultation.lastRoute(this)+
            (preview
                ?"\nPreview tools: battery, checklist, date and time, media volume, calculator, active assistant timers, reviewed timers, volume changes, Wi-Fi and Bluetooth Settings handoffs, volume-then-timer workflow, and screenshot in an active floating chat. Optional web or cloud tools depend on setup."
                :"\nRegular workflow actions: checklist, assistant timer, media volume, and opening Wi-Fi, Bluetooth or Display settings."));
    }
    private TextView label(String text,int size,int color){
        TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);
        v.setPadding(0,dp(7),0,dp(7));body.addView(v);return v;
    }
    private void button(String text,Runnable action){
        Button b=new Button(this);b.setText(text);b.setTextColor(palette.text);b.setAllCaps(false);
        b.setMinHeight(dp(48));b.setOnClickListener(v->action.run());body.addView(b);
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
