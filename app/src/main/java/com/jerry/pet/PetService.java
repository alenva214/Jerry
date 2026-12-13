package com.jerry.pet;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import com.jerry.pet.JerryMotion.Pose;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PetService extends Service {
 static volatile String apiKey = "";
 String history = "", historyRoute = "", bubbleRoute = "", draft = "", lastReply = "";
 SpeechRecognizer recognizer;
 LinearLayout panel;
 TextView reply;
 EditText question;
 Bitmap screenshot;
 byte[] audio;
 boolean busy, dragging, stopped, listening, choosingAttachment;
 TextToSpeech voice;
 boolean voiceReady, talking;
 long reactionUntil, tapCount, mouthAt, speechCount;
 Pose reaction;
 float voiceMouth = -1;
 String activeUtterance="", spokenLine="";
 void react(Pose pose,long ms){reaction=pose;reactionUntil=SystemClock.uptimeMillis()+ms;}
 WindowManager wm;
 WindowManager.LayoutParams lp, bubbleParams;
 Mouse pet;
 final Handler h = new Handler(Looper.getMainLooper());
 final ExecutorService worker = Executors.newSingleThreadExecutor();
 OneShotScreen capture;
 int dir=1;
 long lastTouch=0;
 float downX,downY;
 int startX,startY;
 SharedPreferences prefs;

 public IBinder onBind(Intent i){return null;}
 static String key(Context context) {
  String stored = apiKey;
  if (!stored.isEmpty()) return stored;
  return context.getSharedPreferences("pet", 0).getBoolean("use_local", false) ? "local" : "";
 }
 static void setBrain(Context context, String key) {
  apiKey = "local".equals(key) ? "" : key;
  context.getSharedPreferences("pet", 0).edit().putBoolean("use_local", "local".equals(key)).apply();
 }
 private void foreground(boolean recordingScreen) {
  NotificationManager nm = getSystemService(NotificationManager.class);
  nm.createNotificationChannel(new NotificationChannel("pet","Jerry",NotificationManager.IMPORTANCE_LOW));
  PendingIntent stop = PendingIntent.getService(this,1,new Intent(this,PetService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
  Notification n = new Notification.Builder(this,"pet")
   .setSmallIcon(android.R.drawable.ic_menu_myplaces)
   .setContentIntent(PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE))
   .setContentTitle(recordingScreen ? "Jerry is taking one screenshot" : "Jerry is on screen")
   .setContentText(recordingScreen ? "Capture stops after one frame" : "Tap Stop to hide your pet")
   .addAction(new Notification.Action.Builder(null,"Stop",stop).build()).build();
  if (Build.VERSION.SDK_INT >= 34) startForeground(1,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
   | (recordingScreen ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION : 0));
  else if (recordingScreen && Build.VERSION.SDK_INT >= 29) startForeground(1,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
  else if (Build.VERSION.SDK_INT >= 29) startForeground(1,n,0);
  else startForeground(1,n);
 }
 @Override public int onStartCommand(Intent i,int flags,int id) {
  String action=i==null?null:i.getAction();
  if ("stop".equals(action)) {stopSelf();return START_NOT_STICKY;}
  if (action!=null) {
   if (pet==null) {stopSelf();return START_NOT_STICKY;}
   if ("capture".equals(action)) {
    Intent token = Build.VERSION.SDK_INT>=33 ? i.getParcelableExtra("consent",Intent.class) : i.getParcelableExtra("consent");
    captureScreen(token);
   } else if ("attach".equals(action) && i.getData()!=null) {
    android.net.Uri uri=i.getData();
    showBubble("Opening audio…");
    worker.execute(()->{
     try(InputStream in=getContentResolver().openInputStream(uri)) {
      byte[] clip=AudioClip.read(in);
      h.post(()->{ if(stopped)return; audio=clip;screenshot=null;showBubble("Audio ready to review and send."); });
     } catch(Exception e){h.post(()->{if(!stopped)showBubble(e.getMessage());});}
    });
   } else if ("attachment-cancel".equals(action)) showBubble("Nothing attached.");
   return START_NOT_STICKY;
  }
  if(pet!=null) return START_NOT_STICKY;
  if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
  foreground(false);
  prefs=getSharedPreferences("pet",0);
  wm=getSystemService(WindowManager.class);
  pet=new Mouse();
  int size=size();
  lp=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
  lp.gravity=Gravity.TOP|Gravity.LEFT;lp.x=20;lp.y=250;
  try{wm.addView(pet,lp);}catch(RuntimeException e){pet=null;stopSelf();return START_NOT_STICKY;}
  pet.setOnTouchListener((v,e)->{
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     dragging=true;downX=e.getRawX();downY=e.getRawY();startX=lp.x;startY=lp.y;return true;
    case MotionEvent.ACTION_MOVE:
     if (Math.hypot(e.getRawX()-downX,e.getRawY()-downY)>dp(7)) {
      lp.x=startX+(int)(e.getRawX()-downX);lp.y=startY+(int)(e.getRawY()-downY);
      clamp();wm.updateViewLayout(pet,lp);positionBubble();
     } return true;
    case MotionEvent.ACTION_UP:
    case MotionEvent.ACTION_CANCEL:
     dragging=false;lastTouch=SystemClock.uptimeMillis();
     if(e.getActionMasked()==MotionEvent.ACTION_UP&&Math.hypot(e.getRawX()-downX,e.getRawY()-downY)<dp(7)){
      prefs.edit().putInt("happiness",Math.min(100,prefs.getInt("happiness",50)+10)).apply();
      react(JerryMotion.tap(tapCount++),1250);
      if (!choosingAttachment && capture==null) {if(panel==null) showBubble(null);else closeBubble();}
     } return true;
    default:return true;
   }
  });
  pet.setContentDescription("Jerry. Tap to chat or drag to move.");
  h.post(tick);
  return START_NOT_STICKY;
 }
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 GradientDrawable shape(int color,int stroke,float a,float b,float c,float d){
  GradientDrawable g=new GradientDrawable();g.setColor(color);
  g.setCornerRadii(new float[]{dp(a),dp(a),dp(b),dp(b),dp(c),dp(c),dp(d),dp(d)});
  if(stroke!=0)g.setStroke(dp(1),stroke);
  return g;
 }
 TextView label(String text,int sp,int color){
  TextView t=new TextView(this);t.setText(text);t.setTextSize(sp);t.setTextColor(color);return t;
 }
 TextView action(String label,String description,Runnable run,boolean primary){
  TextView b=label(label,13,primary?0xff251b16:0xffffecdc);
  b.setContentDescription(description);b.setGravity(Gravity.CENTER);b.setPadding(dp(8),0,dp(8),0);
  b.setMinHeight(dp(44));b.setMinWidth(dp(44));b.setFocusable(true);
  b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),
   shape(primary?0xfff2b875:0x6649363f,0,16,16,16,16),null));
  b.setOnClickListener(v->run.run());return b;
 }
 void addAction(LinearLayout row,TextView b,int width){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(width==0?0:dp(width),dp(44),width==0?1:0);
  p.rightMargin=dp(4);row.addView(b,p);
 }
 void showBubble(String status){
  if(stopped || pet==null)return;
  choosingAttachment=false;
  closeBubble();
  panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
  panel.setPadding(dp(12),dp(8),dp(12),dp(10));
  panel.setBackground(shape(0xe1261e27,0x55ffca9e,22,22,22,5));
  LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
  TextView name=label("JERRY",11,0xfff2b875);name.setLetterSpacing(.15f);
  head.addView(name,new LinearLayout.LayoutParams(0,-2,1));
  TextView close=action("×","Close Jerry’s bubble",this::closeBubble,false);
  head.addView(close,new LinearLayout.LayoutParams(dp(44),dp(44)));panel.addView(head);
  String route=key(this);bubbleRoute=route;
  reply=label(status!=null?status:busy?"Thinking…":lastReply.isEmpty()?"What’s on your mind?":lastReply,15,0xfffff4e9);
  reply.setLineSpacing(dp(2),1f);reply.setPadding(0,0,0,dp(6));reply.setMaxHeight(dp(118));
  reply.setMovementMethod(new android.text.method.ScrollingMovementMethod());
  panel.addView(reply,new LinearLayout.LayoutParams(-1,-2));
  if(screenshot!=null||audio!=null){
   LinearLayout attachment=new LinearLayout(this);attachment.setGravity(Gravity.CENTER_VERTICAL);
   if(screenshot!=null){ImageView thumb=new ImageView(this);thumb.setImageBitmap(screenshot);thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);thumb.setContentDescription("Screenshot preview");attachment.addView(thumb,new LinearLayout.LayoutParams(dp(50),dp(46)));}
   String text=screenshot!=null?(route.equals("local")?"Screenshot • stays on device":"Screenshot • sent to selected AI only when you tap Send"):"WAV audio • stays on device";
   TextView note=label(text,11,0xfff2c9af);
   attachment.addView(note,new LinearLayout.LayoutParams(0,-2,1));
   attachment.addView(action("×","Remove attachment",()->{screenshot=null;audio=null;showBubble(null);},false),new LinearLayout.LayoutParams(dp(44),dp(44)));
   panel.addView(attachment);
  }
  LinearLayout compose=new LinearLayout(this);compose.setGravity(Gravity.CENTER_VERTICAL);
  question=new EditText(this);question.setTextColor(0xfffff4e9);question.setHintTextColor(0xffcfb5bb);
  question.setTextSize(14);question.setSingleLine();question.setHint("Message Jerry…");
  question.setText(draft);question.setSelection(question.length());
  question.setPadding(dp(10),0,dp(7),0);question.setImeOptions(EditorInfo.IME_ACTION_SEND);
  question.setBackground(shape(0x663d303b,0,15,15,15,15));
  compose.addView(question,new LinearLayout.LayoutParams(0,dp(44),1));
  TextView send=action("↑","Send message",this::send,true);
  LinearLayout.LayoutParams sendParams=new LinearLayout.LayoutParams(dp(44),dp(44));sendParams.leftMargin=dp(6);compose.addView(send,sendParams);
  panel.addView(compose);
  question.setOnEditorActionListener((text,id,event)->{if(id==EditorInfo.IME_ACTION_SEND){send();return true;}return false;});
  LinearLayout options=new LinearLayout(this);
  LinearLayout.LayoutParams optionParams=new LinearLayout.LayoutParams(-1,dp(44));optionParams.topMargin=dp(5);
  addAction(options,action("Voice","Dictate a question",this::startVoice,false),0);
  addAction(options,action("Screen","Capture one screenshot",()->startAttachment("screen"),false),0);
  addAction(options,action("Audio","Attach a WAV for offline audio analysis",()->startAttachment("audio"),false),0);
  panel.addView(options,optionParams);
  panel.setFocusableInTouchMode(true);panel.requestFocus();
  int w=Math.min(getResources().getDisplayMetrics().widthPixels-dp(16),dp(320));
  bubbleParams=new WindowManager.LayoutParams(w,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
   WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
  bubbleParams.gravity=Gravity.TOP|Gravity.LEFT;bubbleParams.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN;
  coordinates();
  try{wm.addView(panel,bubbleParams);}catch(RuntimeException e){panel=null;question=null;reply=null;}
 }
 void coordinates(){
  android.util.DisplayMetrics m=new android.util.DisplayMetrics();wm.getDefaultDisplay().getMetrics(m);
  bubbleParams.x=Math.max(dp(4),Math.min(lp.x+lp.width/2-dp(75),m.widthPixels-bubbleParams.width-dp(4)));
  int guess=panel.getHeight()>0?panel.getHeight():dp(screenshot!=null||audio!=null?278:225);
  bubbleParams.y=lp.y+lp.height+guess<m.heightPixels-dp(20)?lp.y+lp.height-dp(10):Math.max(dp(12),lp.y-guess+dp(12));
 }
 void positionBubble(){if(panel==null)return;coordinates();try{wm.updateViewLayout(panel,bubbleParams);}catch(RuntimeException ignored){}}
 void closeBubble(){
  if(recognizer!=null){recognizer.destroy();recognizer=null;}listening=false;
  if(question!=null)draft=question.getText().toString();
  if(panel!=null){try{wm.removeView(panel);}catch(RuntimeException ignored){}}
  panel=null;question=null;reply=null;
 }
 void note(String message){if(reply!=null)reply.setText(message);}
 void startAttachment(String kind){
  if(busy){note("Wait for the current reply first.");return;}
  if("audio".equals(kind)&&!"local".equals(key(this))){react(Pose.CURIOUS,1600);note("Select an offline multimodal model to analyze WAV audio.");return;}
  if("screen".equals(kind)&&key(this).isEmpty()){react(Pose.CURIOUS,1600);note("Connect AI or import an offline vision model first.");return;}
  closeBubble();choosingAttachment=true;
  try{startActivity(new Intent(this,AttachmentActivity.class).setAction(kind).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
  catch(RuntimeException e){showBubble("Couldn’t open Android’s attachment prompt.");}
 }
 void captureScreen(Intent token){
  if(token==null||capture!=null){showBubble("No screenshot was captured.");return;}
  pet.setVisibility(View.INVISIBLE);
  try{foreground(true);}catch(RuntimeException e){pet.setVisibility(View.VISIBLE);showBubble("Android did not allow screen capture.");return;}
  OneShotScreen shot=new OneShotScreen(h,bitmap->{
    capture=null;if(stopped)return;
    foreground(false);pet.setVisibility(View.VISIBLE);
    if(bitmap!=null){screenshot=bitmap;audio=null;react(Pose.SURPRISE,950);}else react(Pose.CONCERN,1400);showBubble(bitmap==null?"No screenshot was captured.":"Review the screenshot before sending.");
  });
  capture=shot;
  // Let Android close its consent UI before taking the first available frame.
  h.postDelayed(()->{if(capture==shot)shot.start(this,wm,token);},650);
 }
 void send(){
  if(busy||question==null)return;
  String prompt=question.getText().toString().trim();
  if(prompt.isEmpty()&&screenshot==null&&audio==null){react(Pose.CURIOUS,1350);note("Type or dictate a question first.");return;}
  if(prompt.isEmpty())prompt=screenshot!=null?"Explain what is visible and suggest the next step.":"Summarize what you hear.";
  final String q=prompt, route=key(this), context=route.equals(historyRoute)?history:"";
  final Bitmap image=screenshot;final byte[] wav=audio;
  if(image!=null&&!route.equals(bubbleRoute)){showBubble("AI choice changed. Review where this screenshot will go before sending.");return;}
  if(route.isEmpty()){
   if(image!=null||wav!=null){note("Connect an AI before sending an attachment.");return;}
   Intent handoff=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,q)
    .setPackage("com.openai.chatgpt").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   try{startActivity(handoff);closeBubble();}
   catch(ActivityNotFoundException e){getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Jerry question",q));note("Question copied. Paste it in ChatGPT.");}return;
  }
  if(wav!=null&&!"local".equals(route)){note("Audio is never sent to a cloud provider. Switch to offline mode.");return;}
  if(recognizer!=null)recognizer.cancel();
  listening=false;busy=true;note("Thinking…");
  worker.execute(()->{
   try{
    String answer=route.equals("local")?LocalBrain.ask(this,q,context,image,wav)
      :AiClient.ask(route,q,image==null?null:encodeImage(image),context);
    if(answer==null||answer.trim().isEmpty())throw new java.io.IOException("No answer came back.");
    h.post(()->{
     if(stopped)return;busy=false;lastReply=answer;react(Pose.PROUD,1300);
     historyRoute=route;history=context+"\nUser: "+q+"\nJerry: "+answer;
     if(history.length()>6000)history=history.substring(history.length()-6000);
     screenshot=null;audio=null;
     if(question!=null){question.setText("");showBubble(answer);}draft="";
     if(route.equals(key(this)))speak(answer);
    });
   }catch(Exception|LinkageError e){h.post(()->{
    if(stopped)return;busy=false;react(Pose.CONCERN,1650);
    note(route.equals("local")?(!new java.io.File(getFilesDir(),"jerry.task").isFile()
      ?"Import a compatible offline model in Jerry settings first."
      :"Offline reply failed. Check that the imported model supports the selected input."):e.getMessage());
   });}
  });
 }
 String encodeImage(Bitmap source){
  float ratio=Math.min(1f,1280f/Math.max(source.getWidth(),source.getHeight()));
  Bitmap scaled=ratio==1f?source:Bitmap.createScaledBitmap(source,Math.max(1,Math.round(source.getWidth()*ratio)),Math.max(1,Math.round(source.getHeight()*ratio)),true);
  try{
   ByteArrayOutputStream out=new ByteArrayOutputStream();
   scaled.compress(Bitmap.CompressFormat.JPEG,85,out);
   return "data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);
  }finally{if(scaled!=source)scaled.recycle();}
 }
 void startVoice(){
  if(busy)return;
  if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){note("Allow microphone access in Jerry settings first.");return;}
  try{
   if(recognizer!=null)recognizer.destroy();
   boolean local="local".equals(key(this));
   if(local && (Build.VERSION.SDK_INT<31||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this))){
    note("Offline dictation isn’t available on this phone. Type or attach a WAV.");return;
   }
   recognizer=local?SpeechRecognizer.createOnDeviceSpeechRecognizer(this):SpeechRecognizer.createSpeechRecognizer(this);
   recognizer.setRecognitionListener(new RecognitionListener(){
    public void onReadyForSpeech(Bundle b){listening=true;note("Listening…");}
    public void onBeginningOfSpeech(){}
    public void onRmsChanged(float f){}
    public void onBufferReceived(byte[] b){}
    public void onEndOfSpeech(){listening=false;note("Turning speech into text…");}
    public void onError(int e){listening=false;react(Pose.CONCERN,1500);note("Dictation unavailable. Try typing your question.");}
    public void onResults(Bundle b){
     listening=false;ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
     if(question!=null&&a!=null&&!a.isEmpty()){question.setText(a.get(0));question.setSelection(question.length());react(Pose.HAPPY,1050);note("Review your question, then send.");}
    }
    public void onPartialResults(Bundle b){}
    public void onEvent(int event,Bundle b){}
   });
   Intent input=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
   if(local)input.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
   recognizer.startListening(input);
  }catch(RuntimeException e){listening=false;note("Dictation unavailable.");}
 }
 void speak(String text){
  if(voice==null){
   voice=new TextToSpeech(this,status->{
    if(stopped||voice==null)return;
    voiceReady=status==TextToSpeech.SUCCESS;if(voiceReady){wireSpeechAnimation();speak(text);}
   });
  }else if(voiceReady){
   if("local".equals(key(this))&&(voice.getVoice()==null||voice.getVoice().isNetworkConnectionRequired())){
    java.util.Set<android.speech.tts.Voice> voices=voice.getVoices();
    if(voices==null)return;
    java.util.Locale language=voice.getVoice()==null?java.util.Locale.getDefault():voice.getVoice().getLocale();boolean found=false;
    for(android.speech.tts.Voice v:voices){
     if(!v.isNetworkConnectionRequired()&&v.getLocale().getLanguage().equals(language.getLanguage())&&voice.setVoice(v)==TextToSpeech.SUCCESS){found=true;break;}
    }
    if(!found)return;
   }
   spokenLine=text.substring(0,Math.min(text.length(),TextToSpeech.getMaxSpeechInputLength()));
   activeUtterance="jerry-"+(++speechCount);talking=false;voiceMouth=-1;mouthAt=0;
   if(voice.speak(spokenLine,TextToSpeech.QUEUE_FLUSH,null,activeUtterance)==TextToSpeech.ERROR){
    activeUtterance="";react(Pose.CONCERN,1200);
   }
  }
 }
 void wireSpeechAnimation(){
  voice.setOnUtteranceProgressListener(new UtteranceProgressListener(){
   @Override public void onStart(String id){h.post(()->{if(id.equals(activeUtterance))talking=true;});}
   @Override public void onDone(String id){animationDone(id,false);}
   @Override public void onError(String id){animationDone(id,true);}
   @Override public void onStop(String id,boolean interrupted){animationDone(id,false);}
   @Override public void onRangeStart(String id,int start,int end,int frame){
    h.post(()->{
     if(!id.equals(activeUtterance)||start<0||start>=spokenLine.length())return;
     int limit=Math.min(Math.min(end,spokenLine.length()),start+5);
     float cue=JerryMotion.mouthFor(spokenLine.charAt(start));
     for(int i=start+1;i<limit;i++)cue=Math.max(cue,JerryMotion.mouthFor(spokenLine.charAt(i))*.85f);
     voiceMouth=cue;mouthAt=SystemClock.uptimeMillis();
    });
   }
  });
 }
 void animationDone(String id,boolean error){
  h.post(()->{
   if(!id.equals(activeUtterance))return;
   talking=false;voiceMouth=-1;activeUtterance="";spokenLine="";
   react(error?Pose.CONCERN:Pose.PROUD,error?1300:650);
  });
 }
 int size(){return dp(65+prefs.getInt("size",45));}
 void clamp(){android.util.DisplayMetrics m=new android.util.DisplayMetrics();wm.getDefaultDisplay().getMetrics(m);lp.x=Math.max(0,Math.min(lp.x,m.widthPixels-lp.width));lp.y=Math.max(0,Math.min(lp.y,m.heightPixels-lp.height));}
 Runnable tick=new Runnable(){public void run(){
  if(pet==null)return;long now=SystemClock.uptimeMillis();
  int previousWidth=lp.width;lp.width=lp.height=size();int phase=(int)((now/6000)%4);
  pet.sleep=phase==3&&panel==null;pet.walk=panel==null&&!choosingAttachment&&capture==null&&!dragging&&now-lastTouch>1800&&phase<2;
  if(pet.walk){int old=lp.x;lp.x+=dir*(phase==0?2:5);clamp();if(lp.x==old)dir=-dir;}
  if(pet.walk||lp.width!=previousWidth){clamp();try{wm.updateViewLayout(pet,lp);positionBubble();}catch(RuntimeException e){stopSelf();return;}}
  pet.invalidate();h.postDelayed(this,25);
 }};
 public void onDestroy(){
  stopped=true;if(capture!=null)capture.cancel();closeBubble();
  if(voice!=null)voice.shutdown();worker.shutdownNow();
  h.removeCallbacksAndMessages(null);screenshot=null;audio=null;history="";
  if(pet!=null){try{wm.removeView(pet);}catch(RuntimeException ignored){}pet=null;}
  super.onDestroy();
 }
 class Mouse extends View {
  final JerryArt art=new JerryArt();
  boolean sleep,walk;
  Mouse(){super(PetService.this);}
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);
   long now=SystemClock.uptimeMillis();
   boolean isSpeaking=talking || (voiceReady && voice!=null && voice.isSpeaking());
   Pose pose=JerryMotion.select(dragging,isSpeaking,listening,busy,walk,sleep,reaction,reactionUntil,now);
   float mouth=now-mouthAt<215 && voiceMouth>=0
       ?Math.max(.14f,Math.min(1f,voiceMouth+(float)Math.sin(now/29d)*.10f)):-1;
   art.draw(c,getWidth(),getHeight(),now,pose,dir,mouth);
  }
 }
}
