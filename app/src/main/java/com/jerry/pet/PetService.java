package com.jerry.pet;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.speech.tts.*;
import android.view.*;
import android.widget.Toast;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import com.jerry.pet.JerryMotion.Pose;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;

public final class PetService extends Service {
    static volatile String status="Paused";
    private static final long IDLE_MS=60_000;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService brain=Executors.newSingleThreadExecutor();
    private final Random random=new Random();
    static PetService active;
    private boolean startingMic;
    private int micGeneration;
    private TextToSpeech tts;
    private Voice chosenVoice;
    private WindowManager windows;
    private WindowManager.LayoutParams params;
    private Mouse mouse;
    private ValueAnimator movement;
    private SharedPreferences prefs;
    private boolean chosen, ready, closed, visible, speaking, listening, thinking, walking;
    private long lastActivity, reactionUntil, voiceSeq, lastMouth;
    private int direction=1;
    private float mouth=-1;
    private String line="", utterance="", pending="", context="";
    private Pose reaction;
    private final Runnable localTimer=()->TimerBell.fireIfDue(this);
    private final Runnable endVoice=()->{
        if(speaking){if(tts!=null)tts.stop();finishVoice();}
    };

    @Override public IBinder onBind(Intent intent){return null;}
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent!=null&&"pause".equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        ResultReceiver response=intent==null?null:intent.getParcelableExtra(WakeJerryActivity.EXTRA_REPLY);
        if(!Settings.canDrawOverlays(this)){
            status="Allow floating display in Jerry";
            sendWakeResult(response,false,status);stopSelf();return START_NOT_STICKY;
        }
        if(!ready){
            windows=getSystemService(WindowManager.class);
            prefs=getSharedPreferences("pet",0);
            try{foreground("Double-tap Jerry to talk",true);}
            catch(RuntimeException e){
                status="Couldn’t show Jerry";sendWakeResult(response,false,status);stopSelf();return START_NOT_STICKY;
            }
            active=this;ready=true;loadVoice();ui.post(heartbeat);
        }
        entrance();
        if(visible){touch();if(!listening&&!startingMic&&!thinking&&!speaking)state("Double-tap Jerry to talk");}
        sendWakeResult(response,visible,visible?null:"Couldn’t appear over this app. Check floating display permission.");
        if(!visible)stopSelf();
        return START_NOT_STICKY;
    }
    private void sendWakeResult(ResultReceiver response,boolean ok,String message){
        if(response==null)return;
        Bundle data=new Bundle();
        if(message!=null)data.putString("message",message);
        response.send(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,data);
    }
    private void requestMic(){
        if(!visible||walking||startingMic||listening||thinking)return;
        touch();react(Pose.CURIOUS,450);
        try{startActivity(WakeJerryActivity.launch(this).putExtra(WakeJerryActivity.EXTRA_LISTEN,true));}
        catch(RuntimeException e){hint("Open Jerry and double-tap him there to talk.");}
    }
    void beginListening(Activity activity,ResultReceiver bridge){
        if(closed||!visible||startingMic||listening||thinking){
            sendWakeResult(bridge,false,"Jerry isn’t ready to listen. Double-tap him again.");
            return;
        }
        if(speaking){if(tts!=null)tts.stop();finishVoice();}
        startingMic=true;touch();state("Getting ready to listen");
        final int token=++micGeneration;
        ResultReceiver session=new ResultReceiver(ui){
            private boolean announced;
            @Override protected void onReceiveResult(int code,Bundle data){
                if(closed||token!=micGeneration)return;
                String text=data==null?"":data.getString("text","");
                if(code==MicSessionService.READY){
                    startingMic=false;listening=true;touch();state("Listening for one command");
                    announced=true;sendWakeResult(bridge,true,null);
                }else if(code==MicSessionService.HEARING){
                    touch();
                }else if(code==MicSessionService.DECODING){
                    startingMic=false;listening=false;thinking=true;touch();state("Thinking · microphone off");
                }else if(code==MicSessionService.DONE||code==MicSessionService.ERROR){
                    startingMic=false;listening=false;thinking=false;
                    if(!announced)sendWakeResult(bridge,false,text.isEmpty()?"Couldn’t start listening.":text);
                    if(!visible)return;
                    touch();state("Double-tap Jerry to talk");
                    if(code==MicSessionService.ERROR)hint(text);
                    else if(text.isEmpty())hint("I didn’t catch that. Double-tap to try again.");
                    else handle(text);
                }
            }
        };
        try{activity.startForegroundService(new Intent(this,MicSessionService.class).putExtra(MicSessionService.EXTRA,session));}
        catch(RuntimeException e){
            startingMic=false;state("Double-tap Jerry to talk");
            sendWakeResult(bridge,false,"Android couldn’t open the microphone.");
        }
    }
    private void stopMic(){
        micGeneration++;startingMic=false;listening=false;
        stopService(new Intent(this,MicSessionService.class));
    }
    private void hint(String message){
        if(message==null||message.isEmpty())return;
        Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
        react(Pose.CONCERN,1000);
    }
    private void post(Runnable r){ui.post(()->{if(!closed)r.run();});}
    private void state(String text){status=text;foreground(text,false);}
    private void foreground(String text,boolean start){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("jerry-companion","Jerry companion",NotificationManager.IMPORTANCE_LOW));
        PendingIntent pause=PendingIntent.getService(this,3,new Intent(this,PetService.class).setAction("pause"),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent settings=PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(this,"jerry-companion").setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Jerry is on screen").setContentText(text)
            .setContentIntent(settings).setOngoing(true)
            .addAction(new Notification.Action.Builder(null,"Dismiss Jerry",pause).build()).build();
        if(start){
            if(Build.VERSION.SDK_INT>=34)startForeground(1,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else if(Build.VERSION.SDK_INT>=29)startForeground(1,n,0);
            else startForeground(1,n);
        }else nm.notify(1,n);
    }
    private void touch(){lastActivity=SystemClock.elapsedRealtime();}
    private void react(Pose pose,long forMs){reaction=pose;reactionUntil=SystemClock.uptimeMillis()+forMs;}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private Rect safe(){
        if(Build.VERSION.SDK_INT>=30){
            WindowMetrics metrics=windows.getCurrentWindowMetrics();
            Rect box=new Rect(metrics.getBounds());
            Insets in=metrics.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            return new Rect(in.left,in.top,box.width()-in.right,box.height()-in.bottom);
        }
        android.util.DisplayMetrics m=new android.util.DisplayMetrics();
        windows.getDefaultDisplay().getRealMetrics(m);
        return new Rect(0,dp(30),m.widthPixels,m.heightPixels-dp(30));
    }
    private int between(int l,int r){return r<=l?l:l+random.nextInt(r-l+1);}
    private void entrance(){
        if(visible && mouse!=null && (movement==null||walking)){touch();return;}
        stopMovement();
        dropMouse();
        Rect box=safe();
        int size=Math.min(dp(86+prefs.getInt("size",45)),Math.min(box.width(),box.height())/2);
        if(size<=0)return;
        int edge=random.nextInt(3), maxX=box.right-size,maxY=box.bottom-size;
        int tx=edge==0?Math.min(maxX,box.left+dp(25)):edge==1?Math.max(box.left,maxX-dp(25)):between(box.left,maxX);
        int ty=edge==2?Math.max(box.top,maxY-dp(20)):between(box.top,maxY);
        int sx=edge==0?box.left-size:edge==1?box.right:tx;
        int sy=edge==2?box.bottom:ty;
        mouse=new Mouse();
        params=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.LEFT;params.x=sx;params.y=sy;
        direction=edge==1?-1:1;
        try{windows.addView(mouse,params);}catch(RuntimeException e){mouse=null;return;}
        visible=true;walking=true;
        animate(sx,sy,tx,ty,620,false);
    }
    private void hide(){
        stopMic();visible=false;
        if(mouse==null){stopSelf();return;}
        stopMovement();
        Rect r=safe();int edge=random.nextInt(3),x=params.x,y=params.y;
        int ex=edge==0?r.left-params.width:edge==1?r.right:x;
        int ey=edge==2?r.bottom:y;direction=edge==0?-1:1;walking=true;
        animate(x,y,ex,ey,500,true);
        state("Going back to sleep…");
    }
    private void animate(int x,int y,int endX,int endY,long ms,boolean leave){
        ValueAnimator move=ValueAnimator.ofFloat(0,1);
        movement=move;move.setDuration(ms);
        move.setInterpolator(leave?new AccelerateInterpolator():new DecelerateInterpolator());
        move.addUpdateListener(a->{
            if(mouse==null||movement!=move)return;
            float p=(float)a.getAnimatedValue();
            params.x=x+Math.round((endX-x)*p);
            params.y=y+Math.round((endY-y)*p);
            try{windows.updateViewLayout(mouse,params);}catch(RuntimeException e){
                stopMovement();dropMouse();visible=false;
                stopSelf();
            }
        });
        move.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator v){
                if(movement!=move)return;
                movement=null;walking=false;
                if(leave){
                    dropMouse();
                    stopSelf();
                }else react(Pose.WAVE,600);
            }
        });
        move.start();
    }
    private void stopMovement(){ValueAnimator old=movement;movement=null;if(old!=null)old.cancel();walking=false;}
    private void dropMouse(){if(mouse!=null){try{windows.removeViewImmediate(mouse);}catch(RuntimeException ignored){}mouse=null;}}
    private final Runnable heartbeat=new Runnable(){
        public void run(){
            if(closed)return;
            if(visible&&!thinking&&!speaking&&!listening&&!startingMic&&SystemClock.elapsedRealtime()-lastActivity>=IDLE_MS)hide();
            if(mouse!=null)mouse.invalidate();
            ui.postDelayed(this,mouse==null?400:25);
        }
    };
    private void handle(String raw){
        listening=false;
        if(!visible||raw.isEmpty())return;
        touch();
        String cmd=VoiceIntent.normalize(raw);
        if(cmd.equals("go away")||cmd.equals("hide")||cmd.equals("go to sleep")||cmd.equals("bye jerry")){hide();return;}
        if(cmd.equals("stop")||cmd.equals("stop talking")){if(tts!=null)tts.stop();finishVoice();return;}
        if(cmd.equals("pause listening")){
            state("Wake listening paused");
            stopSelf();return;
        }
        if(cmd.equals("cancel timer")||cmd.equals("cancel the timer")){
            ui.removeCallbacks(localTimer);reply(TimerBell.cancel(this)?"Timer canceled.":"There’s no timer running.");return;
        }
        if(cmd.contains("timer")||cmd.contains("countdown")){
            int secs=VoiceIntent.timerSeconds(cmd);
            if(secs>0){
                TimerBell.set(this,secs);ui.removeCallbacks(localTimer);
                ui.postDelayed(localTimer,secs*1000L);reply("Timer set.");return;
            }
            reply("Try saying, set a timer for five minutes.");return;
        }
        if(cmd.equals("what time is it")||cmd.equals("tell me the time")||cmd.equals("time")){
            reply("It’s "+DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date())+".");return;
        }
        String lower=raw.toLowerCase(Locale.US);
        if(lower.startsWith("note ")||lower.startsWith("remember that ")||lower.startsWith("take a note ")){
            int cut=lower.startsWith("note ")?5:lower.startsWith("remember that ")?14:12;
            prefs.edit().putString("last_voice_note",raw.substring(cut).trim()).apply();
            reply("Saved your note on this phone.");return;
        }
        if(cmd.equals("read my note")||cmd.equals("what is my note")||cmd.equals("read my last note")){
            reply(prefs.getString("last_voice_note","You haven’t saved a note yet."));return;
        }
        if(cmd.startsWith("open ")){openApp(cmd.substring(5));return;}
        if(cmd.equals("help")||cmd.equals("what can you do")){
            reply("I can set a timer, tell the time, save a note, or open an app. With a local model, you can ask me a question.");return;
        }
        if(cmd.startsWith("ask my dot")||cmd.startsWith("send to my dot")||cmd.startsWith("tell my dot")){
            reply("I can’t send tasks to your ChatGPT Dot yet. Ask your Dot in ChatGPT.");return;
        }
        if(!new java.io.File(getFilesDir(),"jerry.task").isFile()){
            reply("That needs an offline model. You can import one in Jerry’s settings, or ask me for a timer, a note, or the time.");return;
        }
        thinking=true;
        final String earlier=context;
        brain.execute(()->{
            try{
                String answer=LocalBrain.ask(this,raw,earlier);
                post(()->{
                    thinking=false;
                    if(answer==null||answer.trim().isEmpty()){reply("I couldn’t make an offline reply.");return;}
                    String more=earlier+"\nYou: "+raw+"\nJerry: "+answer;
                    context=more.substring(Math.max(0,more.length()-1700));
                    reply(answer.trim());
                });
            }catch(Exception|LinkageError e){post(()->{thinking=false;react(Pose.CONCERN,1200);reply("I couldn’t load that offline model.");});}
        });
    }
    private void openApp(String requested){
        Intent filter=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm=getPackageManager();
        for(ResolveInfo app:pm.queryIntentActivities(filter,0)){
            if(!VoiceIntent.normalize(app.loadLabel(pm).toString()).equals(requested))continue;
            Intent launch=pm.getLaunchIntentForPackage(app.activityInfo.packageName);
            if(launch!=null)try{startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));reply("Opening "+app.loadLabel(pm)+".");return;}catch(RuntimeException ignored){}
        }
        reply("I couldn’t open that app. Try saying its exact name.");
    }
    private void loadVoice(){
        tts=new TextToSpeech(this,code->post(()->{
            chosen=true;
            if(code==TextToSpeech.SUCCESS&&tts!=null){
                Locale preferred=Locale.getDefault();
                Set<Voice> voices=tts.getVoices();
                if(voices!=null)for(Voice v:voices){
                    if(v.isNetworkConnectionRequired()||v.getFeatures().contains("notInstalled"))continue;
                    if(chosenVoice==null||v.getLocale().getLanguage().equals(preferred.getLanguage()))chosenVoice=v;
                    if(v.getLocale().equals(preferred))break;
                }
                if(chosenVoice!=null&&tts.setVoice(chosenVoice)!=TextToSpeech.SUCCESS)chosenVoice=null;
                tts.setSpeechRate(1.03f);
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                    @Override public void onStart(String id){post(()->{if(id.equals(utterance))touch();});}
                    @Override public void onDone(String id){done(id);}
                    @Override public void onStop(String id,boolean interrupted){done(id);}
                    @Override public void onError(String id){done(id);}
                    @Override public void onRangeStart(String id,int from,int end,int frame){post(()->{
                        if(id.equals(utterance)&&from>=0&&from<line.length()){
                            mouth=JerryMotion.mouthFor(line.charAt(from));lastMouth=SystemClock.uptimeMillis();
                        }
                    });}
                    void done(String id){post(()->{if(id.equals(utterance))finishVoice();});}
                });
            }
            if(!pending.isEmpty()){String message=pending;pending="";reply(message);}
        }));
    }
    private void reply(String message){
        touch();
        if(!chosen){pending=message;return;}
        if(chosenVoice==null){react(Pose.CONCERN,1200);state("Install an offline Android voice for spoken replies");return;}
        line=message.substring(0,Math.min(message.length(),850));utterance="jerry-"+(++voiceSeq);
        speaking=true;
        mouth=-1;
        if(tts.speak(line,TextToSpeech.QUEUE_FLUSH,null,utterance)==TextToSpeech.ERROR)finishVoice();
        else {ui.removeCallbacks(endVoice);ui.postDelayed(endVoice,46_000);}
    }
    private void finishVoice(){
        ui.removeCallbacks(endVoice);speaking=false;utterance="";line="";mouth=-1;
        touch();react(Pose.PROUD,650);
    }
    private class Mouse extends View{
        final JerryArt art=new JerryArt();
        private final GestureDetector taps=new GestureDetector(PetService.this,new GestureDetector.SimpleOnGestureListener(){
            @Override public boolean onDown(MotionEvent e){return true;}
            @Override public boolean onSingleTapConfirmed(MotionEvent e){
                if(visible&&!walking&&!speaking&&!thinking&&!listening&&!startingMic){touch();react(Pose.WAVE,800);}
                return true;
            }
            @Override public boolean onDoubleTap(MotionEvent e){requestMic();return true;}
        });
        Mouse(){
            super(PetService.this);
            setContentDescription("Jerry. Double-tap to say one command.");
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        @Override public boolean onTouchEvent(MotionEvent event){return taps.onTouchEvent(event)||event.getActionMasked()!=MotionEvent.ACTION_OUTSIDE;}
        @Override public boolean performAccessibilityAction(int action,Bundle args){
            if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK){requestMic();return true;}
            return super.performAccessibilityAction(action,args);
        }
        @Override protected void onDraw(android.graphics.Canvas c){
            long now=SystemClock.uptimeMillis();
            Pose current=walking?Pose.WALK:JerryMotion.select(false,speaking,listening,thinking,false,false,reaction,reactionUntil,now);
            float cue=now-lastMouth<195?mouth:-1;
            art.draw(c,getWidth(),getHeight(),now,current,direction,cue);
        }
    }
    @Override public void onDestroy(){
        closed=true;ready=false;
        if(active==this)active=null;
        stopMic();
        if(tts!=null){tts.stop();tts.shutdown();}
        brain.shutdownNow();ui.removeCallbacksAndMessages(null);stopMovement();dropMouse();
        status="Jerry is tucked away";
        super.onDestroy();
    }
}
