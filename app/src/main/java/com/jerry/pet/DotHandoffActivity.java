package com.jerry.pet;

import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;

/** Nothing leaves Jerry until the owner explicitly copies it and sends it in ChatGPT. */
public final class DotHandoffActivity extends AppCompatActivity  implements ProfileScope.Owner {
    private CompanionLook look;
    @Override public CompanionLook profile(){return look==null?ProfileScope.selected(this):look;}

    private static final int BACK=0xff151419,PANEL=0xff25222d,MINT=0xff9ce2ce,WHITE=0xfffaf5ef,MUTED=0xffcfc3d3;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);look=ProfileScope.from(this,getIntent());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(BACK);getWindow().setNavigationBarColor(BACK);
        show();
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);setIntent(intent);show();
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private GradientDrawable panel(){
        GradientDrawable d=new GradientDrawable();d.setColor(PANEL);d.setCornerRadius(dp(22));return d;
    }
    private void gap(LinearLayout l,int height){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height)));}
    private MaterialButton button(LinearLayout l,String name,boolean primary,Runnable click){
        MaterialButton b=new MaterialButton(this);b.setText(name);b.setAllCaps(false);b.setCornerRadius(dp(18));
        b.setBackgroundTintList(ColorStateList.valueOf(primary?MINT:0xff373242));
        b.setTextColor(primary?BACK:WHITE);b.setOnClickListener(v->click.run());
        l.addView(b,new LinearLayout.LayoutParams(-1,dp(54)));return b;
    }
    private void show(){
        String draft=DotDraftStore.draft(this);
        boolean target=!DotDraftStore.dotId(this).isEmpty();
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BACK);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(25),dp(22),dp(28));
        scroll.addView(root);setContentView(scroll);
        root.addView(text("Friday  /  CHATGPT HANDOFF",12,MINT,true));gap(root,8);
        root.addView(text("Your task draft",29,WHITE,true));gap(root,6);
        root.addView(text("Nothing has been sent. Review the wording, then paste and send it in your Dot chat.",15,MUTED,false));
        gap(root,16);
        TextView preview=text(draft.isEmpty()?"No draft yet. Double-tap Friday and say “Ask my Dot to help me plan tomorrow.”":draft,17,WHITE,false);
        preview.setPadding(dp(17),dp(17),dp(17),dp(17));preview.setBackground(panel());
        preview.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);root.addView(preview);
        gap(root,12);
        button(root,target?"Copy task & open my Dot":"Copy task & open Dots",true,this::copyAndOpen).setEnabled(!draft.isEmpty());
        if(!draft.isEmpty())button(root,"Clear draft…",false,this::confirmClear);
        gap(root,14);
        root.addView(text("Destination",19,WHITE,true));gap(root,5);
        root.addView(text(target?"A direct ChatGPT Dot link is saved on this phone.":"Save a direct Dot link once. Without one, Friday opens the Dots page.",14,MUTED,false));
        button(root,target?"Replace Dot link from clipboard":"Use Dot link from clipboard",false,this::pasteTarget);
        if(target)button(root,"Forget saved Dot link",false,()->{
            if(DotDraftStore.saveTarget(this,""))show();else toast("Couldn’t clear the Dot link.");
        });
        button(root,"Back",false,this::finish);
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
    private void confirmClear(){
        new AlertDialog.Builder(this).setTitle("Clear this local draft?")
            .setMessage("This won’t change anything you’ve sent in ChatGPT.")
            .setNegativeButton("Keep",null)
            .setPositiveButton("Clear",(d,w)->{if(DotDraftStore.save(this,""))show();else toast("Couldn’t clear the draft.");}).show();
    }
    private void pasteTarget(){
        ClipboardManager clipboard=getSystemService(ClipboardManager.class);
        ClipData clip=clipboard==null?null:clipboard.getPrimaryClip();
        CharSequence value=clip!=null&&clip.getItemCount()==1?clip.getItemAt(0).getText():null;
        String id=value==null?null:DotHandoff.idFromLink(value.toString());
        if(id==null){toast("Copy your direct https://chatgpt.com/dots link first.");return;}
        if(id.equals(DotDraftStore.dotId(this))){toast("That Dot link is already saved.");return;}
        if(DotDraftStore.dotId(this).isEmpty())saveTarget(id);
        else new AlertDialog.Builder(this).setTitle("Change the destination?")
            .setMessage("Friday will use the new ChatGPT Dot link the next time you open a handoff.")
            .setNegativeButton("Keep current",null).setPositiveButton("Replace",(d,w)->saveTarget(id)).show();
    }
    private void saveTarget(String id){
        if(DotDraftStore.saveTarget(this,id)){toast("Dot link saved.");show();}
        else toast("Couldn’t save the Dot link.");
    }
    private void copyAndOpen(){
        String draft=DotDraftStore.draft(this);
        if(draft.trim().isEmpty()){show();return;}
        ClipboardManager clipboard=getSystemService(ClipboardManager.class);
        if(clipboard==null){toast("Clipboard isn’t available.");return;}
        try{
            ClipData clip=ClipData.newPlainText("Friday task draft",draft);
            PersistableBundle flags=new PersistableBundle();
            flags.putBoolean("android.content.extra.IS_SENSITIVE",true);
            clip.getDescription().setExtras(flags);
            clipboard.setPrimaryClip(clip);
        }catch(RuntimeException e){toast("Couldn’t copy the task. It’s still saved here.");return;}
        try{
            startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(DotHandoff.destination(DotDraftStore.dotId(this)))));
            toast("Copied. Paste and send in your Dot chat.");
        }catch(ActivityNotFoundException|SecurityException e){
            toast("Copied. Open your Dot in ChatGPT, paste, and send.");
        }
    }
}
