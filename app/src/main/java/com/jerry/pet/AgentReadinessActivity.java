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
    private TextView snapshot;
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
        label("No phone actions or cloud requests run from this screen.",14,palette.muted);
        snapshot=label("",15,palette.text);
        button("Refresh local status",this::refresh);
        label("Try a reviewed workflow",20,palette.accent);
        label("Show my checklist, set a 2-minute timer, then open Wi-Fi settings.",15,palette.text);
        label("A normal message can propose this plan but must ask before running it. Check each result in Task activity. A Settings launch request is not proof the panel appeared.",14,palette.muted);
    }
    @Override protected void onResume(){super.onResume();refresh();}
    private void refresh(){
        snapshot.setText("Gemma model: "+(GemmaModel.installed(this)?"imported (not tested here)":"not imported")+
            "\nFloating tools: "+(Settings.canDrawOverlays(this)?"overlay allowed":"overlay not allowed")+
            "\nOpenRouter key: "+(CloudKeyVault.has(this)?"saved (connection not tested here)":"not set")+
            "\nAutomatic cloud advice: "+(ProfileScope.prefs(this).getBoolean(CloudKeyVault.AUTOMATIC,false)?"enabled for eligible text":"off")+
            "\nLast text model route: "+CompanionConsultation.lastRoute(this)+
            "\nSupported workflow actions: checklist, assistant timer, media volume, and opening Wi-Fi, Bluetooth or Display settings.");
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
