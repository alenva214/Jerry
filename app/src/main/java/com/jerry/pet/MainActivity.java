package com.jerry.pet;
import android.app.*;import android.os.*;import android.content.*;import android.net.Uri;import android.provider.Settings;import android.widget.*;import android.view.*;import android.graphics.*;import android.graphics.drawable.*;
import com.jerry.pet.JerryMotion.Pose;
public class MainActivity extends androidx.appcompat.app.AppCompatActivity {
 final int ink=0xff09121c, surface=0xff12232f, gold=0xffffb66e, white=0xffeef6f8, muted=0xffb4c4cb; LinearLayout root; TextView status, checklistReadout,timerReadout,gemmaStatus;
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return t;}
 void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 LinearLayout card(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),dp(20),dp(20),dp(20));l.setBackground(bg(surface,24));root.addView(l,new LinearLayout.LayoutParams(-1,-2));space(root,14);return l;}
 void action(LinearLayout l,String name,boolean primary,Runnable run){com.google.android.material.button.MaterialButton b=new com.google.android.material.button.MaterialButton(this);b.setText(name);b.setAllCaps(false);b.setTextSize(15);b.setCornerRadius(dp(18));b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary?gold:0xff34323d));b.setTextColor(primary?ink:white);b.setOnClickListener(v->run.run());l.addView(b,new LinearLayout.LayoutParams(-1,dp(54)));}
 public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(ink);getWindow().setNavigationBarColor(ink);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(ink);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(22),dp(22),dp(22),dp(28));scroll.addView(root);
 LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.setBackgroundColor(ink);
 shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 shell.addView(new SectionNav(this,false,()->{},()->startActivity(ChatActivity.launch(this))));
 setContentView(shell);
 root.addView(label("J A R V I S   /   O F F L I N E   A I",11,gold,true));space(root,12);root.addView(label("JARVIS AI",36,white,true));space(root,8);root.addView(label("Tap for mini chat or hold to talk. Double-tap to lock and tap to stop. Drag the core to move it.",15,muted,false));space(root,24);
 LinearLayout hero=card();hero.addView(label("●  OFFLINE  /  VOICE + CHAT",12,gold,true));space(hero,12);
 Portrait preview=new Portrait();
 GradientDrawable backdrop=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff1e222a,0xff14202b,0xff163138});
 backdrop.setCornerRadius(dp(23));preview.setBackground(backdrop);
 hero.addView(preview,new LinearLayout.LayoutParams(-1,dp(180)));status=label("",14,muted,false);hero.addView(status);space(hero,12);
 action(hero,"Wake JARVIS now",true,this::showJerry);
 action(hero,"Add Wake JARVIS tile",false,this::addWakeTile);
 action(hero,"Dismiss JARVIS",false,()->{stopService(new Intent(this,PetService.class));status.setText("Tucked away");});
 LinearLayout setup=card();
 setup.addView(label("Voice settings",22,white,true));space(setup,8);
 setup.addView(label("Tap once to open the adjustable mini chat. Drag its title to move and its bottom handle to resize. Hold JARVIS to record; let go to finish. Double-tap to lock, then tap once to finish. The microphone is off in idle mode. Clips are capped at 28 seconds.",13,muted,false));space(setup,12);
 action(setup,"Floating display permission",false,this::overlay);
 action(setup,"Choose screenshot or image",false,()->{
  try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),92);}
  catch(ActivityNotFoundException e){Toast.makeText(this,"No image picker is available.",Toast.LENGTH_SHORT).show();}
 });
 action(setup,"Drop a screenshot or photo",false,()->startActivity(SharedImageActivity.launchDrop(this)));
 setup.addView(label("Use Share → Jarvis from your screenshot preview or gallery. For drag and drop, open the drop screen beside a compatible app in split screen. Or tap the core once then hold the second tap to capture.",13,muted,false));space(setup,8);
 action(setup,"Clear selected image",false,()->{ImageHold.clear();Toast.makeText(this,"Selected image cleared.",Toast.LENGTH_SHORT).show();});
 action(setup,"Set up the British male voice",false,()->{
  if(VoiceEngineChoice.installed(this,VoiceEngineChoice.SHERPA)){
   VoiceEngineChoice.save(this,VoiceEngineChoice.SHERPA);
   if(PetService.active!=null)PetService.active.reloadVoiceEngine();
   Toast.makeText(this,"Next-gen Kaldi selected for Jarvis.",Toast.LENGTH_LONG).show();
   return;
  }
  new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("British male voice")
   .setMessage("This opens the official sherpa-onnx download for the free Northern English Male engine. After you install it, come back and tap Set up the British male voice again to select Next-gen Kaldi. This does not change the phone’s default TTS engine.")
   .setPositiveButton("Open official download",(d,w)->{
    try{startActivity(new Intent(Intent.ACTION_VIEW,VoiceEngineChoice.downloadLink()));}
    catch(ActivityNotFoundException e){Toast.makeText(this,"No browser is available.",Toast.LENGTH_SHORT).show();}
   }).setNegativeButton("Cancel",null).show();
 });
 action(setup,"Choose spoken reply engine",false,this::chooseEngine);
 action(setup,"Preview and choose an offline voice",false,this::chooseVoice);
 action(setup,"Android voice settings",false,()->{
  try{startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(ActivityNotFoundException e){
   Toast.makeText(this,"Open Android Settings and search Text-to-speech.",Toast.LENGTH_LONG).show();}
 });
 LinearLayout device=card();device.addView(label("Phone controls",22,white,true));
 device.addView(label("Type or say “Call [name]” for Android’s dialer, or “Tap at 300 500” to review one tap in your approved app.",13,muted,false));space(device,8);
 action(device,"Exact-point tap setup",false,()->startActivity(PointTapSetupActivity.launch(this)));
 LinearLayout model=card();
 model.addView(label("Gemma 4 E2B",22,white,true));space(model,6);
 gemmaStatus=label("",14,gold,true);model.addView(gemmaStatus);refreshGemma();
 model.addView(label("One 2.59 GB Gemma model for voice commands, typed chat, and selected screenshots. Use Wi-Fi to download it. Import needs another 2.8 GB free while the download is still on your phone.",13,muted,false));space(model,8);
 action(model,"Download Gemma model",false,()->{
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(GemmaModel.URL)));}
  catch(ActivityNotFoundException e){Toast.makeText(this,"No browser found. Use the download link in the README.",Toast.LENGTH_LONG).show();}
 });
 action(model,"Import Gemma (.litertlm)",true,()->{
  if(GemmaModel.importing.get()){Toast.makeText(this,"A Gemma import is already running.",Toast.LENGTH_SHORT).show();return;}
  try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),93);}
  catch(ActivityNotFoundException e){Toast.makeText(this,"No file picker was found.",Toast.LENGTH_SHORT).show();}
 });
 LinearLayout look=card();look.addView(label("Appearance",22,white,true));
 look.addView(label("These settings apply to the floating core. The reply cloud stays readable.",13,muted,false));space(look,8);
 slider(look,"Opacity","pet_opacity",25,100,88,preview);
 slider(look,"Size","size",0,100,45,preview);
 toggle(look,"Cloud captions","cloud_captions",true,preview);
 toggle(look,"Reduce motion","reduced_motion",false,preview);
 LinearLayout sleep=card();sleep.addView(label("Auto-sleep",22,white,true));space(sleep,5);
 sleep.addView(label("How long Jarvis stays on screen after your last interaction. Recording, capturing, and replies don’t count as idle.",13,muted,false));space(sleep,8);
 idleSlider(sleep);
 LinearLayout skills=card();skills.addView(label("Try saying",22,white,true));space(skills,8);
 skills.addView(label("“Start a focus timer”  ·  “How much battery do I have?”\n“Please add milk to my checklist”  ·  “Please check off milk”",14,muted,false));
 space(skills,12);skills.addView(label("Your checklist",16,gold,true));
 checklistReadout=label("",14,white,false);skills.addView(checklistReadout);
 LinearLayout timers=card();timers.addView(label("Timers and reminders",22,white,true));
 timers.addView(label("“Set a pasta timer for five minutes.”\n“Remind me in ten minutes to check the oven.”",13,muted,false));space(timers,9);
 timerReadout=label("",14,white,false);timers.addView(timerReadout);
 LinearLayout handoff=card();handoff.addView(label("Dot handoff",22,white,true));space(handoff,5);
 handoff.addView(label("Dictate a task, review it here, then paste and send it in your own ChatGPT Dot.",13,muted,false));
 action(handoff,"Open Dot handoff",false,()->startActivity(new Intent(this,DotHandoffActivity.class)));
 addJournalCard();
 addExpressionGallery();
 root.addView(label("JARVIS doesn’t listen in idle mode. Tap to type or hold to talk.",12,muted,false));}
 final Handler settingsUi=new Handler(Looper.getMainLooper());
 final Runnable updateStatus=new Runnable(){
  public void run(){
   if(status!=null)status.setText(PetService.status);
   if(checklistReadout!=null){
    StringBuilder items=new StringBuilder();
    try{
     org.json.JSONArray checklist=new org.json.JSONArray(getSharedPreferences("pet",0).getString("checklist","[]"));
     for(int i=0;i<checklist.length()&&i<25;i++){if(i>0)items.append('\n');items.append("•  ").append(checklist.optString(i));}
    }catch(org.json.JSONException ignored){}
    String text=items.length()==0?"Nothing on your list yet.":items.toString();
    if(!text.contentEquals(checklistReadout.getText()))checklistReadout.setText(text);
   }
   if(timerReadout!=null){
    StringBuilder timers=new StringBuilder();long now=SystemClock.elapsedRealtime();
    for(TimerBook.Entry e:TimerBell.read(MainActivity.this)){
     if(e.due<=now)continue;
     if(timers.length()>0)timers.append('\n');
     timers.append(e.title).append("  ·  ").append(TimerBook.remaining(e.due-now));
    }
    String line=timers.length()==0?"No active timers.":timers.toString();
    if(!line.contentEquals(timerReadout.getText()))timerReadout.setText(line);
   }
   refreshGemma();settingsUi.postDelayed(this,850);
  }
 };
 @Override protected void onResume(){super.onResume();refreshGemma();settingsUi.removeCallbacks(updateStatus);settingsUi.post(updateStatus);}
 @Override protected void onPause(){settingsUi.removeCallbacks(updateStatus);super.onPause();}
 void addJournalCard(){
  LinearLayout journal=card();
  journal.addView(label("Voice journal",22,white,true));space(journal,5);
  journal.addView(label("“Take a note: pick up the printed report.” To find it, say “Find my notes about report.”",13,muted,false));
  action(journal,"View saved notes",false,this::showNotes);
 }
 void showNotes(){
  java.util.List<VoiceJournal.Note> notes=JournalStore.read(this);
  if(notes.isEmpty()){new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Voice journal").setMessage("No saved notes yet. Hold JARVIS and say Take a note.").setPositiveButton("Close",null).show();return;}
  String[] choices=new String[notes.size()];
  for(int i=0;i<notes.size();i++)choices[i]=VoiceJournal.cap(notes.get(i).text,90);
  new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Saved notes").setItems(choices,(d,which)->{
   VoiceJournal.Note entry=notes.get(which);
   new androidx.appcompat.app.AlertDialog.Builder(this).setTitle(entry.saved==0?"Saved note":java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(entry.saved)))
     .setMessage(entry.text).setPositiveButton("Close",null).setNeutralButton("Delete…",(x,y)->
        new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Delete this note?").setNegativeButton("Keep",null)
          .setPositiveButton("Delete",(a,b)->{
            if(!JournalStore.remove(this,entry))Toast.makeText(this,"Couldn’t delete that note.",Toast.LENGTH_SHORT).show();
          }).show()).show();
  }).setNegativeButton("Close",null).show();
 }
 void idleSlider(LinearLayout box){
  SharedPreferences prefs=getSharedPreferences("pet",0);
  int seconds=IdleTimeout.clamp(prefs.getInt(IdleTimeout.KEY,IdleTimeout.DEFAULT));
  TextView summary=label(seconds+" seconds",15,gold,true);box.addView(summary);
  SeekBar seek=new SeekBar(this);seek.setMax(IdleTimeout.MAX-IdleTimeout.MIN);
  seek.setProgress(seconds-IdleTimeout.MIN);seek.setKeyProgressIncrement(1);seek.setContentDescription("Jarvis auto-sleep timeout, 5 to 60 seconds");
  box.addView(seek,new LinearLayout.LayoutParams(-1,dp(48)));
  seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   @Override public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
    int value=IdleTimeout.MIN+progress;summary.setText(value+" seconds");
    if(android.os.Build.VERSION.SDK_INT>=30)bar.setStateDescription(value+" seconds");
    if(fromUser)prefs.edit().putInt(IdleTimeout.KEY,value).apply();
   }
   @Override public void onStartTrackingTouch(SeekBar bar){}
   @Override public void onStopTrackingTouch(SeekBar bar){}
  });
  if(android.os.Build.VERSION.SDK_INT>=30)seek.setStateDescription(seconds+" seconds");
 }
 void slider(LinearLayout box,String title,String key,int min,int max,int def,Portrait preview){
  SharedPreferences prefs=getSharedPreferences("pet",0);
  int initial=Math.max(min,Math.min(max,prefs.getInt(key,def)));
  TextView value=label(title+"  ·  "+initial+"%",14,white,true);box.addView(value);
  com.google.android.material.slider.Slider slider=new com.google.android.material.slider.Slider(this);
  slider.setContentDescription(title);slider.setValueFrom(min);slider.setValueTo(max);slider.setStepSize(1);slider.setValue(initial);
  slider.setThumbTintList(android.content.res.ColorStateList.valueOf(gold));
  slider.setTrackActiveTintList(android.content.res.ColorStateList.valueOf(0xff8ad9c2));
  box.addView(slider);
  slider.addOnChangeListener((control,amount,user)->{
   value.setText(title+"  ·  "+(int)amount+"%");
   prefs.edit().putInt(key,(int)amount).apply();preview.invalidate();
  });
 }
 void toggle(LinearLayout box,String label,String key,boolean initial,Portrait preview){
  SharedPreferences prefs=getSharedPreferences("pet",0);
  com.google.android.material.materialswitch.MaterialSwitch v=new com.google.android.material.materialswitch.MaterialSwitch(this);
  v.setText(label);v.setTextColor(white);v.setChecked(prefs.getBoolean(key,initial));box.addView(v);
  v.setOnCheckedChangeListener((button,checked)->{prefs.edit().putBoolean(key,checked).apply();preview.invalidate();});
 }
 void addWakeTile(){
  if(Build.VERSION.SDK_INT>=33){
   try{
    getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,WakeJerryTile.class),
      "Wake JARVIS",Icon.createWithResource(this,R.drawable.ic_wake_jarvis),getMainExecutor(),result->{
       if(result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)
        Toast.makeText(this,"Wake JARVIS is already in Quick Settings.",Toast.LENGTH_SHORT).show();
       else if(result!=StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED)
        showTileHint();
      });
    return;
   }catch(RuntimeException ignored){}
  }
  showTileHint();
 }
 void showTileHint(){
  Toast.makeText(this,"Swipe down, tap Edit, and drag Wake JARVIS into Quick Settings.",Toast.LENGTH_LONG).show();
 }
 void showJerry(){
  if(!Settings.canDrawOverlays(this)){overlay();return;}
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},22);return;
  }
  if(!getSystemService(NotificationManager.class).areNotificationsEnabled()){
   Toast.makeText(this,"Turn on JARVIS notifications to see the pause control.",Toast.LENGTH_LONG).show();return;
  }
  try{
   startActivity(WakeJerryActivity.launch(this));
  }catch(RuntimeException e){Toast.makeText(this,"Couldn’t start listening.",Toast.LENGTH_LONG).show();}
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
  super.onRequestPermissionsResult(request,permissions,results);
  if(request==22&&results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED){
   getWindow().getDecorView().postDelayed(this::showJerry,200);
  }
 }
 private android.speech.tts.TextToSpeech demoVoice;
 private void stopPreview(){
  if(demoVoice!=null){demoVoice.stop();demoVoice.shutdown();demoVoice=null;}
 }
 private void chooseEngine(){
  stopPreview();
  demoVoice=new android.speech.tts.TextToSpeech(this,code->settingsUi.post(()->{
   if(demoVoice==null||isFinishing()||isDestroyed())return;
   if(code!=android.speech.tts.TextToSpeech.SUCCESS){stopPreview();Toast.makeText(this,"Android couldn’t list speech engines.",Toast.LENGTH_LONG).show();return;}
   java.util.List<android.speech.tts.TextToSpeech.EngineInfo> engines=VoiceEngineChoice.installed(demoVoice);
   String selected=VoiceEngineChoice.selected(this);
   String[] labels=new String[engines.size()+1];labels[0]="Phone’s default engine";int previous=0;
   for(int i=0;i<engines.size();i++){
    android.speech.tts.TextToSpeech.EngineInfo item=engines.get(i);
    labels[i+1]=item.label==null?item.name:item.label;
    if(item.name.equals(selected))previous=i+1;
   }
   new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Voice engine for Jarvis")
     .setSingleChoiceItems(labels,previous,(dialog,index)->{
      VoiceEngineChoice.save(this,index==0?null:engines.get(index-1).name);
      if(PetService.active!=null)PetService.active.reloadVoiceEngine();
      dialog.dismiss();
      Toast.makeText(this,"Voice engine saved for Jarvis.",Toast.LENGTH_SHORT).show();
     }).setNegativeButton("Cancel",null).setOnDismissListener(d->stopPreview()).show();
  }));
 }
 private void chooseVoice(){
  stopPreview();
  demoVoice=new android.speech.tts.TextToSpeech(this,code->settingsUi.post(()->{
   if(demoVoice==null||isFinishing()||isDestroyed())return;
   if(code!=android.speech.tts.TextToSpeech.SUCCESS){stopPreview();Toast.makeText(this,"Android’s offline voices are unavailable.",Toast.LENGTH_LONG).show();return;}
   java.util.List<android.speech.tts.Voice> items=DeviceVoice.available(demoVoice);
   if(items.isEmpty()){stopPreview();Toast.makeText(this,"Download an offline voice in Android voice settings first.",Toast.LENGTH_LONG).show();return;}
   int count=Math.min(60,items.size());
   CharSequence[] labels=new CharSequence[count];String saved=getSharedPreferences("pet",0).getString(DeviceVoice.KEY,"");
   int[] selected={0};
   for(int i=0;i<count;i++){
    android.speech.tts.Voice v=items.get(i);
    labels[i]=v.getLocale().getDisplayName()+"  ·  "+v.getName();
    if(v.getName().equals(saved))selected[0]=i;
   }
   new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("Choose an offline voice")
    .setSingleChoiceItems(labels,selected[0],(d,index)->{
     selected[0]=index;
     if(demoVoice!=null&&DeviceVoice.prepare(demoVoice,items.get(index)))
      demoVoice.speak("JARVIS online. Systems ready.",android.speech.tts.TextToSpeech.QUEUE_FLUSH,null,"voice-preview");
    }).setPositiveButton("Use this voice",(d,w)->{
     getSharedPreferences("pet",0).edit().putString(DeviceVoice.KEY,items.get(selected[0]).getName()).apply();
     if(PetService.active!=null)PetService.active.refreshVoice();
    }).setNegativeButton("Cancel",null).setOnDismissListener(d->stopPreview()).show();
  }),VoiceEngineChoice.selected(this));
 }
 @Override protected void onDestroy(){stopPreview();super.onDestroy();}
 private void refreshGemma(){
  if(gemmaStatus==null)return;
  if(GemmaModel.importing.get())gemmaStatus.setText("Verifying and importing… keep JARVIS open");
  else gemmaStatus.setText(GemmaModel.installed(this)?"Ready · Gemma handles speech, text, and images":"Not installed · import Gemma to use voice and chat");
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  android.net.Uri uri=data.getData();
  if(request==92){
   new Thread(()->{
    try{
      Bitmap bitmap=ImageHold.decode(this,uri);
      runOnUiThread(()->{ImageHold.supply(bitmap);Toast.makeText(this,"Image ready. Hold JARVIS and say Describe this image.",Toast.LENGTH_LONG).show();});
    }catch(Exception|OutOfMemoryError e){runOnUiThread(()->Toast.makeText(this,"Couldn’t open that image.",Toast.LENGTH_LONG).show());}
   },"JARVIS image selection").start();
   return;
  }
  if(request==93){
   if(!GemmaModel.importing.compareAndSet(false,true))return;
   refreshGemma();
   Context app=getApplicationContext();
   new Thread(()->{
    String resultText;
    try{GemmaModel.install(app,uri);resultText="Gemma is ready for voice commands, typed chat, and screenshots.";}
    catch(java.io.IOException e){
     String detail=e.getMessage();
     resultText=detail!=null&&(detail.startsWith("Free ")||detail.startsWith("Choose ")||detail.startsWith("That isn’t")||detail.startsWith("This file "))?detail:"Couldn’t import Gemma. Check free space and try again.";
    }catch(Exception e){resultText="Couldn’t verify the model.";}
    finally{GemmaModel.importing.set(false);}
    String message=resultText;
    runOnUiThread(()->{refreshGemma();Toast.makeText(app,message,Toast.LENGTH_LONG).show();});
   },"JARVIS Gemma import").start();
   return;
  }
 }
 void overlay(){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
  void addExpressionGallery(){
  LinearLayout gallery=card();
  gallery.addView(label("Core expressions",21,white,true));
  gallery.addView(label("Preview the core states. No model or microphone needed.",13,muted,false));
  space(gallery,10);
  Portrait stage=new Portrait();
  stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff342532,0xff1e262d}));
  ((GradientDrawable)stage.getBackground()).setCornerRadius(dp(18));
  gallery.addView(stage,new LinearLayout.LayoutParams(-1,dp(205)));
  TextView poseLabel=label("Idle",13,gold,true);poseLabel.setGravity(Gravity.CENTER);
  gallery.addView(poseLabel,new LinearLayout.LayoutParams(-1,dp(32)));
  HorizontalScrollView scroll=new HorizontalScrollView(this);
  scroll.setHorizontalScrollBarEnabled(false);
  LinearLayout actions=new LinearLayout(this);scroll.addView(actions);gallery.addView(scroll);
  java.util.ArrayList<TextView> choices=new java.util.ArrayList<>();
  Pose[] modes={Pose.IDLE,Pose.LISTEN,Pose.THINK,Pose.TALK,Pose.PROUD,Pose.WAVE,Pose.SURPRISE,Pose.CONCERN,Pose.LAUGH,Pose.CURIOUS,Pose.SLEEP,Pose.DRAG};
  String[] modeLabels={"Standby","Listening","Working","Speaking","Success","Greeting","Attention","Concern","Amused","Focus","Rest","Moving"};
  for(int i=0;i<modes.length;i++){
   Pose pose=modes[i];String modeLabel=modeLabels[i];
   TextView chip=label(modeLabel,13,white,true);
   chip.setGravity(Gravity.CENTER);chip.setPadding(dp(13),0,dp(13),0);
   chip.setFocusable(true);chip.setSelected(pose==Pose.IDLE);
   chip.setBackground(bg(pose==Pose.IDLE?0xff704f57:0xff34323d,15));
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-2,dp(46));
   params.rightMargin=dp(8);actions.addView(chip,params);choices.add(chip);
   chip.setOnClickListener(v->{
    for(TextView choice:choices){boolean selected=choice==chip;choice.setSelected(selected);
     choice.setBackground(bg(selected?0xff704f57:0xff34323d,15));}
    poseLabel.setText(modeLabel);stage.select(pose);
   });
  }
 }
 class Portrait extends View {
  JarvisCore art=new JarvisCore();
  Pose pose=Pose.IDLE;
  Portrait(){super(MainActivity.this);setContentDescription("JARVIS interface preview");}
  void select(Pose next){pose=next;art=new JarvisCore();setContentDescription("JARVIS: "+next.label);invalidate();}
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);
   long now=SystemClock.uptimeMillis();
   SharedPreferences prefs=getSharedPreferences("pet",0);
   boolean reduced=prefs.getBoolean("reduced_motion",false);
   if(getBackground()!=null&&pose==Pose.IDLE){
    int w=getWidth(),h=getHeight();
    float factor=.66f+prefs.getInt("size",45)*.0034f;
    int step=c.saveLayerAlpha(0,0,w,h,Math.max(64,Math.min(255,Math.round(prefs.getInt("pet_opacity",88)*2.55f))));
    c.scale(factor,factor,w/2f,h/2f);
    art.draw(c,w,h,now,pose,1,-1,reduced);c.restoreToCount(step);
   }else art.draw(c,getWidth(),getHeight(),now,pose,1,-1,reduced);
   if(isShown()&&getWindowVisibility()==View.VISIBLE){if(reduced)postInvalidateDelayed(100);else postInvalidateOnAnimation();}
  }
 }
}
