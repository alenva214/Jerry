package com.jerry.pet;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

public final class HomeLightActivity extends Activity {
    static Intent launch(Context c){return new Intent(c,HomeLightActivity.class);}
    private LinearLayout root;
    private boolean active,busy;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);
        root.setPadding(24,24,24,30);scroll.addView(root);setContentView(scroll);
        TextView title=new TextView(this);title.setTextSize(24);title.setText("Home Assistant lights");root.addView(title);
        TextView note=new TextView(this);note.setText("One light per request, with review. The HTTPS address and access token are not saved. No model can operate this screen.");root.addView(note);
        EditText server=field("https://your-home-assistant.example",350,17);
        EditText token=field("Home Assistant access token",2048,129);
        token.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        EditText device=field("light.living_room",66,1);
        EditText brightness=field("Brightness 0–100 (0 turns off)",3,2);
        TextView result=new TextView(this);root.addView(result);
        Button button=new Button(this);button.setText("Review light change");button.setAllCaps(false);root.addView(button);
        button.setOnClickListener(v->{
            if(busy||!active)return;
            String value=token.getText().toString().trim();
            if(!value.matches("[A-Za-z0-9._-]{16,2048}")){token.setError("Enter a valid Home Assistant token.");return;}
            HomeLightRequest request;int level;
            String entity=device.getText().toString().trim();
            try{level=Integer.parseInt(brightness.getText().toString().trim());request=HomeLightRequest.create(server.getText().toString(),entity,level);}
            catch(IllegalArgumentException bad){result.setText("Use an HTTPS address, light.entity_name, and brightness 0–100.");return;}
            new AlertDialog.Builder(this).setTitle("Review light change")
                .setMessage(request.endpoint.getHost()+"\n"+entity+" → "+(level==0?"Off":level+"% brightness"))
                .setNegativeButton("Cancel",null).setPositiveButton("Send request",(d,w)->{
                    if(busy||!active)return;
                    busy=true;button.setEnabled(false);token.setText("");result.setText("Sending request…");
                    new Thread(()->{
                        String report;
                        try{ToolTransport.Reply reply=ToolTransport.send(request.endpoint,value,request.body,96_000);
                            report=reply.ok()?"Home Assistant accepted the request. Check the light to confirm.":
                                "Home Assistant didn’t accept the request (HTTP "+reply.status+").";}
                        catch(Exception ex){report="Couldn’t confirm the request. Check the light before trying again.";}
                        String finalReport=report;
                        runOnUiThread(()->{if(!isDestroyed()){busy=false;button.setEnabled(true);result.setText(finalReport);}});
                    },"Friday light request").start();
                }).show();
        });
    }
    @Override protected void onResume(){super.onResume();active=true;}
    @Override protected void onPause(){active=false;super.onPause();}
    private EditText field(String hint,int max,int type){
        EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(type);e.setHint(hint);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.setSaveEnabled(false);e.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        root.addView(e);return e;
    }
}
