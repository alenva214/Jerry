package com.jerry.pet;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Visible, rootless assistant role setup; never reads screen context or activates a microphone. */
public final class AssistantRoleActivity extends Activity {
    private static final int ROLE_REQUEST=74;
    private ChatPalette palette;
    private LinearLayout body;
    private TextView status;
    private Button choose;

    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);palette=ChatPalette.of(this);
        getWindow().setStatusBarColor(palette.canvas);getWindow().setNavigationBarColor(palette.canvas);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(palette.canvas);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(18*getResources().getDisplayMetrics().density);
        body.setPadding(pad,pad,pad,pad);scroll.addView(body);setContentView(scroll);
        button("‹ Back",this::finish);
        label("Android assistant shortcut",24);
        label("Set Friday as your Android digital assistant to summon the floating companion using your phone’s supported assistant gesture or button. Voice wake is separate.",15);
        status=label("",15);
        choose=button("Choose Friday in Android",this::requestRole);
        button("Open Android default apps",this::defaultApps);
        label("You can switch back in Android’s default-app settings. The Wake Friday Quick Settings tile is an alternative.",13);
    }
    @Override protected void onResume(){super.onResume();refresh();}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==ROLE_REQUEST)refresh();
    }
    private void refresh(){
        boolean selected=AssistWakeActivity.selected(this);
        boolean available=AssistWakeActivity.eligible(this);
        choose.setEnabled(!selected);
        status.setText((selected?"Friday is selected in Android.":available?"Friday is not selected yet.":"Android does not expose the assistant role chooser on this phone.")+
            (Settings.canDrawOverlays(this)?"\nFloating overlay: allowed.":"\nFloating overlay: off. Enable it in Friday before summoning."));
    }
    private void requestRole(){
        if(Build.VERSION.SDK_INT>=29&&AssistWakeActivity.eligible(this)){
            try{
                RoleManager roles=getSystemService(RoleManager.class);
                if(roles!=null){
                    startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT),ROLE_REQUEST);
                    return;
                }
            }catch(RuntimeException unavailable){/* Fall back on OEMs without a working Android chooser. */}
        }
        defaultApps();
    }
    private void defaultApps(){
        try{startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));}
        catch(RuntimeException unavailable){
            try{startActivity(new Intent(Settings.ACTION_SETTINGS));}
            catch(RuntimeException ignored){status.setText("Open Android Settings → Apps → Default apps → Digital assistant app.");}
        }
    }
    private TextView label(String text,int size){
        TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(size>=24?palette.accent:palette.text);
        int gap=Math.round(10*getResources().getDisplayMetrics().density);
        v.setPadding(0,gap,0,gap);body.addView(v);return v;
    }
    private Button button(String text,Runnable action){
        Button v=new Button(this);v.setText(text);v.setAllCaps(false);v.setMinHeight(Math.round(48*getResources().getDisplayMetrics().density));
        v.setOnClickListener(view->action.run());body.addView(v,new LinearLayout.LayoutParams(-1,-2));return v;
    }
}
