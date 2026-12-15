package com.jerry.pet;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** In-app counterpart to floating Tools. No capability is enabled simply by opening it. */
public final class ToolkitActivity extends Activity implements ProfileScope.Owner {
    private static final int SAVE_TEXT=83;
    private ChatPalette palette;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private AirGesturePanel gestures;
    private CompanionLook selected;
    @Override public CompanionLook profile(){return selected;}
    private LinearLayout root,group;
    private TextView status;
    private boolean foreground;
    private String pendingExport;
    static Intent launch(Context c){return new Intent(c,ToolkitActivity.class).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value);}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        selected=ProfileScope.from(this,getIntent());palette=ChatPalette.of(this);
        getWindow().setStatusBarColor(palette.canvas);getWindow().setNavigationBarColor(palette.canvas);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(palette.canvas);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(13),dp(18),dp(23));scroll.addView(root);
        setContentView(scroll);group=root;
        button("‹ Dashboard",this::finish);
        label(profile().nameForUser()+" toolbox",26);
        label("Choose a tool. Nothing starts until you tap.",14);
        section("Tasks and images");
        button("Open chat",()->startActivity(ChatActivity.launch(this)));
        button("Task queue",()->startActivity(BrainDumpActivity.launch(this)));
        button("Task activity",()->startActivity(WorkflowTimelineActivity.launch(this)));
        button("Agent readiness",()->startActivity(AgentReadinessActivity.launch(this)));
        button("Teach or run a routine",()->startActivity(RoutineActivity.launch(this,null)));
        button("Choose or share an image",()->startActivity(SharedImageActivity.launchDrop(this)));
        button("Take a photo and ask",()->startActivity(CameraAskActivity.launch(this)));
        section("Phone status");
        TextView readings=label(PhoneStatus.read(this),15);
        button("Refresh phone status",()->readings.setText(PhoneStatus.read(this)));
        button("App time",()->startActivity(LocalUsageActivity.launch(this)));
        button("Motion watch",()->startActivity(MotionWatchActivity.launch(this)));
        button("Android assistant shortcut",()->startActivity(new Intent(this,AssistantRoleActivity.class)));
        section("Air gestures");
        gestures=new AirGesturePanel(this,()->foreground,null);group.addView(gestures,new LinearLayout.LayoutParams(-1,-2));
        section("Translate offline");
        button("Speak and translate",()->startActivity(VoiceTranslateActivity.launch(this)));
        label("Gemma must be installed. Translation stays on this phone.",13);
        Spinner langs=new Spinner(this);
        ArrayAdapter<String> list=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,PocketTools.LANGUAGES);
        list.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);langs.setAdapter(list);group.addView(langs);
        EditText text=field("Text to translate",1000);
        TextView translation=label("",14);
        Button translate=button("Translate",()->{});
        translate.setOnClickListener(v->{
            String input=text.getText().toString().trim();
            if(input.isEmpty()){text.setError("Enter text to translate.");return;}
            if(!GemmaModel.installed(this)){translation.setText("Import Gemma 4 E2B in Dashboard first.");return;}
            final String request="Translate to "+langs.getSelectedItem()+": "+input;
            translate.setEnabled(false);translation.setText("Translating locally…");
            worker.execute(()->{
                String answer;
                try{answer=GemmaBrain.ask(ProfileScope.pin(this),request,"",null);}
                catch(Exception|LinkageError|OutOfMemoryError e){answer=null;}
                final String result=answer;
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing())return;
                    translation.setText(result==null||result.trim().isEmpty()?"Couldn’t translate that text.":result.trim());
                    translate.setEnabled(true);
                });
            });
        });
        section("Files and records");
        button("Open or copy a text document",()->startActivity(NativeDocumentActivity.launch(this)));
        button("Expense log",()->startActivity(ExpenseActivity.launch(this,profile().value)));
        button("Review pasted inbox text",()->startActivity(IntakeInboxActivity.launch(this,profile().value)));
        label("Save only the text you enter. Android asks where to put it.",13);
        EditText save=field("Text to export",12000);
        status=label("",14);
        button("Save text as a file",()->{
            String textValue=save.getText().toString();
            if(textValue.trim().isEmpty()){save.setError("Enter text to export.");return;}
            pendingExport=textValue;
            try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain")
                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Friday-note.txt"),SAVE_TEXT);}
            catch(RuntimeException unavailable){pendingExport=null;status.setText("Android’s save dialog is unavailable.");}
        });
        section("Optional online tools");
        button("Live information",()->startActivity(PublicInfoActivity.launch(this)));
        button("Home Assistant lights",()->startActivity(HomeLightActivity.launch(this)));
        section("Permissions");
        TextView permissions=label("",14);
        Runnable check=()->permissions.setText("Floating overlay: "+(Settings.canDrawOverlays(this)?"Allowed":"Off")+
            "\nMicrophone: "+(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED?"Allowed":"Off")+
            "\nGemma: "+(GemmaModel.installed(this)?"Installed":"Not installed"));
        check.run();
        button("Refresh permission status",check);
        button("Android app settings",()->{
            try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
            catch(RuntimeException ignored){permissions.setText("Open Friday’s app info in Android Settings.");}
        });
    }
    @Override protected void onResume(){super.onResume();foreground=true;}
    @Override protected void onPause(){foreground=false;if(gestures!=null)gestures.stop();super.onPause();}
    @Override protected void onDestroy(){pendingExport=null;worker.shutdownNow();super.onDestroy();}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=SAVE_TEXT)return;
        String text=pendingExport;pendingExport=null;
        Uri destination=data==null?null:data.getData();
        if(result!=RESULT_OK||destination==null||text==null||!"content".equals(destination.getScheme())){
            status.setText("No text was exported.");return;
        }
        worker.execute(()->{
            String message;
            try(OutputStream out=getContentResolver().openOutputStream(destination,"w")){
                if(out==null)throw new java.io.IOException();
                out.write(text.getBytes(StandardCharsets.UTF_8));message="Text file saved.";
            }catch(Exception e){message="Couldn’t save the text file.";}
            final String update=message;
            runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())status.setText(update);});
        });
    }
    private void section(String heading){
        group=new LinearLayout(this);group.setOrientation(LinearLayout.VERTICAL);group.setPadding(dp(14),dp(12),dp(14),dp(12));
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
        bg.setColor(palette.surface);bg.setStroke(dp(1),palette.border);bg.setCornerRadius(dp(18));group.setBackground(bg);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(12);root.addView(group,p);label(heading,20).setTextColor(palette.accent);
    }
    private TextView label(String value,int size){TextView n=new TextView(this);n.setTextSize(size);n.setTextColor(palette.text);n.setText(value);group.addView(n);return n;}
    private Button button(String name,Runnable run){Button b=new Button(this);b.setText(name);b.setTextColor(palette.text);b.setMinHeight(dp(48));b.setAllCaps(false);b.setOnClickListener(v->run.run());group.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;}
    private EditText field(String hint,int limit){
        EditText e=new EditText(this);e.setHint(hint);e.setTextColor(palette.text);e.setHintTextColor(palette.muted);e.setMinLines(2);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);e.setSaveEnabled(false);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});group.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
