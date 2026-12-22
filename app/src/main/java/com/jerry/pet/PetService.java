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

import com.jerry.pet.JerryMotion.Pose;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;

public final class PetService extends Service implements ProfileScope.Owner {
    static volatile String status="Friday is tucked away";
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService brain=Executors.newSingleThreadExecutor();
    private final Random random=new Random();
    static PetService active;
    private static final String IDLE_HINT="Tap to type · Hold to talk";
    private boolean startingMic,micWanted,micLocked,capturingScreen,pointApproval;
    private int screenRequest;
    private String guideGoal,captureMediaTurn,nextArchiveTurn,replyArchiveTurn;
    private boolean markScreen;
    private DisplayStamp guidanceDisplay;
    private GuidePointer guidePointer;
    private int guideOrbX,guideOrbY;
    private boolean guideOrbMoved;
    private final Runnable guideExpiry=this::clearGuideMarker;
    private AgentScreenRequest agentScreen;
    private String agentScreenThread;
    private CompanionLook agentScreenProfile;
    private final Runnable screenTimeout=()->finishScreen(screenRequest,null);
    private int micGeneration;
    private TextToSpeech tts;
    private Voice chosenVoice;
    private int voiceSetup;
    private WindowManager windows;
    private WindowManager.LayoutParams params;
    private Mouse mouse;
    private SpeechCloud cloud;
    private MiniChat miniChat;
    private boolean typedCommand,archiveError;
    private volatile String overlayChat;
    private String pickerChat;
    private long pickerOpened;
    static String activeChatId(){
        PetService service=active;
        return service==null||!service.visible?null:service.overlayChat;
    }
    static boolean floatingBusy(String id){
        PetService p=active;
        return id!=null&&id.equals(activeChatId())&&(p.thinking||p.capturingScreen||p.startingMic||p.listening||p.pointApproval);
    }
    static void noteChatInteraction(String id){
        if(id!=null&&id.equals(activeChatId()))active.touch();
    }
    private boolean fullChatBusy(){return ChatActivity.isGenerating(overlayChat);}
    private String savedEarlier="";
    private void archiveRequest(String text){
        try{savedEarlier=ChatArchive.context(this,overlayChat);}catch(RuntimeException e){savedEarlier=dialogue.context();archiveWarning();}
        replyArchiveTurn=nextArchiveTurn;nextArchiveTurn=null;
        archive(overlayChat,true,text);
    }
    private void viewFullChat(){
        if(overlayChat==null)return;
        touch();
        miniChat.close();
        try{startActivity(ChatActivity.launch(this,overlayChat));}
        catch(RuntimeException e){hint("Couldn’t open the full chat.");}
    }
    private void refreshMiniChat(){
        if(miniChat!=null&&miniChat.visible()&&overlayChat!=null)try{
            miniChat.sync(ChatArchive.read(this,overlayChat));
        }catch(RuntimeException e){archiveWarning();}
    }
    private WindowManager.LayoutParams cloudParams;
    private String cloudTitle="",cloudText="";
    private long cloudUntil, replyStart, rangeAt;
    private List<CaptionText.Page> speechPages=Collections.emptyList();
    private int speechPage=-1;
    private boolean dragging;
    private final Runnable clearCloudTask=()->{cloudTitle="";cloudText="";dropCloud();};
    private ValueAnimator movement;
    private LandingOverlay targetPicker;
    private Pose travelPose=Pose.WALK,nextArrival=Pose.WAVE;
    private final Runnable closeTarget=this::cancelPick;
    private final LipTrack lipTrack=new LipTrack();
    private SharedPreferences prefs;
    private CompanionLook look=CompanionLook.FRIDAY;
    @Override public CompanionLook profile(){return look;}
    private boolean chosen, ready, closed, visible, speaking, listening, thinking, walking;
    private long lastActivity, reactionUntil, voiceSeq;
    private int direction=1;
    private String line="", utterance="", pending="";
    private final LocalDialogue dialogue=new LocalDialogue();
    private Pose reaction;
    private final Runnable localTimer=this::refreshTimers;
    private final Runnable endVoice=()->{
        if(speaking){if(tts!=null)tts.stop();finishVoice();}
    };

    @Override public IBinder onBind(Intent intent){return null;}
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent!=null&&"pause".equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        ResultReceiver response=intent==null?null:intent.getParcelableExtra(WakeJerryActivity.EXTRA_REPLY);
        if(!Settings.canDrawOverlays(this)){
            status="Allow floating display in Friday";
            sendWakeResult(response,false,status);stopSelf();return START_NOT_STICKY;
        }
        if(!ready){
            CompanionLook requested=intent!=null&&WakeJerryActivity.ACTION_WAKE.equals(intent.getAction())
                ?WakeMode.overrideLook(intent.getStringExtra(WakeJerryActivity.EXTRA_LOOK)):null;
            look=requested!=null?requested:ProfileScope.selected(this);
            windows=getSystemService(WindowManager.class);
            prefs=ProfileScope.prefs(this);
            miniChat=new MiniChat(this,windows,this::safe,this::touch,this::handleTyped,this::viewFullChat,()->openOrbTools(null,true));
            try{foreground(IDLE_HINT,true);}
            catch(RuntimeException e){
                status="Couldn’t show Friday";sendWakeResult(response,false,status);stopSelf();return START_NOT_STICKY;
            }
            active=this;ready=true;loadVoice();ui.post(heartbeat);refreshTimers();
        }
        if(intent!=null&&WakeJerryActivity.ACTION_WAKE.equals(intent.getAction())){
            CompanionLook requested=WakeMode.overrideLook(intent.getStringExtra(WakeJerryActivity.EXTRA_LOOK));
            if(requested!=null&&requested!=look){
                sendWakeResult(response,false,"Dismiss "+look.nameForUser()+" before opening the other assistant.");return START_NOT_STICKY;
            }
        }
        boolean newAppearance=!visible;
        entrance();
        if(visible&&newAppearance)startOverlayChat();
        if(visible){HeyJarvisService.orbOpened();touch();if(!listening&&!startingMic&&!thinking&&!speaking)state(IDLE_HINT);}
        sendWakeResult(response,visible,visible?null:"Couldn’t appear over this app. Check floating display permission.");
        if(!visible)stopSelf();
        return START_NOT_STICKY;
    }
    private void startOverlayChat(){
        finishOverlayChat();archiveError=false;dialogue.clear();savedEarlier="";nextArchiveTurn=null;replyArchiveTurn=null;
        if(miniChat!=null)miniChat.clear();
        try{overlayChat=ChatArchive.create(this,true);}
        catch(RuntimeException e){archiveWarning();}
    }
    private void finishOverlayChat(){
        String id=overlayChat;overlayChat=null;
        if(id!=null){ImageHold.clear(PetService.this);try{ChatArchive.end(this,id);}catch(RuntimeException ignored){}}
    }
    private void archiveWarning(){
        if(!archiveError){archiveError=true;hint("Couldn’t save this chat. Check your phone’s free storage.");}
    }
    private void archive(String id,boolean user,String line){
        archive(id,user,line,0);
    }
    private void archive(String id,boolean user,String line,int activityFlags){
        if(id!=null)try{ChatArchive.append(this,id,user,line,replyArchiveTurn,activityFlags);refreshMiniChat();}catch(RuntimeException e){archiveWarning();}
    }
    private void sendWakeResult(ResultReceiver response,boolean ok,String message){
        if(response==null)return;
        Bundle data=new Bundle();
        if(message!=null)data.putString("message",message);
        response.send(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,data);
    }
    private boolean requestMic(boolean locked){
        if(!visible||walking||startingMic||listening||thinking||fullChatBusy()||capturingScreen||pointApproval||targetPicker!=null)return false;
        if(!hasModel()){hint("Import Gemma 4 E2B in Friday before using the mic.");return false;}
        HeyJarvisService.beforeManualMic(this);
        clearGuideMarker();
        if(miniChat!=null)miniChat.close();
        if(speaking){if(tts!=null)tts.stop();finishVoice();}
        startingMic=true;micWanted=true;micLocked=locked;
        final int token=++micGeneration;
        touch();react(Pose.CURIOUS,450);
        cloud("VOICE","Getting the mic ready…",0);
        try{startActivity(WakeJerryActivity.launch(this).putExtra(WakeJerryActivity.EXTRA_LISTEN,true)
                .putExtra(WakeJerryActivity.EXTRA_SESSION,token));}
        catch(RuntimeException e){cancelPendingMic(token);hint("Open Friday and try the gesture again.");return false;}
        ui.postDelayed(()->{if(startingMic&&token==micGeneration)cancelPendingMic(token);},7000);
        return true;
    }
    boolean wantsMic(int token){return !closed&&visible&&micWanted&&token==micGeneration;}
    void cancelPendingMic(int token){
        if(token!=micGeneration||!startingMic)return;
        stopMic();clearCloudTask.run();state(IDLE_HINT);
    }
    private void finishCapture(){
        if(!micWanted)return;
        micWanted=false;
        if(MicSessionService.active!=null)MicSessionService.active.finishCapture();
        else cancelPendingMic(micGeneration);
    }
    void beginListening(Activity activity,ResultReceiver bridge,int token){
        if(!wantsMic(token)||!startingMic){
            sendWakeResult(bridge,true,null);
            return;
        }
        touch();state("Getting ready to record");
        ResultReceiver session=new ResultReceiver(ui){
            private boolean announced;
            @Override protected void onReceiveResult(int code,Bundle data){
                if(closed||token!=micGeneration)return;
                String text=data==null?"":data.getString("text","");
                if(code==MicSessionService.READY){
                    startingMic=false;listening=true;touch();
                    state(micLocked?"Recording locked · tap to stop":"Recording · release to stop");
                    cloud(micLocked?"RECORDING LOCKED":"RECORDING",micLocked?"Tap Friday to finish":"Release to finish",0);
                    announced=true;sendWakeResult(bridge,true,null);
                }else if(code==MicSessionService.HEARING){
                    touch();
                }else if(code==MicSessionService.DECODING){
                    startingMic=false;listening=false;micWanted=false;micLocked=false;unlockGesture();
                    thinking=true;touch();state("Thinking · microphone off");
                    cloud("THINKING","Microphone off",0);
                }else if(code==MicSessionService.DONE||code==MicSessionService.ERROR){
                    startingMic=false;listening=false;micWanted=false;micLocked=false;thinking=false;unlockGesture();
                    clearCloudTask.run();
                    if(!announced)sendWakeResult(bridge,code==MicSessionService.DONE,text.isEmpty()?"Couldn’t start the microphone.":text);
                    if(!visible)return;
                    touch();state(IDLE_HINT);
                    if(code==MicSessionService.ERROR)hint(text);
                    else acceptDecodedVoice(text,data==null?null:data.getString("media_turn"));
                }
            }
        };
        try{activity.startForegroundService(new Intent(this,MicSessionService.class).putExtra(MicSessionService.EXTRA,session)
                .putExtra(WakeJerryActivity.EXTRA_SESSION,token));}
        catch(RuntimeException e){
            cancelPendingMic(token);
            sendWakeResult(bridge,false,"Android couldn’t open the microphone.");
        }
    }
    /** Receives the offline decoder output on the main thread, after microphone release. */
    void acceptDecodedVoice(String text,String mediaTurn){
        if(closed||!visible||overlayChat==null)return;
        if(text==null||text.isEmpty()){hint("I didn’t catch that. Hold to talk or double-tap to lock.");return;}
        nextArchiveTurn=mediaTurn;
        handle(text);
    }
    private void unlockGesture(){if(mouse!=null)mouse.gesture.lock(false);}
    private void stopMic(){
        micGeneration++;startingMic=false;listening=false;micWanted=false;micLocked=false;unlockGesture();
        stopService(new Intent(this,MicSessionService.class));
    }
    private void requestScreen(){requestScreen(null,false);}
    private void requestScreen(String goal){requestScreen(goal,false);}
    private void requestMarkedScreen(){requestScreen(null,true);}
    static void requestAgentScreen(Context scope,String thread,AgentScreenRequest review){
        PetService pet=active;
        if(pet==null||thread==null||!thread.equals(activeChatId())||ProfileScope.of(scope)!=pet.profile()){
            review.complete(AgentScreenRequest.Outcome.NO_LIVE_ORB);return;
        }
        pet.requestScreen(null,true,review);
    }
    private void requestScreen(String goal,boolean mark){requestScreen(goal,mark,null);}
    private void requestScreen(String goal,boolean mark,AgentScreenRequest review){
        if(review!=null&&(!review.pending(SystemClock.elapsedRealtime())||!AgentAndroidChat.enabled(this))){
            review.complete(AgentScreenRequest.Outcome.FAILED);return;
        }
        if(!visible||walking||startingMic||listening||(review==null&&(thinking||fullChatBusy()))||capturingScreen||pointApproval||targetPicker!=null){
            if(review!=null){review.complete(AgentScreenRequest.Outcome.FAILED);return;}
            hint(goal==null?"Wait for Friday to finish before taking a screenshot.":"Wait for Friday to finish, then ask for the next pointer.");
            return;
        }
        if(!mark&&!GemmaModel.installed(this)){hint("Import Gemma 4 E2B in Friday before using screen tools.");return;}
        if(isGuideLocked()||(goal!=null&&guideDisplay()==null)){
            if(review!=null)review.complete(AgentScreenRequest.Outcome.FAILED);
            else hint("Open the screen on your unlocked phone first.");return;
        }
        clearGuideMarker();
        if(speaking){if(tts!=null)tts.stop();finishVoice();}
        if(miniChat!=null)miniChat.close();
        guideGoal=goal;markScreen=mark;agentScreen=review;
        agentScreenThread=review==null?null:overlayChat;agentScreenProfile=review==null?null:profile();
        captureMediaTurn=goal==null&&!mark&&LocalChatMedia.enabled(this)?LocalChatMedia.newTurn():null;
        guidanceDisplay=goal==null?null:guideDisplay();
        capturingScreen=true;touch();clearCloudTask.run();
        final int request=++screenRequest;
        if(mouse!=null)mouse.setVisibility(View.INVISIBLE);
        try{
            startActivity(new Intent(this,AttachmentActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(AttachmentActivity.REQUEST,request));
            ui.postDelayed(screenTimeout,60_000);
            if(review!=null)ui.post(new Runnable(){public void run(){
                if(!isScreenRequest(request)||agentScreen!=review)return;
                if(!agentScreenMatches()||isGuideLocked()){
                    finishScreen(request,null);return;
                }
                ui.postDelayed(this,250);
            }});
        }catch(RuntimeException e){finishScreen(request,null);}
    }
    boolean isScreenRequest(int request){return !closed&&visible&&capturingScreen&&screenRequest==request;}
    private boolean agentScreenMatches(){
        return agentScreen==null||(agentScreenThread!=null&&agentScreenThread.equals(overlayChat)
            &&agentScreenProfile==profile()&&agentScreen.pending(SystemClock.elapsedRealtime())&&AgentAndroidChat.enabled(this));
    }
    boolean isScreenCaptureSafe(int request){
        return isScreenRequest(request)&&!isGuideLocked()
            &&mouse!=null&&mouse.getVisibility()==View.INVISIBLE&&cloud==null&&guidePointer==null
            &&agentScreenMatches();
    }
    String screenshotTurn(int request){return isScreenRequest(request)?captureMediaTurn:null;}
    boolean isGuideScreenRequest(int request){return guideGoal!=null&&isScreenRequest(request);}
    void cancelScreenConsent(int request){
        if(isScreenRequest(request)&&agentScreen!=null)agentScreen.complete(AgentScreenRequest.Outcome.CANCELLED);
        finishScreen(request,null);
    }
    void finishScreen(int request,Bitmap result){
        if(!isScreenRequest(request)){if(result!=null)result.recycle();return;}
        String goal=guideGoal;guideGoal=null;
        boolean mark=markScreen;markScreen=false;
        String turn=captureMediaTurn;captureMediaTurn=null;
        DisplayStamp stamp=guidanceDisplay;guidanceDisplay=null;
        capturingScreen=false;ui.removeCallbacks(screenTimeout);
        boolean matched=agentScreenMatches();
        AgentScreenRequest review=agentScreen;agentScreen=null;agentScreenThread=null;agentScreenProfile=null;
        if(mouse!=null)mouse.setVisibility(View.VISIBLE);
        if(review!=null){
            if(!visible||result==null||isGuideLocked()||!matched||
                !review.pending(SystemClock.elapsedRealtime())){
                if(result!=null)result.recycle();
                review.complete(AgentScreenRequest.Outcome.FAILED);return;
            }
            // This is a real frame, not a successful permission prompt. Pixels never go to the agent.
            if(!review.complete(AgentScreenRequest.Outcome.CAPTURED)){result.recycle();return;}
            openFloatingMarkup(result);return;
        }
        if(!visible||result==null){
            if(result!=null)result.recycle();
            if(visible)hint(goal==null?"No screenshot captured. Your previous image is unchanged.":"No screen shared. Nothing was captured for guidance.");
            return;
        }
        if(goal!=null){findGuideTarget(goal,stamp,result);return;}
        if(mark){openFloatingMarkup(result);return;}
        ImageHold.supply(PetService.this,result);
        nextArchiveTurn=turn;
        archiveRequest("Describe this screenshot.");
        describeScreen("Describe this screenshot and summarize important visible text. Say if it looks blank or protected.");
    }
    private static final class DisplayStamp {
        final int width,height,rotation;
        DisplayStamp(int w,int h,int rotation){width=w;height=h;this.rotation=rotation;}
        boolean same(DisplayStamp other){
            return other!=null&&width==other.width&&height==other.height&&rotation==other.rotation;
        }
    }
    private DisplayStamp guideDisplay(){
        try{
            Display d=windows.getDefaultDisplay();
            if(d==null||d.getDisplayId()!=Display.DEFAULT_DISPLAY)return null;
            android.util.DisplayMetrics m=new android.util.DisplayMetrics();d.getRealMetrics(m);
            return new DisplayStamp(m.widthPixels,m.heightPixels,d.getRotation());
        }catch(RuntimeException e){return null;}
    }
    private boolean isGuideLocked(){
        android.app.KeyguardManager lock=getSystemService(android.app.KeyguardManager.class);
        return lock==null||lock.isKeyguardLocked();
    }
    private void findGuideTarget(String goal,DisplayStamp stamp,Bitmap frame){
        if(stamp==null||!stamp.same(guideDisplay())||
            !GuideTarget.matchingAspect(frame.getWidth(),frame.getHeight(),stamp.width,stamp.height)||isGuideLocked()){
            frame.recycle();guideNote("The screen size changed or isn’t the full display. Ask again on the screen you want.");return;
        }
        long captured=SystemClock.elapsedRealtime();
        String chat=overlayChat;
        thinking=true;touch();
        state("Finding the next tap · microphone off");
        brain.execute(()->{
            GuideTarget located=null;
            try{
                if(hasGuideDetails(frame))located=GemmaBrain.locate(this,goal,frame);
            }catch(Exception|LinkageError|OutOfMemoryError ignored){}
            finally{frame.recycle();}
            GuideTarget result=located;
            post(()->{
                thinking=false;
                if(!visible||!Objects.equals(chat,overlayChat))return;
                state(IDLE_HINT);
                if(isGuideLocked()||!stamp.same(guideDisplay())||!GuideTarget.stillFresh(captured,SystemClock.elapsedRealtime())){
                    guideNote("The screenshot is no longer current. Ask again on the screen you want.");return;
                }
                if(result==null){guideNote("I couldn’t find a clear control for that on this screen. Try its exact label or go to the previous screen.");return;}
                Rect allowed=safe();
                int x=result.pixelX(stamp.width),y=result.pixelY(stamp.height);
                if(!allowed.contains(x,y)){guideNote("The result is outside the app area. I won’t mark system controls or the screen edge.");return;}
                if(showGuideMarker(x,y))guideNote("Look for the amber pointer: "+result.label+". "+result.step);
                else guideNote("I couldn’t show the pointer. Look for "+result.label+". "+result.step);
            });
        });
    }
    private static boolean hasGuideDetails(Bitmap frame){
        int base=frame.getPixel(frame.getWidth()/2,frame.getHeight()/2)&0xffffff;
        int w=frame.getWidth(),h=frame.getHeight();
        for(int y=1;y<12;y++)for(int x=1;x<12;x++)
            if((frame.getPixel(w*x/12,h*y/12)&0xffffff)!=base)return true;
        return false;
    }
    private void guideNote(String note){
        touch();archive(overlayChat,false,note);
        if(guidePointer==null)hint(note);
        else Toast.makeText(this,note,Toast.LENGTH_LONG).show();
    }
    private boolean showGuideMarker(int x,int y){
        clearGuideMarker();clearCloudTask.run();
        int size=dp(95);
        GuidePointer arrow=new GuidePointer(this,reduced(),y<safe().centerY());
        WindowManager.LayoutParams mark=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
        mark.gravity=Gravity.TOP|Gravity.LEFT;mark.x=x-size/2;mark.y=y-size/2;mark.alpha=.55f;
        mark.setTitle("Friday guide pointer");
        try{
            if(mouse!=null&&params!=null){
                guideOrbX=params.x;guideOrbY=params.y;
                Rect orb=new Rect(params.x,params.y,params.x+params.width,params.y+params.height);
                // Keep the normal touchable orb out of the user's way near the target.
                if(Rect.intersects(orb,new Rect(x-dp(26),y-dp(26),x+dp(26),y+dp(26)))){
                    Rect area=safe();
                    params.x=x<area.centerX()?Math.max(area.left,area.right-params.width):area.left;
                    params.y=y<area.centerY()?Math.max(area.top,area.bottom-params.height):area.top;
                    guideOrbMoved=true;
                }
                params.flags|=WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
                windows.updateViewLayout(mouse,params);
            }
            windows.addView(arrow,mark);guidePointer=arrow;ui.postDelayed(guideExpiry,8_000);return true;
        }catch(RuntimeException e){clearGuideMarker();return false;}
    }
    private void clearGuideMarker(){
        ui.removeCallbacks(guideExpiry);
        if(guidePointer!=null){
            try{windows.removeViewImmediate(guidePointer);}catch(RuntimeException ignored){}
            guidePointer=null;
        }
        if(params!=null&&mouse!=null&&(guideOrbMoved||(params.flags&WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)!=0)){
            params.flags&=~WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
            if(guideOrbMoved){params.x=guideOrbX;params.y=guideOrbY;}
            try{windows.updateViewLayout(mouse,params);}catch(RuntimeException ignored){}
        }
        guideOrbMoved=false;
    }
    boolean acceptSharedImage(String expectedThreadId,Bitmap image,String turn){
        if(image==null||image.isRecycled()||closed||!visible||expectedThreadId==null||
            !expectedThreadId.equals(overlayChat)||walking||startingMic||listening||thinking||
            fullChatBusy()||capturingScreen||pointApproval||targetPicker!=null||!hasModel())return false;
        if(speaking){if(tts!=null)tts.stop();finishVoice();}
        touch();clearCloudTask.run();
        ImageHold.supply(PetService.this,image);
        nextArchiveTurn=turn;
        archiveRequest("Describe this shared image.");
        describeScreen("Describe this shared image and summarize important visible text. Say if it looks blank.");
        return true;
    }
    private void describeScreen(String question){
        Bitmap image=ImageHold.snapshot(PetService.this);
        if(image==null){reply("There’s no screenshot in context. Capture or choose one first.");return;}
        askLocal(question,image,typedCommand,AgentAndroidChat.enabled(this));
    }
    private void hint(String message){
        if(message==null||message.isEmpty())return;
        if(visible&&captions())cloud("Friday",message,3200);
        else Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
        react(Pose.CONCERN,1000);
    }
    private void post(Runnable r){ui.post(()->{if(!closed)r.run();});}
    private void state(String text){status=text;foreground(text,false);}
    private void foreground(String text,boolean start){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("jerry-companion","Friday companion",NotificationManager.IMPORTANCE_LOW));
        PendingIntent pause=PendingIntent.getService(this,3,new Intent(this,PetService.class).setAction("pause"),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent settings=PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(this,"jerry-companion").setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Friday is on screen").setContentText(text)
            .setContentIntent(settings).setOngoing(true)
            .addAction(new Notification.Action.Builder(null,"Dismiss Friday",pause).build()).build();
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
    private CompanionLook selectedLook(){return profile();}
    private boolean reduced(){return prefs!=null&&prefs.getBoolean("reduced_motion",false);}
    private boolean captions(){return prefs!=null&&prefs.getBoolean("cloud_captions",true);}
    private float petOpacity(){return prefs==null?.88f:Math.max(.25f,Math.min(1,prefs.getInt("pet_opacity",88)/100f));}
    private void cloud(String label,String speech,long millis){
        ui.removeCallbacks(clearCloudTask);
        cloudTitle=label;cloudText=speech;cloudUntil=millis==0?0:SystemClock.uptimeMillis()+millis;
        if(captions()&&visible){placeCloud(true);}
        if(millis>0)ui.postDelayed(clearCloudTask,millis);
    }
    private void dropCloud(){
        if(cloud==null)return;
        try{windows.removeViewImmediate(cloud);}catch(RuntimeException ignored){}
        cloud=null;cloudParams=null;
    }
    private void placeCloud(boolean changeText){
        if(capturingScreen||!captions()||!visible||mouse==null||cloudText.isEmpty())return;
        Rect box=safe();
        int width=Math.min(dp(275),box.width()-dp(12));
        int maxHeight=Math.min(dp(210),box.height()-dp(20));
        if(width<dp(100)||maxHeight<dp(85))return;
        boolean fresh=cloud==null;
        if(fresh)cloud=new SpeechCloud(this);
        if(fresh||changeText||cloudParams.width!=width){
            int height=cloud.show(cloudTitle,cloudText,width,maxHeight);
            if(fresh){
                cloudParams=new WindowManager.LayoutParams(width,height,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT);
                cloudParams.gravity=Gravity.TOP|Gravity.LEFT;
                // Android's pass-through overlay opacity limit starts at 0.8 on supported versions.
                cloudParams.alpha=.79f;
            }else{
                cloudParams.width=width;cloudParams.height=height;
            }
        }
        int px=params.x+params.width/2;
        int x=Math.max(box.left+dp(3),Math.min(px-width/2,box.right-width-dp(3)));
        int above=params.y-cloudParams.height-dp(4), below=params.y+params.height+dp(4);
        boolean tailBelow=above>=box.top||below+cloudParams.height>box.bottom;
        int y=Math.max(box.top,Math.min(tailBelow?above:below,box.bottom-cloudParams.height));
        cloud.point(tailBelow,px-x);
        boolean moved=cloudParams.x!=x||cloudParams.y!=y;
        cloudParams.x=x;cloudParams.y=y;
        try{
            if(fresh)windows.addView(cloud,cloudParams);
            else if(changeText||moved)windows.updateViewLayout(cloud,cloudParams);
        }catch(RuntimeException e){dropCloud();}
    }
    private void chooseLanding(){
        if(!visible||walking||targetPicker!=null||listening||startingMic||thinking||speaking)return;
        touch();react(Pose.POINT,1300);
        WindowManager.LayoutParams sheet=new WindowManager.LayoutParams(-1,-1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        sheet.gravity=Gravity.TOP|Gravity.LEFT;
        targetPicker=new LandingOverlay(this,safe().top,new LandingOverlay.Events(){
            public void picked(int x,int y){ui.post(()->landAt(x,y));}
            public void cancelled(){ui.post(PetService.this::cancelPick);}
        });
        try{windows.addView(targetPicker,sheet);ui.postDelayed(closeTarget,7000);}
        catch(RuntimeException e){cancelPick();hint("This app won’t show the movement picker. Try from the home screen.");}
    }
    private void cancelPick(){
        ui.removeCallbacks(closeTarget);
        if(targetPicker==null)return;
        try{windows.removeViewImmediate(targetPicker);}catch(RuntimeException ignored){}
        targetPicker=null;
    }
    private void landAt(int px,int py){
        if(targetPicker==null)return;
        cancelPick();
        if(!visible||mouse==null||params==null)return;
        Rect area=safe();
        MoveTarget target=MoveTarget.at(px,py,area.left,area.top,area.right,area.bottom,params.width,params.height);
        int x=params.x,y=params.y;
        int[] position=new int[2];mouse.getLocationOnScreen(position);
        int toX=target.left-(position[0]-x),toY=target.top-(position[1]-y);
        touch();stopMovement();dragging=false;
        if(reduced()||(x==toX&&y==toY)){
            params.x=toX;params.y=toY;
            try{windows.updateViewLayout(mouse,params);if(cloud!=null)placeCloud(false);}catch(RuntimeException ignored){}
            react(Pose.NOD,680);return;
        }
        if(Math.abs(toX-x)>dp(4))direction=toX<x?-1:1;
        travelPose=Math.hypot(toX-x,toY-y)>dp(100)?Pose.RUN:Pose.WALK;
        nextArrival=travelPose==Pose.RUN?Pose.SKID:Pose.HOP;
        walking=true;animate(x,y,toX,toY,
            MoveTarget.duration(toX-x,toY-y,getResources().getDisplayMetrics().density));
    }
    private void entrance(){
        if(visible && mouse!=null && (movement==null||walking)){touch();return;}
        stopMovement();
        dropMouse();
        Rect box=safe();
        int size=Math.min(dp(86+prefs.getInt("size",45)),Math.min(box.width(),box.height())/2);
        if(size<=0)return;
        int edge=random.nextInt(2), maxX=box.right-size,maxY=box.bottom-size;
        int spreadX=maxX-box.left,spreadY=maxY-box.top;
        int tx=between(box.left+spreadX/6,maxX-spreadX/6);
        int ty=between(box.top+spreadY/6,maxY-spreadY/6);
        int sx=edge==0?box.left-size:box.right;
        int sy=ty;
        mouse=new Mouse();
        boolean orb=mouse.look==CompanionLook.JARVIS;
        if(orb){
            tx=box.centerX()-size/2;ty=box.centerY()-size/2;
            sx=tx;sy=box.bottom;
        }
        if(reduced()){sx=tx;sy=ty;}
        if(orb&&!reduced()){mouse.lifeScale=OrbLifecycle.scale(0,true);mouse.lifeAlpha=OrbLifecycle.opacity(0,true);}
        mouse.setAlpha(petOpacity()*mouse.lifeAlpha);
        params=new WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.LEFT;params.x=sx;params.y=sy;
        direction=tx<sx?-1:1;
        try{windows.addView(mouse,params);}catch(RuntimeException e){mouse=null;return;}
        visible=true;
        if(reduced()){walking=false;react(Pose.WAVE,400);}
        else if(orb)animateOrbLifecycle(true,ty);
        else{
            walking=true;travelPose=Pose.WALK;nextArrival=Pose.WAVE;
            animateCompanion(sx,sy,tx,ty,false);
        }
    }
    private void hide(){
        clearGuideMarker();
        finishOverlayChat();
        if(miniChat!=null)miniChat.close();
        stopMic();cancelPick();visible=false;dragging=false;clearCloudTask.run();
        if(mouse==null||reduced()){dropMouse();stopSelf();return;}
        stopMovement();
        if(mouse.look==CompanionLook.JARVIS){animateOrbLifecycle(false,params.y);state("The orb is fading…");return;}
        Rect r=safe();int x=params.x,y=params.y;
        int endX=direction<0?r.left-params.width:r.right;
        walking=true;travelPose=Pose.WALK;
        animateCompanion(x,y,endX,y,true);
        state("Friday is heading off…");
    }
    private void animateOrbLifecycle(boolean entering,int targetY){
        final Mouse orb=mouse;
        if(orb==null)return;
        walking=true;travelPose=entering?Pose.PROUD:Pose.SLEEP;
        ValueAnimator effect=ValueAnimator.ofFloat(0,1);
        movement=effect;
        final int startY=params.y;
        effect.setDuration(entering?830:490);
        effect.setInterpolator(new android.view.animation.LinearInterpolator());
        effect.addUpdateListener(a->{
            if(mouse!=orb||movement!=effect)return;
            float t=(float)a.getAnimatedValue();
            boolean still=reduced();
            orb.lifeScale=still?1:OrbLifecycle.scale(t,entering);
            orb.lifeAlpha=still?1:OrbLifecycle.opacity(t,entering);
            orb.lifeFlare=still?0:OrbLifecycle.flare(t,entering);
            orb.lifeSweep=OrbLifecycle.sweep(t,entering);
            orb.setAlpha(petOpacity()*orb.lifeAlpha);
            if(entering){
                float eased=still?1:1-(1-t)*(1-t)*(1-t);
                params.y=startY+Math.round((targetY-startY)*eased);
                try{windows.updateViewLayout(orb,params);}catch(RuntimeException e){stopMovement();dropMouse();stopSelf();return;}
            }
            orb.invalidate();
        });
        effect.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator animation){
                if(movement!=effect||mouse!=orb)return;
                movement=null;walking=false;
                if(!entering){dropMouse();stopSelf();return;}
                orb.lifeScale=orb.lifeAlpha=1f;orb.lifeFlare=0f;
                orb.setAlpha(petOpacity());orb.invalidate();
            }
        });
        effect.start();
    }
    private int oppositeLane(int here,int min,int max){
        if(max<=min)return min;
        int mid=min+(max-min)/2,band=Math.max(0,(max-min)/5);
        return here<=mid?between(max-band,max):between(min,min+band);
    }
    private EmoRoute walkingRoute(int x,int y,int endX,int endY){
        Rect area=safe();
        float bend=(random.nextBoolean()?1:-1)*dp(86);
        return new EmoRoute(x,y,endX,endY,area.left,area.top,
            Math.max(area.left,area.right-params.width),Math.max(area.top,area.bottom-params.height),bend);
    }
    private void exploreScreen(){
        if(!visible||walking||mouse==null||params==null||startingMic||listening||thinking||
            speaking||capturingScreen||pointApproval||targetPicker!=null||fullChatBusy())return;
        if(reduced()){reply("Reduced Motion is on. Use Move here to choose a spot without animation.");return;}
        Rect area=safe();int x=params.x,y=params.y;
        int targetX=oppositeLane(x,area.left,area.right-params.width);
        int targetY=oppositeLane(y,area.top,area.bottom-params.height);
        if(x==targetX&&y==targetY)return;
        clearGuideMarker();touch();
        if(miniChat!=null)miniChat.close();
        direction=targetX<x?-1:1;walking=true;travelPose=Pose.WALK;nextArrival=Pose.WAVE;
        animate(x,y,targetX,targetY,Math.max(920,Math.min(1850,Math.round((float)Math.hypot(targetX-x,targetY-y)*1.3f))));
    }
    private void animateCompanion(int x,int y,int endX,int endY,boolean leaving){
        final Mouse robot=mouse;
        final int heading=direction;
        float distance=Math.abs(endX-x);
        float peek=distance<1?.5f:Math.min(.64f,params.width*.69f/distance);
        ValueAnimator steps=ValueAnimator.ofFloat(0,1);
        movement=steps;steps.setDuration(leaving?1050:1370);
        steps.setInterpolator(new android.view.animation.LinearInterpolator());
        steps.addUpdateListener(a->{
            if(mouse!=robot||movement!=steps)return;
            float t=(float)a.getAnimatedValue();
            boolean pause=EmoEntrance.pause(t,leaving);
            travelPose=pause?Pose.SHY:Pose.WALK;
            direction=leaving&&pause?-heading:heading;
            float progress=EmoEntrance.position(t,leaving,peek);
            params.x=x+Math.round((endX-x)*progress);
            params.y=y;
            try{windows.updateViewLayout(robot,params);robot.invalidate();}
            catch(RuntimeException error){stopMovement();dropMouse();dropCloud();visible=false;stopSelf();}
        });
        steps.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator a){
                if(movement!=steps||mouse!=robot)return;
                movement=null;walking=false;direction=heading;
                if(leaving){dropMouse();stopSelf();return;}
                react(Pose.WAVE,560);
            }
        });
        steps.start();
    }
    private void animate(int x,int y,int endX,int endY,long ms){
        final EmoRoute route=walkingRoute(x,y,endX,endY);
        ValueAnimator move=ValueAnimator.ofFloat(0,1);
        movement=move;move.setDuration(ms);
        move.setInterpolator(t->1-(1-t)*(1-t)*(1+.35f*t));
        move.addUpdateListener(a->{
            if(mouse==null||movement!=move)return;
            float p=(float)a.getAnimatedValue();
            params.x=route.x(p);
            params.y=route.y(p);
            try{windows.updateViewLayout(mouse,params);if(cloud!=null)placeCloud(false);}catch(RuntimeException e){
                stopMovement();dropMouse();dropCloud();visible=false;
                stopSelf();
            }
        });
        move.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator v){
                if(movement!=move)return;
                movement=null;walking=false;touch();
                react(nextArrival,nextArrival==Pose.SKID?560:640);
                nextArrival=Pose.WAVE;
            }
        });
        move.start();
    }
    private void stopMovement(){ValueAnimator old=movement;movement=null;if(old!=null)old.cancel();walking=false;}
    private void dropMouse(){if(mouse!=null){try{windows.removeViewImmediate(mouse);}catch(RuntimeException ignored){}mouse=null;}}
    private final Runnable heartbeat=new Runnable(){
        public void run(){
            if(closed)return;
            if(guidePointer!=null&&isGuideLocked())clearGuideMarker();
            if(visible){
                boolean occupied=walking||floatingImagePickerPending()||guidePointer!=null||targetPicker!=null||pointApproval||capturingScreen||thinking||fullChatBusy()||speaking||listening||startingMic;
                if(occupied)touch();
                else if(IdleTimeout.elapsed(SystemClock.elapsedRealtime(),lastActivity,
                    prefs.getInt(IdleTimeout.KEY,IdleTimeout.DEFAULT)))hide();
            }
            if(mouse!=null){
                if(visible&&!walking)mouse.setLook(selectedLook());
                mouse.setAlpha(petOpacity()*mouse.lifeAlpha);
                if(!captions())dropCloud();
                else if(visible&&cloud==null&&!cloudText.isEmpty()&&(cloudUntil==0||SystemClock.uptimeMillis()<cloudUntil))placeCloud(true);
                if(speaking&&rangeAt==0&&speechPages.size()>1)
                    showSpeechPage((int)Math.max(0,(SystemClock.uptimeMillis()-replyStart-550)*.012f));
                if(reduced())mouse.invalidate();
            }
            if(miniChat!=null&&miniChat.visible()){
                boolean waiting=fullChatBusy();
                if(miniChat.fullCheck(waiting)){miniChat.busy(thinking||waiting);refreshMiniChat();}
            }
            ui.postDelayed(this,mouse==null?400:100);
        }
    };
    private void openMiniChat(){
        if(!visible||walking||startingMic||listening||capturingScreen||miniChat==null||targetPicker!=null)return;
        clearGuideMarker();touch();
        Rect anchor=params==null?null:new Rect(params.x,params.y,params.x+params.width,params.y+params.height);
        try{miniChat.busy(thinking||fullChatBusy());miniChat.show(anchor);refreshMiniChat();}
        catch(RuntimeException e){hint("Couldn’t open the mini chat over this app.");}
    }
    private boolean floatingImagePickerPending(){
        return SharedImagePolicy.pickerKeepsChat(pickerChat,overlayChat,pickerOpened,SystemClock.elapsedRealtime());
    }
    private void chooseFloatingImage(){
        if(!visible||overlayChat==null||floatingImagePickerPending())return;
        if(startingMic||listening||thinking||fullChatBusy()||capturingScreen||pointApproval){
            hint("Wait for the current action to finish.");return;
        }
        touch();pickerChat=overlayChat;pickerOpened=SystemClock.elapsedRealtime();
        try{
            startActivity(FloatingImageActivity.launch(this,overlayChat));
            if(miniChat!=null)miniChat.close();
        }catch(RuntimeException e){
            releaseFloatingImagePicker(pickerChat);
            hint("Couldn’t open the image picker.");
        }
    }
    void releaseFloatingImagePicker(String chat){
        if(chat==null||!chat.equals(pickerChat))return;
        pickerChat=null;
        if(chat.equals(overlayChat))touch();
    }
    private boolean clearCurrentImage(){
        if(!visible||overlayChat==null||thinking||fullChatBusy()||capturingScreen){
            hint("Wait for the current reply or capture first.");return false;
        }
        ImageHold.clear(PetService.this);touch();
        return true;
    }
    private void markCurrentScreenshot(){
        Bitmap screenshot=ImageHold.snapshot(PetService.this);
        if(screenshot==null){hint("No screenshot in this chat. Try Capture & mark screen.");return;}
        openFloatingMarkup(screenshot);
    }
    boolean openSharedMarkup(String expectedChat,Bitmap source){
        if(expectedChat==null||!expectedChat.equals(overlayChat)||!visible||closed||walking||
            listening||startingMic||thinking||fullChatBusy()||capturingScreen||pointApproval||targetPicker!=null)return false;
        try{
            Bitmap copy=source.copy(Bitmap.Config.ARGB_8888,false);
            return copy!=null&&openFloatingMarkup(copy);
        }catch(RuntimeException|OutOfMemoryError e){return false;}
    }
    private boolean openFloatingMarkup(Bitmap screenshot){
        if(!visible||overlayChat==null||miniChat==null){screenshot.recycle();return false;}
        String chat=overlayChat;touch();
        Rect anchor=params==null?null:new Rect(params.x,params.y,params.x+params.width,params.y+params.height);
        FloatingMarkup panel=null;
        try{
            miniChat.show(anchor,false);
            panel=new FloatingMarkup(this,screenshot,this::touch,miniChat::endInline,image->{
                if(!visible||!Objects.equals(chat,overlayChat)||thinking||listening||startingMic||fullChatBusy()||capturingScreen)return false;
                ImageHold.supply(PetService.this,image);touch();miniChat.endInline();
                hint("Marked screenshot attached. Ask me about it in this chat.");
                return true;
            });
            miniChat.showInline(panel);return true;
        }catch(RuntimeException|OutOfMemoryError e){
            if(panel!=null)panel.discard();else screenshot.recycle();
            hint("Couldn’t open the screenshot editor.");return false;
        }
    }
    private void openOrbTools(String name,boolean showTools){openOrbTools(name,showTools,false);}
    private void openOrbTools(String name,boolean showTools,boolean workflow){openOrbTools(name,showTools,workflow,null,null);}
    private void openOrbTools(String name,boolean showTools,boolean workflow,MessageRoute.Decision routed,String original){
        if(!visible||startingMic||listening||capturingScreen||miniChat==null||targetPicker!=null)return;
        clearGuideMarker();touch();
        Rect anchor=params==null?null:new Rect(params.x,params.y,params.x+params.width,params.y+params.height);
        try{
            miniChat.show(anchor,false);
            OrbRoutines panel=new OrbRoutines(this,miniChat,this::touch,this::requestScreen,this::chooseFloatingImage,this::requestMarkedScreen,this::markCurrentScreenshot,this::clearCurrentImage,message->{
                archive(overlayChat,false,message);
                hint(message);
            });
            final String workflowChat=overlayChat;
            panel.enableAdvancedTools(intent->{
                if(!visible||isGuideLocked()||!Objects.equals(workflowChat,overlayChat))return;
                try{startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    if(miniChat!=null)miniChat.close();}
                catch(RuntimeException unavailable){hint("Open the tool from the app dashboard.");}
            });
            panel.enableToolkit(()->{
                if(!visible||isGuideLocked()||!Objects.equals(workflowChat,overlayChat))return;
                try{startActivity(ToolkitActivity.launch(this).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    if(miniChat!=null)miniChat.close();}
                catch(RuntimeException unavailable){hint("Open Toolbox from the app dashboard.");}
            });
            panel.enablePocketTools(raw->{
                if(!isGuideLocked()&&Objects.equals(workflowChat,overlayChat))handleTyped(raw);
            });
            panel.enableCallReview(contact->Objects.equals(workflowChat,overlayChat)&&openContactReview(contact));
            panel.enableWorkflows(()->visible&&!closed&&!isGuideLocked()&&Objects.equals(workflowChat,overlayChat),
                (request,done)->{
                    if(!GemmaModel.installed(this)){done.accept(null);return;}
                    Context scope=ProfileScope.pin(this);
                    brain.execute(()->{
                        String planned=null;
                        try{planned=GemmaBrain.workflowDraft(scope,request);}
                        catch(Exception|OutOfMemoryError|LinkageError ignored){}
                        final String draft=planned;
                        post(()->{if(Objects.equals(workflowChat,overlayChat)&&visible)done.accept(draft);});
                    });
                });
            if(routed!=null&&routed.kind==MessageRoute.Kind.WORKFLOW_REVIEW){panel.offerWorkflow(routed.workflowSteps);return;}
            if(showTools)panel.tools();else if(workflow)panel.editWorkflow("");
            else if(name==null)panel.library();else panel.open(name);
        }catch(RuntimeException e){hint("Couldn’t open routines over this app.");}
    }
    private boolean openContactReview(ContactCommand contact){
        if(!visible||closed||isGuideLocked())return false;
        try{
            startActivity(ContactDialActivity.launch(this,contact));
            if(miniChat!=null)miniChat.close();
            return true;
        }catch(RuntimeException e){return false;}
    }
    private void handleTyped(String raw){
        if(miniChat==null||!visible)return;
        if(startingMic||listening||thinking||fullChatBusy()||capturingScreen){
            hint("Wait for the current recording or reply to finish.");return;
        }
        if(speaking){if(tts!=null)tts.stop();finishVoice();}
        clearCloudTask.run();
        typedCommand=true;
        try{handle(raw);}finally{typedCommand=false;}
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration configuration){
        super.onConfigurationChanged(configuration);clearGuideMarker();if(miniChat!=null)miniChat.reclamp();
        if(mouse!=null&&params!=null&&walking){
            stopMovement();
            if(!visible){dropMouse();stopSelf();return;}
            Rect area=safe();
            params.x=Math.max(area.left,Math.min(area.right-params.width,params.x));
            params.y=Math.max(area.top,Math.min(area.bottom-params.height,params.y));
            try{windows.updateViewLayout(mouse,params);}catch(RuntimeException ignored){}
        }
    }
    private void requestPointTap(TapPoint point){
        final boolean asText=typedCommand;
        PointTapService.request(point,()->{
            pointApproval=true;touch();
            if(miniChat!=null)miniChat.close();
            if(speaking){if(tts!=null)tts.stop();finishVoice();}
            clearCloudTask.run();
            if(mouse!=null)mouse.setVisibility(View.INVISIBLE);
        },status->{
            boolean hidden=pointApproval;pointApproval=false;
            if(closed||!visible)return;
            touch();
            if(hidden&&mouse!=null)mouse.setVisibility(View.VISIBLE);
            archive(overlayChat,false,status);
            if(hidden||!asText)hint(status);
        });
    }
    private void handle(String raw){
        listening=false;
        if(!visible||raw.isEmpty())return;
        if(OpenRouterCloud.looksCredential(raw)){
            nextArchiveTurn=null;hint("That looks like a secret. Enter API keys only in Dashboard → Cloud models.");return;
        }
        if(AgentAndroidChat.enabled(this)){
            if(!hasModel()){nextArchiveTurn=null;hint("Import Gemma 4 E2B first.");return;}
            Bitmap image=ImageHold.snapshot(this);
            if(ImageHold.hasImage(this)&&image==null){nextArchiveTurn=null;hint(AgentAndroidChat.IMAGE_UNAVAILABLE);return;}
            archiveRequest(raw);touch();askLocal(raw,image,typedCommand,true);return;
        }
        if(MessageRoute.unavailableProvider(raw)){
            nextArchiveTurn=null;hint("Only OpenRouter Free is available for cloud replies. Nothing was sent.");return;
        }
        MessageRoute.Decision route=GraphMessageRouter.pick(raw,CloudKeyVault.canOffer(this,raw),ImageHold.hasImage(this));
        if(route.kind==MessageRoute.Kind.CLOUD_REPLY){
            if(!isGuideLocked()&&!ImageHold.hasImage(this)){
                archiveRequest(raw);askCloud(raw,route.cloudText,typedCommand,overlayChat);
            }
            return;
        }
        if(MessageRoute.explicit(raw)){
            nextArchiveTurn=null;
            hint("OpenRouter couldn’t use that request. Check your key and remove images or private details. Nothing was sent.");
            return;
        }
        if(route.kind==MessageRoute.Kind.WORKFLOW_REVIEW){
            archiveRequest(raw);
            openOrbTools(null,false,false,route,raw);
            return;
        }
        if(MessageRoute.looksMixed(raw)){
            archiveRequest(raw);reply("I couldn’t make a supported plan for all those actions. Nothing ran. Split the request or use Plan a workflow.");
            return;
        }
        String memory=ControlledMemory.answer(this,raw);
        if(memory!=null){nextArchiveTurn=null;deliverMemory(memory);return;}
        archiveRequest(raw);
        touch();
        PocketTools tool=PocketTools.parse(raw);
        if(tool!=null&&tool.kind==PocketTools.Kind.STATUS){reply(PhoneStatus.read(this));return;}
        if(NativeClockCommand.parse(raw)!=null){
            try{startActivity(NativeClockActivity.launch(this,raw));}
            catch(RuntimeException e){hint("Open the phone Clock action in the Dashboard.");}
            return;
        }
        String goal=GuideTarget.request(raw);
        if(goal!=null){
            if(goal.isEmpty())reply("Tell me what you’re looking for. Try Guide me to Wi-Fi.");
            else requestScreen(goal);
            return;
        }
        String routine=RoutineSpec.request(raw);
        if(routine!=null){openOrbTools(routine,false);return;}
        String cmd=VoiceIntent.normalize(raw);
        if(cmd.equals("plan a workflow")||cmd.equals("open workflow planner")){openOrbTools(null,false,true);return;}
        if(cmd.equals("teach a routine")||cmd.equals("teach routine")||cmd.equals("show routines")){
            openOrbTools(null,false);return;
        }
        if(cmd.equals("capture and mark screen")||cmd.equals("take a screenshot to mark")||
            cmd.equals("take a screenshot")||cmd.equals("take screenshot")||cmd.equals("capture screenshot")){
            requestMarkedScreen();return;
        }
        if(cmd.equals("mark current screenshot")||cmd.equals("mark the screenshot")){
            markCurrentScreenshot();return;
        }
        if(cmd.equals("describe this screen")){
            requestScreen();return;
        }
        if(cmd.equals("circle and ask")||cmd.equals("circle ask")){
            try{if(miniChat!=null)miniChat.close();startActivity(CircleAskActivity.launch(this));}
            catch(RuntimeException e){hint("Open Circle & Ask from the Dashboard.");}
            return;
        }
        if(cmd.equals("go away")||cmd.equals("hide")||cmd.equals("go to sleep")||cmd.equals("bye jerry")||cmd.equals("bye jarvis")||cmd.equals("bye emo")||cmd.equals("bye friday")){hide();return;}
        if(cmd.equals("stop")||cmd.equals("stop talking")){if(tts!=null)tts.stop();finishVoice();return;}
        if(cmd.equals("pause listening")){
            HeyJarvisService.stop(this);
            state("Wake listening paused");
            stopSelf();return;
        }
        TapPoint point=TapPoint.parse(raw);
        if(point!=null){requestPointTap(point);return;}
        if(cmd.startsWith("tap at ")||cmd.startsWith("click at ")){
            reply("Give two screen coordinates in pixels, for example Tap at 300 500.");return;
        }
        ContactCommand contact=ContactCommand.parse(raw);
        switch(contact.kind){
            case INVALID:reply("Give an ordinary phone number or a contact name.");return;
            case NUMBER:case NAME:
                if(openContactReview(contact))reply("Review the exact contact or number and confirm to call. No call was placed yet.");
                else reply("Couldn’t open Android’s contact and dial controls.");
                return;
            default:break;
        }
        if(runDotHandoff(DotHandoff.parse(raw)))return;
        if(runJournal(raw,cmd))return;
        if(runExtra(AssistantExtras.parse(raw)))return;
        if(runTimer(TimerBook.parse(raw)))return;
        if(runSkill(LocalSkills.pick(raw)))return;
        if(cmd.startsWith("timer ")||cmd.startsWith("countdown ")){
            int secs=VoiceIntent.timerSeconds(cmd);
            if(secs>0)startTimer("Timer",secs,false,false);
            else reply("Try saying Set a pasta timer for five minutes.");
            return;
        }
        if(cmd.equals("what time is it")||cmd.equals("tell me the time")||cmd.equals("time")){
            reply("It’s "+DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date())+".");return;
        }
        if(cmd.equals("explore the screen")||cmd.equals("explore screen")){exploreScreen();return;}
        if(cmd.equals("move here")||cmd.equals("move to a spot")||cmd.equals("let me pick a spot")){chooseLanding();return;}
        if(cmd.equals("go home")||cmd.equals("open home screen")){launchSystem(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),"home screen");return;}
        if(DeviceControls.run(this,raw,this::reply))return;
        if(cmd.startsWith("open ")||cmd.startsWith("launch ")||cmd.startsWith("start the app ")){
            int cut=cmd.startsWith("open ")?5:cmd.startsWith("launch ")?7:14;
            openApp(cmd.substring(cut));return;
        }
        if(cmd.startsWith("do a ")||cmd.startsWith("do the ")||cmd.startsWith("show me the ")){
            int cut=cmd.startsWith("do a ")?5:cmd.startsWith("do the ")?7:12;
            Pose preview=JerryMotion.asked(cmd.substring(cut));
            if(preview!=null){react(preview,1800);return;}
        }
        if(cmd.equals("help")||cmd.equals("what can you do")){
            reply("I can open apps and Android settings, adjust media volume, set timers, or save notes. Try Start a focus timer or Open Bluetooth settings.");return;
        }
        if(!hasModel()){
            reply("That needs an offline model. You can import one in Friday’s settings, or ask me for a timer, a note, or the time.");return;
        }
        askLocal(raw,ImageHold.snapshot(PetService.this));
    }
    private boolean runDotHandoff(DotHandoff.Command action){
        if(action.kind==DotHandoff.Kind.NONE)return false;
        String saved=DotDraftStore.draft(this);
        if(action.kind!=DotHandoff.Kind.OPEN){
            if(action.text.isEmpty()){
                reply("Say Ask my Dot to, then the task. Or say Open my Dot draft.");
                return true;
            }
            if(action.kind==DotHandoff.Kind.NEW&&!saved.isEmpty()){
                reply("You already have a Dot draft. Say Open my Dot draft, Add to my Dot draft, or Replace my Dot draft with.");
                return true;
            }
            if(action.kind==DotHandoff.Kind.APPEND&&saved.isEmpty()){
                reply("There’s no draft yet. Say Ask my Dot to, then the task.");
                return true;
            }
            String value=DotHandoff.append(action.kind==DotHandoff.Kind.APPEND?saved:"",action.text);
            if(value==null){reply("The draft is full. Your earlier text is unchanged.");return true;}
            if(!DotDraftStore.save(this,value)){reply("I couldn’t save the draft. Nothing was sent.");return true;}
        }
        try{
            startActivity(new Intent(this,DotHandoffActivity.class).putExtra(ProfileScope.EXTRA,profile().value).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
            hide();
        }catch(RuntimeException e){reply("Open Dot handoff in Friday’s app to review it. Nothing was sent.");}
        return true;
    }
    private boolean hasModel(){return GemmaModel.installed(this);}
    private void askCloud(String original,String exactText,boolean textOnly,String chatId){
        if(!hasModel()){routeReply(textOnly,"Import Gemma 4 E2B first so it can finish your reply.");return;}
        final Context scope=ProfileScope.pin(this);
        thinking=true;touch();
        if(miniChat!=null)miniChat.busy(true);
        if(!textOnly)cloud("THINKING",OpenRouterCloud.LABEL+" · cloud",0);
        brain.execute(()->{
            OpenRouterCloud.Result result=CloudKeyVault.canOffer(scope,original)
                ?OpenRouterCloud.send(CloudKeyVault.load(scope),exactText,false):null;
            String polished=null;
            if(result!=null&&result.ok())try{
                polished=CompanionConsultation.polishCloud(scope,exactText,result);
            }catch(Exception|LinkageError|OutOfMemoryError ignored){}
            final String answer=polished;
            post(()->{
                thinking=false;if(miniChat!=null)miniChat.busy(false);
                if(!visible||closed||!Objects.equals(chatId,overlayChat))return;
                routeReply(textOnly,result==null?"Cloud routing was switched off. Nothing was sent.":
                    !result.ok()?result.error:answer==null||answer.isEmpty()?
                    "Gemma couldn’t finish a clean reply. Try rephrasing.":answer);
            });
        });
    }
    private void askLocal(String question,Bitmap image){askLocal(question,image,typedCommand);}
    private void askLocal(String question,Bitmap image,boolean textOnly){askLocal(question,image,textOnly,false);}
    private void askLocal(String question,Bitmap image,boolean textOnly,boolean agentPreview){
        final String chatId=overlayChat;
        thinking=true;
        if(miniChat!=null)miniChat.busy(true);
        if(!textOnly)cloud("THINKING","Gemma 4 E2B · on device",0);
        final String earlier=savedEarlier;
        final Context scope=ProfileScope.pin(this);
        final long imageVersion=ImageHold.version(PetService.this);
        brain.execute(()->{
            try{
                AgentAndroidChat.Reply result=agentPreview?AgentAndroidChat.reply(scope,question,earlier,
                    ()->chatId!=null&&Objects.equals(chatId,overlayChat)&&!isGuideLocked(),
                    request->AgentActionReview.action(this,ui,true,request,()->visible&&!closed&&
                        Objects.equals(chatId,overlayChat)&&!isGuideLocked()&&AgentAndroidChat.enabled(scope)),
                    request->ui.post(()->PetService.requestAgentScreen(scope,chatId,request)),
                    textOnly?new AgentCloudGate(this,ui,true,()->Objects.equals(chatId,overlayChat)):null,image):null;
                String answer=result!=null?result.getAnswer():
                    CompanionConsultation.reply(scope,question,earlier,image,
                    ()->chatId!=null&&Objects.equals(chatId,overlayChat)&&!ImageHold.hasImage(scope));
                post(()->{
                    thinking=false;if(miniChat!=null)miniChat.busy(false);
                    if(image!=null&&imageVersion!=ImageHold.version(PetService.this))return;
                    if(!Objects.equals(chatId,overlayChat))return;
                    if(answer==null||answer.trim().isEmpty()){routeReply(textOnly,"I couldn’t make an offline reply.");return;}
                    dialogue.addTurn(question,answer.trim());
                    routeReply(textOnly,answer.trim(),result==null?0:result.getActivityFlags());
                });
            }catch(Exception|LinkageError|OutOfMemoryError e){post(()->{
                thinking=false;if(miniChat!=null)miniChat.busy(false);
                if(!Objects.equals(chatId,overlayChat)||(image!=null&&imageVersion!=ImageHold.version(PetService.this)))return;
                react(Pose.CONCERN,1200);
                routeReply(textOnly,"Gemma couldn’t finish on this device. Try again.");
            });}
            finally{if(image!=null&&!image.isRecycled())image.recycle();}
        });
    }
    private boolean runExtra(AssistantExtras.Request r){
        switch(r.kind){
            case REPEAT:
                String last=dialogue.lastReply();
                reply(last.isEmpty()?"I haven’t answered anything in this session yet.":last);
                return true;
            case CLEAR:
                if(miniChat!=null)miniChat.clear();
                if(overlayChat!=null)try{ChatArchive.clearMessages(this,overlayChat);}catch(RuntimeException e){archiveWarning();}
                dialogue.clear();
                reply("Cleared our conversation. Your saved notes are unchanged.");
                return true;
            case CALCULATE:
                reply(r.payload);return true;
            case CALENDAR:
                Intent event=new Intent(Intent.ACTION_INSERT,android.provider.CalendarContract.Events.CONTENT_URI)
                    .putExtra(android.provider.CalendarContract.Events.TITLE,r.payload);
                openReview(event,"Calendar draft opened. Nothing sent or saved by Friday.","No calendar app could open the draft.");
                return true;
            case DRAFT:
                Intent share=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,r.payload);
                openReview(Intent.createChooser(share,"Review or share this draft"),"Draft ready. You choose what to do with it.","This phone couldn’t open the share screen.");
                return true;
            case IMAGE:
                if(!hasModel()){reply("Import an offline vision model before asking about an image.");return true;}
                describeScreen(r.payload);return true;
            default:return false;
        }
    }
    private void openReview(Intent intent,String opened,String failed){
        try{startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));reply(opened);}
        catch(RuntimeException e){reply(failed);}
    }
    private boolean runJournal(String raw,String cmd){
        String query=VoiceJournal.query(raw);
        if(query!=null){
            List<VoiceJournal.Note> hits=VoiceJournal.find(JournalStore.read(this),query);
            if(hits.isEmpty())reply("I couldn’t find a saved note about "+query+".");
            else if(hits.size()==1)reply(hits.get(0).text);
            else reply("I found "+hits.size()+" notes. The newest says: "+hits.get(0).text);
            return true;
        }
        String note=VoiceJournal.saveText(raw);
        if(note!=null){
            if(note.isEmpty())reply("Try saying Take a note, followed by what you want to save.");
            else if(JournalStore.add(this,note))reply("Saved to your voice notes.");
            else reply("I couldn’t save that note. If your journal is full, remove an old note in Friday’s app.");
            return true;
        }
        if(cmd.equals("read my note")||cmd.equals("what is my note")||cmd.equals("read my last note")||cmd.equals("read my latest note")){
            List<VoiceJournal.Note> notes=JournalStore.read(this);
            reply(notes.isEmpty()?"You haven’t saved a note yet.":notes.get(0).text);
            return true;
        }
        if(cmd.equals("show my notes")||cmd.equals("read my notes")||cmd.equals("list my notes")){
            List<VoiceJournal.Note> notes=JournalStore.read(this);
            if(notes.isEmpty())reply("You haven’t saved any notes.");
            else reply("You have "+notes.size()+" saved "+(notes.size()==1?"note":"notes")+". The latest says: "+notes.get(0).text);
            return true;
        }
        return false;
    }
    private void refreshTimers(){
        ui.removeCallbacks(localTimer);
        TimerBell.fireIfDue(this);
        long next=TimerBook.next(TimerBell.read(this));
        if(next!=Long.MAX_VALUE)ui.postDelayed(localTimer,Math.max(30,next-SystemClock.elapsedRealtime()));
    }
    private void startTimer(String title,int seconds,boolean focus,boolean reminder){
        refreshTimers();
        if(TimerBook.key(title).isEmpty())title="Timer";
        List<TimerBook.Entry> running=TimerBell.read(this);
        if(TimerBook.lookup(running,title)!=null){
            reply("There’s already a timer or reminder named "+title+". Cancel it first or use another name.");
            return;
        }
        if(!TimerBell.set(this,title,seconds,focus,reminder)){
            reply("I couldn’t set that timer. You can have up to "+TimerBook.MAX+" running at once.");
            return;
        }
        refreshTimers();
        String time=TimerBook.remaining(seconds*1000L);
        reply(reminder?"I’ll remind you to "+title+" in "+time+".":(focus?"Focus session":title.equals("Timer")?"Timer":title+" timer")+" set for "+time+".");
    }
    private boolean runTimer(TimerBook.Action action){
        switch(action.kind){
            case START:case REMIND:
                if(action.seconds<1)reply("Try Set a pasta timer for five minutes, or Remind me in ten minutes to check the oven.");
                else startTimer(action.name,action.seconds,false,action.kind==TimerBook.Kind.REMIND);
                return true;
            case LIST:case STATUS:case CANCEL:
                refreshTimers();
                List<TimerBook.Entry> entries=TimerBell.read(this);
                if(entries.isEmpty()){reply("There are no timers or reminders running.");return true;}
                if(action.kind==TimerBook.Kind.LIST){
                    ArrayList<String> lines=new ArrayList<>();
                    for(TimerBook.Entry e:entries)lines.add(e.title+": "+TimerBook.remaining(e.due-SystemClock.elapsedRealtime()));
                    reply(String.join(". ",lines)+".");return true;
                }
                TimerBook.Entry match=TimerBook.lookup(entries,action.name);
                if(match==null){
                    reply(action.name.isEmpty()?"Which timer? Say List my timers to hear their names.":"I couldn’t find a timer or reminder named "+action.name+".");return true;
                }
                if(action.kind==TimerBook.Kind.STATUS)
                    reply(match.title+" has "+TimerBook.remaining(match.due-SystemClock.elapsedRealtime())+" left.");
                else{
                    boolean cancelled=TimerBell.cancel(this,match.title);
                    refreshTimers();reply(cancelled?"Canceled "+match.title+".":"Couldn’t cancel "+match.title+".");
                }
                return true;
            default:return false;
        }
    }
    private List<String> checklist(){
        ArrayList<String> items=new ArrayList<>();
        try{
            org.json.JSONArray json=new org.json.JSONArray(prefs.getString("checklist","[]"));
            for(int i=0;i<Math.min(json.length(),25);i++){
                String value=json.optString(i,"");if(!value.isEmpty())items.add(value);
            }
        }catch(org.json.JSONException ignored){}
        return items;
    }
    private void writeChecklist(List<String> items){
        prefs.edit().putString("checklist",new org.json.JSONArray(items).toString()).apply();
    }
    private boolean runSkill(LocalSkills.Choice skill){
        switch(skill.kind){
            case DATE:
                reply("Today is "+DateFormat.getDateInstance(DateFormat.FULL).format(new Date())+".");return true;
            case BATTERY:
                BatteryManager battery=getSystemService(BatteryManager.class);
                int percentage=battery==null?-1:battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                reply(percentage>=0&&percentage<=100?"Your battery is at "+percentage+" percent.":"I couldn’t read your battery level.");return true;
            case FOCUS:
                if(skill.seconds<1)reply("Try saying Start a focus timer for twenty five minutes.");
                else startTimer("Focus",skill.seconds,true,false);
                return true;
            case ADD_ITEM:{
                List<String> items=checklist();
                if(VoiceIntent.normalize(skill.item).isEmpty())reply("What should I add? Try Add milk to my checklist.");
                else if(LocalSkills.itemIndex(items,skill.item)>=0)reply(skill.item+" is already on your checklist.");
                else if(items.size()>=25)reply("Your checklist is full. Check off an item first.");
                else {items.add(skill.item);writeChecklist(items);reply("Added "+skill.item+" to your checklist.");}
                return true;
            }
            case SHOW_LIST:{
                List<String> items=checklist();
                if(items.isEmpty())reply("Your checklist is empty.");
                else{
                    List<String> first=items.subList(0,Math.min(7,items.size()));
                    String other=items.size()>first.size()?". And "+(items.size()-first.size())+" more; the full list is in Friday’s settings.":".";
                    reply("On your checklist: "+String.join(", ",first)+other);
                }
                return true;
            }
            case CHECK_OFF:{
                List<String> items=checklist();int index=LocalSkills.itemIndex(items,skill.item);
                if(index<0)reply("I couldn’t find "+skill.item+" on your checklist.");
                else {String removed=items.remove(index);writeChecklist(items);reply("Checked off "+removed+".");}
                return true;
            }
            default:return false;
        }
    }
    private void launchSystem(Intent intent,String label){
        try{
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            reply("Opening "+label+".");
        }catch(RuntimeException e){reply("I couldn’t open "+label+" on this phone.");}
    }
    private void openApp(String requested){
        String key=VoiceJournal.key(requested).replaceFirst("^(?:the )?app ","").replaceFirst("^the ","").replaceFirst(" app$","");
        switch(key){
            case "settings":launchSystem(new Intent(Settings.ACTION_SETTINGS),"Settings");return;
            case "wi fi":case "wifi":case "network settings":launchSystem(new Intent(Settings.ACTION_WIFI_SETTINGS),"Wi-Fi settings");return;
            case "bluetooth":case "bluetooth settings":launchSystem(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS),"Bluetooth settings");return;
            case "browser":case "default browser":
                launchSystem(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_BROWSER),"your browser");return;
            case "camera":
                launchSystem(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),"the camera");return;
            default:break;
        }
        Intent filter=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm=getPackageManager();
        List<AppMatch.Entry> available=new ArrayList<>();
        for(ResolveInfo app:pm.queryIntentActivities(filter,0)){
            if(app.activityInfo!=null)available.add(new AppMatch.Entry(app.loadLabel(pm).toString(),app.activityInfo.packageName));
        }
        AppMatch.Result match=AppMatch.find(key,available);
        if(match.kind==AppMatch.Kind.AMBIGUOUS){
            reply("I found more than one match: "+String.join(", ",match.names)+". Say the full app name.");return;
        }
        if(match.kind==AppMatch.Kind.FOUND){
            Intent launch=pm.getLaunchIntentForPackage(match.entry.pkg);
            if(launch!=null){launchSystem(launch,match.entry.name);return;}
        }
        reply("I couldn’t find that installed app. Try saying its name as it appears on your home screen.");
    }
    void refreshVoice(){if(tts!=null)try{chosenVoice=DeviceVoice.apply(this,tts);}catch(RuntimeException e){chosenVoice=null;}}
    void reloadVoiceEngine(){
        if(closed)return;
        if(speaking){if(tts!=null)tts.stop();finishVoice();}
        if(tts!=null)tts.shutdown();
        chosenVoice=null;chosen=false;
        loadVoice();
    }
    private void loadVoice(){loadVoice(VoiceEngineChoice.selected(this));}
    private void loadVoice(String engine){
        final int setup=++voiceSetup;
        tts=new TextToSpeech(this,code->post(()->{
            if(setup!=voiceSetup)return;
            if(code==TextToSpeech.SUCCESS&&tts!=null)refreshVoice();
            if(engine!=null&&(code!=TextToSpeech.SUCCESS||chosenVoice==null)){
                if(tts!=null)tts.shutdown();
                loadVoice(null);return;
            }
            chosen=true;
            if(code==TextToSpeech.SUCCESS&&tts!=null){
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                    @Override public void onStart(String id){
                        lipTrack.started(id,SystemClock.uptimeMillis());
                        post(()->{if(id.equals(utterance))touch();});
                    }
                    @Override public void onBeginSynthesis(String id,int rate,int format,int channels){
                        int bytes=format==android.media.AudioFormat.ENCODING_PCM_16BIT?2:format==android.media.AudioFormat.ENCODING_PCM_8BIT?1:format==android.media.AudioFormat.ENCODING_PCM_FLOAT?4:0;
                        lipTrack.format(id,rate,bytes,channels);
                    }
                    @Override public void onAudioAvailable(String id,byte[] audio){lipTrack.append(id,audio);}
                    @Override public void onDone(String id){done(id);}
                    @Override public void onStop(String id,boolean interrupted){done(id);}
                    @Override public void onError(String id){done(id);}
                    @Override public void onRangeStart(String id,int from,int end,int frame){
                        long mark=SystemClock.uptimeMillis();
                        lipTrack.range(id,from,end,frame,mark);
                        post(()->{
                            if(id.equals(utterance)&&from>=0&&from<line.length()){rangeAt=mark;showSpeechPage(from);}
                        });
                    }
                    void done(String id){post(()->{if(id.equals(utterance))finishVoice();});}
                });
            }
            if(!pending.isEmpty()){String message=pending;pending="";if(visible)speakReply(message);}
        }),engine);
    }
    private void deliverMemory(String message){
        touch();
        if(typedCommand){
            // For explicit memory reads, show facts transiently rather than insert a second saved copy.
            if(miniChat!=null)miniChat.close();
            cloud("SAVED MEMORY",message,12_000);
        }else speakReply(message);
    }
    private void reply(String message){routeReply(typedCommand,message);}
    private void routeReply(boolean textOnly,String message){routeReply(textOnly,message,0);}
    private void routeReply(boolean textOnly,String message,int activityFlags){
        touch();
        dialogue.rememberReply(message);
        archive(overlayChat,false,message,activityFlags);
        if(textOnly&&!TypedReplySpeech.enabled(this))return;
        speakReply(message);
    }
    private void speakReply(String message){
        if(!chosen){pending=message;return;}
        line=ChatSpeech.plain(message,TextToSpeech.getMaxSpeechInputLength());
        if(line.isEmpty())return;
        speechPages=CaptionText.split(line,132);speechPage=-1;rangeAt=0;replyStart=SystemClock.uptimeMillis();
        showSpeechPage(0);
        if(chosenVoice==null){
            cloud("Friday  ·  AUDIO UNAVAILABLE",speechPages.isEmpty()?message:speechPages.get(0).text,4700);
            react(Pose.CONCERN,1200);state("Install an offline Android voice for spoken replies");return;
        }
        utterance="jerry-"+(++voiceSeq);speaking=true;lipTrack.begin(utterance,line);
        if(tts.speak(line,TextToSpeech.QUEUE_FLUSH,null,utterance)==TextToSpeech.ERROR)finishVoice();
        else {ui.removeCallbacks(endVoice);ui.postDelayed(endVoice,Math.max(46_000,7500L+75L*line.length()));}
    }
    private void showSpeechPage(int charOffset){
        int next=CaptionText.index(speechPages,charOffset);
        if(next<0||next==speechPage)return;
        speechPage=next;
        String pageTag=speechPages.size()>1?"  ·  "+(next+1)+"/"+speechPages.size():"";
        cloud(profile().nameForUser()+pageTag,speechPages.get(next).text,0);
    }
    private void finishVoice(){
        ui.removeCallbacks(endVoice);speaking=false;utterance="";line="";lipTrack.begin("","");
        if(!cloudText.isEmpty())cloud(cloudTitle,cloudText,2100);
        touch();react(Pose.PROUD,650);
    }
    private class Mouse extends View{
        final EmoArt art=new EmoArt();
        final JarvisCore core=new JarvisCore();
        CompanionLook look;
        float lifeScale=1f,lifeAlpha=1f,lifeFlare,lifeSweep;
        final PetGesture gesture=new PetGesture();
        private int dragX,dragY;
        private float touchX,touchY;
        private long tapsCount;
        private int pointer=-1;
        private final Runnable due=()->{apply(gesture.advance(SystemClock.uptimeMillis()));arm();};
        private void arm(){
            ui.removeCallbacks(due);
            if(gesture.due()!=Long.MAX_VALUE)ui.postAtTime(due,gesture.due());
        }
        private void apply(PetGesture.Action action){
            if(action==PetGesture.Action.TALK_CANCEL){
                if(!closed&&!micLocked&&(startingMic||listening)){stopMic();clearCloudTask.run();state(IDLE_HINT);}
                return;
            }
            if(action==PetGesture.Action.TALK_STOP||action==PetGesture.Action.LOCK_STOP){finishCapture();return;}
            if(!visible||closed)return;
            switch(action){
                case REACT:if(!walking&&!listening&&!startingMic){react(JerryMotion.tap(tapsCount++),840);openMiniChat();}break;
                case TALK_START:requestMic(false);break;
                case LOCK_START:if(requestMic(true))gesture.lock(true);break;
                case SCREEN:requestScreen();break;
                case CLEAR:
                    ImageHold.clear(PetService.this);
                    if(speaking){if(tts!=null)tts.stop();finishVoice();}
                    hint("Screenshot context cleared.");
                    break;
                default:break;
            }
        }
        Mouse(){
            super(PetService.this);
            setLook(selectedLook());
            setClickable(true);setLongClickable(true);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        void setLook(CompanionLook next){
            if(look==next)return;
            look=next;
            setContentDescription(look.label+". Single tap to type. Hold to record. Double-tap for locked recording, tap to stop. Hold the second tap to capture. Triple-tap to clear the screenshot.");
            invalidate();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(!visible)return false;
            long when=e.getEventTime();
            int action=e.getActionMasked();
            switch(action){
                case MotionEvent.ACTION_DOWN:
                    clearGuideMarker();
                    pointer=e.getPointerId(0);touchX=e.getRawX();touchY=e.getRawY();
                    dragX=params.x;dragY=params.y;touch();apply(gesture.down(when));break;
                case MotionEvent.ACTION_MOVE:
                    if(pointer<0||e.getPointerId(0)!=pointer)break;
                    float dx=e.getRawX()-touchX,dy=e.getRawY()-touchY;
                    if(Math.hypot(dx,dy)>ViewConfiguration.get(PetService.this).getScaledTouchSlop()){
                        boolean movable=gesture.canDrag();
                        gesture.drag();
                        if(movable&&!walking&&!startingMic&&!listening&&!capturingScreen&&params!=null){
                            dragging=true;Rect area=safe();
                            params.x=Math.max(area.left,Math.min(area.right-params.width,dragX+Math.round(dx)));
                            params.y=Math.max(area.top,Math.min(area.bottom-params.height,dragY+Math.round(dy)));
                            try{windows.updateViewLayout(this,params);if(cloud!=null)placeCloud(false);}
                            catch(RuntimeException ignored){}
                            touch();
                        }
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    apply(gesture.advance(when));apply(gesture.up(when));pointer=-1;break;
                case MotionEvent.ACTION_CANCEL:case MotionEvent.ACTION_POINTER_DOWN:
                    apply(gesture.cancel());pointer=-1;break;
                case MotionEvent.ACTION_OUTSIDE:
                    if(guidePointer!=null)clearGuideMarker();
                    return false;
                default:break;
            }
            if(pointer==-1&&dragging){dragging=false;if(!listening&&!speaking)react(Pose.WAVE,420);}
            arm();return true;
        }
        @Override protected void onDetachedFromWindow(){
            ui.removeCallbacks(due);apply(gesture.cancel());super.onDetachedFromWindow();
        }
        @Override public boolean performAccessibilityAction(int action,Bundle args){
            if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK){
                if(micLocked)finishCapture();else openMiniChat();
                return true;
            }
            if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_LONG_CLICK){
                if(requestMic(true))gesture.lock(true);return true;
            }
            return super.performAccessibilityAction(action,args);
        }
        @Override protected void onDraw(android.graphics.Canvas c){
            long now=SystemClock.uptimeMillis();
            Pose current=walking?travelPose:JerryMotion.select(dragging,speaking,listening,thinking,false,false,reaction,reactionUntil,now);
            LipTrack.Frame speech=lipTrack.at(now);
            if(look==CompanionLook.JARVIS){
                int save=c.save();
                if(lifeScale!=1f)c.scale(lifeScale,lifeScale,getWidth()*.5f,getHeight()*.5f);
                core.setSpeechMotionStrength(prefs.getInt(ProfileScope.SPEECH_MOTION,OrbVoiceMotion.DEFAULT_STRENGTH));
                core.drawEnergy(c,getWidth(),getHeight(),now,current,direction,speech,reduced());
                c.restoreToCount(save);
                if(lifeFlare>0f&&!reduced())core.drawIgnition(c,getWidth(),getHeight(),lifeFlare,lifeSweep);
            }else art.drawEnergy(c,getWidth(),getHeight(),now,current,direction,speech,reduced());
            if(isShown()){if(reduced()&&!speaking)postInvalidateDelayed(100);else postInvalidateOnAnimation();}
        }
    }
    @Override public void onDestroy(){
        clearGuideMarker();
        closed=true;ready=false;
        if(active==this)active=null;
        finishOverlayChat();
        dialogue.clear();
        if(miniChat!=null){miniChat.clear();miniChat.close();}
        PointTapService.cancelPending();
        stopService(new Intent(this,ScreenCaptureService.class));
        stopMic();
        if(tts!=null){tts.stop();tts.shutdown();}
        brain.shutdownNow();ui.removeCallbacksAndMessages(null);cancelPick();stopMovement();dropCloud();dropMouse();
        status="Friday is tucked away";
        HeyJarvisService.orbClosed();
        super.onDestroy();
    }
}
