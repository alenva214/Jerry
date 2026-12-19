package com.jerry.pet;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.media.MediaPlayer;
import android.media.AudioAttributes;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;

/** Full, offline chat. Only the user's phone stores text; picked images are used once in RAM. */
public final class ChatActivity extends androidx.appcompat.app.AppCompatActivity implements ProfileScope.Owner {
    private CompanionLook look;
    @Override public CompanionLook profile(){return look==null?ProfileScope.selected(this):look;}
    private String assistant(){return profile().nameForUser();}
    private static final String EXTRA="com.jerry.pet.MANUAL_THREAD";
    private static final String IMAGE_NOTE="\n[Image attached; not saved]";
    private static final String PREF="manual_chat_open";
    private static final int PICK=74,EXPORT=75;
    private static final String PINNED="chat_pinned_v1";
    private static final String ARCHIVED="chat_archived_v1";
    private int INK,SURFACE,EDGE,WHITE,MUTED,GOLD,USER,ON_ACCENT;
    private static final int MAX_TEXT=2200;
    private static final ExecutorService BRAIN=Executors.newSingleThreadExecutor(r->new Thread(r,"Friday full chat"));
    private static final Set<String> BUSY=ConcurrentHashMap.newKeySet();
    private static final Map<String,String> FAILURES=new ConcurrentHashMap<>();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private LinearLayout messages,main;
    private FrameLayout screen,drawer;
    private ScrollView scroller;
    private TextView title,state,attachment,subtitle;
    private EditText composer;
    private Button send;
    private volatile String id;
    private String pickThread,exportThread;
    private Bitmap image;
    private int selection;
    private boolean decodingImage,oldBusy,oldLive;
    private long revision=-1;
    private ChatArchive.ThreadInfo threadInfo;
    private final Map<Long,View> messageRows=new HashMap<>();
    private MediaPlayer originalPlayer;
    private volatile int spokenEpoch;
    private volatile boolean foregroundSpeech;
    private FullChatSpeech spoken;
    private android.app.AlertDialog originalDialog;
    private Uri originalPickedUri;
    private final Runnable refresh=new Runnable(){
        @Override public void run(){
            if(isFinishing()||isDestroyed())return;
            if(id!=null&&(busy()!=oldBusy||isLive()!=oldLive||ChatArchive.revision(ChatActivity.this,id)!=revision))render(false);
            ui.postDelayed(this,700);
        }
    };

    static Intent launch(Context c){return launch(c,null);}
    static Intent launch(Context c,String thread){
        Intent i=new Intent(c,ChatActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value);
        if(thread!=null)i.putExtra(EXTRA,thread);
        return i;
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);look=ProfileScope.from(this,getIntent());
        ChatPalette palette=ChatPalette.of(this);
        INK=palette.canvas;SURFACE=palette.surface;EDGE=palette.border;WHITE=palette.text;
        MUTED=palette.muted;GOLD=palette.accent;USER=palette.raised;ON_ACCENT=palette.ink;
        getWindow().setStatusBarColor(INK);getWindow().setNavigationBarColor(INK);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        String requested=saved==null||saved.getString("thread")==null?getIntent().getStringExtra(EXTRA):saved.getString("thread");
        if(requested==null)requested=PetService.activeChatId();
        if(requested==null){
            String recent=ProfileScope.prefs(this).getString(PREF,null);
            if(!isThreadArchived(recent,archivedThreads()))requested=recent;
        }
        id=contains(requested)?requested:mostRecent();
        if(id==null)id=ChatArchive.create(this,false);
        build();
        if(saved!=null){
            composer.setText(saved.getString("draft",""));
            pickThread=saved.getString("pick");exportThread=saved.getString("export");
        }
        remember();
        attachSharedDraft(getIntent());
        render(true);
    }
    @Override protected void onNewIntent(Intent i){
        super.onNewIntent(i);setIntent(i);
        if(ProfileScope.from(this,i)!=profile()){
            resetSpoken();id=null;pickThread=null;exportThread=null;clearImage();composer.setText("");recreate();return;
        }
        String thread=i.getStringExtra(EXTRA);
        if(thread==null)thread=PetService.activeChatId();
        if(contains(thread)){openThread(thread);attachSharedDraft(i);render(true);}
    }
    private void attachSharedDraft(Intent incoming){
        String token=incoming.getStringExtra(SharedImageDraft.EXTRA);
        if(token==null)return;
        incoming.removeExtra(SharedImageDraft.EXTRA);
        Bitmap staged=SharedImageDraft.take(token);
        if(staged!=null){
            clearImage();image=staged;
            ClipData held=incoming.getClipData();
            if(held!=null&&held.getItemCount()==1)originalPickedUri=held.getItemAt(0).getUri();
            updateComposer();
        }
    }
    @Override protected void onSaveInstanceState(Bundle saved){
        saved.putString("thread",id);saved.putString("draft",composer.getText().toString());
        saved.putString("pick",pickThread);saved.putString("export",exportThread);super.onSaveInstanceState(saved);
    }
    @Override protected void onStart(){super.onStart();ui.removeCallbacks(refresh);ui.post(refresh);}
    @Override protected void onResume(){super.onResume();foregroundSpeech=true;if(id!=null)render(false);}
    @Override protected void onPause(){foregroundSpeech=false;resetSpoken();super.onPause();}
    private void resetSpoken(){
        spokenEpoch++;
        if(spoken!=null){spoken.close();spoken=null;}
    }
    private void speakNewAnswer(String thread,int epoch,String text){
        ui.post(()->{
            if(!foregroundSpeech||epoch!=spokenEpoch||isFinishing()||isDestroyed()
                ||!TypedReplySpeech.enabled(this)||!Objects.equals(id,thread))return;
            try{
                if(spoken==null)spoken=new FullChatSpeech(ProfileScope.pin(this));
                spoken.speak(text);
            }catch(RuntimeException ignored){}
        });
    }
    @Override protected void onStop(){ui.removeCallbacks(refresh);closeOriginal();super.onStop();}
    @Override protected void onDestroy(){ui.removeCallbacksAndMessages(null);clearImage();super.onDestroy();}

    private void build(){
        screen=new FrameLayout(this);screen.setBackgroundColor(INK);setContentView(screen);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);main=root;
        screen.addView(root,new FrameLayout.LayoutParams(-1,-1));
        root.addView(new SectionNav(this,SectionNav.CHAT,()->route(SectionNav.HOME),()->{},()->route(SectionNav.DASHBOARD)),
            new LinearLayout.LayoutParams(-1,-2));
        View edge=new View(this);edge.setBackgroundColor(0xff2d3557);root.addView(edge,new LinearLayout.LayoutParams(-1,dp(1)));
        root.setFocusableInTouchMode(true);root.requestFocus();
        LinearLayout bar=new LinearLayout(this);bar.setOrientation(0);bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(7),dp(5),dp(7),dp(5));bar.setBackgroundColor(INK);
        Button back=button("☰",this::history);back.setContentDescription("Open chat sidebar");bar.addView(back);
        LinearLayout caption=new LinearLayout(this);caption.setOrientation(1);caption.setPadding(dp(6),0,dp(6),0);
        title=label("",18,WHITE,true);title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);caption.addView(title);
        subtitle=label("",11,MUTED,false);subtitle.setSingleLine(true);subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);caption.addView(subtitle);
        bar.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        Button create=button("＋",this::newThread);create.setContentDescription("New chat");bar.addView(create);
        Button media=button("▧",this::mediaHistory);media.setContentDescription("Saved recordings and screenshots");bar.addView(media);
        Button more=button("⋮",this::menu);more.setContentDescription("Chat options");bar.addView(more);
        root.addView(bar);

        scroller=new ScrollView(this);scroller.setFillViewport(true);scroller.setClipToPadding(false);scroller.setVerticalScrollBarEnabled(false);
        messages=new LinearLayout(this);messages.setOrientation(1);
        messages.setPadding(dp(18),dp(18),dp(18),dp(12));scroller.addView(messages);
        root.addView(scroller,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(1);
        bottom.setPadding(dp(12),0,dp(12),dp(10));root.addView(bottom);
        attachment=label("",13,GOLD,true);attachment.setPadding(dp(12),dp(8),dp(12),dp(8));
        attachment.setOnClickListener(v->clearImage());bottom.addView(attachment);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.BOTTOM);
        row.setPadding(dp(4),dp(4),dp(4),dp(4));row.setBackground(bg(SURFACE,EDGE,27));bottom.addView(row);
        Button add=button("＋",this::pickImage);add.setContentDescription("Attach screenshot or photo");row.addView(add);
        composer=new EditText(this);composer.setTextColor(WHITE);composer.setHintTextColor(MUTED);
        composer.setHint("Message "+assistant());composer.setTextSize(16);composer.setMaxLines(4);composer.setMinHeight(dp(48));
        composer.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        composer.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        composer.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(MAX_TEXT)});
        composer.setPadding(dp(5),dp(10),dp(5),dp(10));composer.setBackgroundColor(Color.TRANSPARENT);
        row.addView(composer,new LinearLayout.LayoutParams(0,-2,1));
        send=button("↑",this::send);send.setTextColor(ON_ACCENT);
        send.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x40792d00),bg(GOLD,GOLD,30),null));
        send.setContentDescription("Send message");
        LinearLayout.LayoutParams sendSize=new LinearLayout.LayoutParams(dp(48),dp(48));row.addView(send,sendSize);
        state=label("",11,MUTED,false);state.setPadding(dp(4),dp(6),dp(4),0);state.setGravity(Gravity.CENTER);
        state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);bottom.addView(state);

    }

    private void route(int section){
        startActivity(new Intent(this,MainActivity.class).putExtra(MainActivity.SECTION,section).putExtra(ProfileScope.EXTRA,profile().value)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }
    @Override public void onUserInteraction(){
        super.onUserInteraction();PetService.noteChatInteraction(id);
    }
    private boolean isLive(){return id!=null&&id.equals(PetService.activeChatId());}
    static boolean isGenerating(String thread){return thread!=null&&BUSY.contains(thread);}
    private boolean busy(){return isGenerating(id)||PetService.floatingBusy(id);}
    private void render(boolean bottom){
        if(id==null||title==null)return;
        int previous=scroller.getScrollY();
        boolean following=messages.getHeight()-scroller.getHeight()-previous<dp(80);
        threadInfo=ChatArchive.find(this,id);
        revision=ChatArchive.revision(this,id);
        List<ChatArchive.Message> all=ChatArchive.read(this,id);
        oldBusy=busy();oldLive=isLive();
        title.setText(assistant());
        String mode=oldLive?"Live":threadInfo!=null&&threadInfo.overlay?"Floating":"On device";
        if(isThreadArchived(id,archivedThreads()))mode="Archived · "+mode;
        subtitle.setText(threadInfo==null?mode:mode+" · "+threadInfo.title);
        messages.removeAllViews();messageRows.clear();
        if(all.isEmpty()){
            LinearLayout hero=new LinearLayout(this);hero.setOrientation(1);hero.setGravity(Gravity.CENTER);
            hero.setPadding(dp(18),dp(34),dp(18),dp(22));
            TextView core=label("✦",26,GOLD,true);core.setGravity(Gravity.CENTER);core.setBackground(bg(0xff272247,0xff514a7e,32));
            hero.addView(core,new LinearLayout.LayoutParams(dp(56),dp(56)));
            TextView greeting=label("What’s on your mind?",25,WHITE,true);greeting.setGravity(Gravity.CENTER);
            greeting.setPadding(0,dp(17),0,dp(6));hero.addView(greeting);
            TextView help=label(oldLive?"Voice, screenshots and messages all go in this chat.":"Ask a question or attach a photo. Your chats stay on this phone.",14,MUTED,false);
            help.setGravity(Gravity.CENTER);hero.addView(help);messages.addView(hero);
        }
        for(ChatArchive.Message item:all)bubble(item);
        if(oldBusy){
            TextView thinking=label(assistant()+" is working…",13,MUTED,false);thinking.setPadding(dp(8),dp(5),dp(8),dp(12));messages.addView(thinking);
        }
        updateComposer();
        scroller.post(()->scroller.scrollTo(0,bottom||following?messages.getHeight():previous));
    }
    private void bubble(ChatArchive.Message item){
        int width=getResources().getDisplayMetrics().widthPixels;
        int max=Math.min(dp(650),Math.max(dp(120),width-dp(item.user?87:48)));
        LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);
        tile.setPadding(dp(item.user?14:2),dp(item.user?9:3),dp(item.user?14:2),dp(item.user?9:3));
        if(item.user)tile.setBackground(bg(USER,USER,21));
        else{
            TextView who=label("✦  "+assistant(),11,GOLD,true);tile.addView(who);
        }
        TextView body=label(item.text,16,WHITE,false);
        if(!item.user)ChatMarkdown.apply(body,item.text);
        body.setMaxWidth(max);body.setLineSpacing(dp(3),1.07f);
        if(!item.user)body.setPadding(0,dp(4),0,0);
        tile.addView(body);
        if(!item.user)AgentActivityDisclosure.attach(this,tile,item.activityFlags,MUTED);
        View.OnLongClickListener actions=v->{messageActions(item.text);return true;};
        tile.setOnLongClickListener(actions);body.setOnLongClickListener(actions);
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(-2,-2);
        layout.gravity=item.user?Gravity.END:Gravity.START;layout.bottomMargin=dp(17);messages.addView(tile,layout);messageRows.put(item.sequence,tile);
    }
    private void updateComposer(){
        if(send==null||id==null)return;
        boolean busy=busy();
        send.setEnabled(!busy&&!decodingImage);send.setAlpha(send.isEnabled()?1f:.47f);
        String error=FAILURES.get(id);
        state.setText(decodingImage?"Opening photo…":error!=null?error:hasModel()?"Gemma 4 E2B · On this phone":"Import Gemma 4 E2B in Friday settings to get replies.");
        attachment.setText("Photo attached · tap to remove");
        attachment.setVisibility(image==null?View.GONE:View.VISIBLE);
    }
    private boolean hasModel(){return GemmaModel.installed(this);}

    private void send(){
        String raw=composer.getText().toString().trim();
        if(OpenRouterCloud.looksCredential(raw)){notice("That looks like a secret. Use Dashboard → Cloud models.");return;}
        if(AgentAndroidChat.enabled(this)){
            if(image!=null||(isLive()&&ImageHold.hasImage(this))){notice(AgentAndroidChat.IMAGE_UNAVAILABLE);return;}
            sendLocal();return;
        }
        if(MessageRoute.unavailableProvider(raw)){notice("Only OpenRouter Free is available for cloud replies. Nothing was sent.");return;}
        boolean attached=image!=null||(isLive()&&ImageHold.hasImage(this));
        MessageRoute.Decision decision=GraphMessageRouter.pick(raw,CloudKeyVault.canOffer(this,raw),attached);
        if(decision.kind==MessageRoute.Kind.WORKFLOW_REVIEW){offerWorkflow(raw,decision);return;}
        if(decision.kind==MessageRoute.Kind.CLOUD_REPLY){sendCloud(raw,decision.cloudText);return;}
        if(MessageRoute.explicit(raw)){
            notice(attached?"Remove the image before asking OpenRouter. Nothing was sent.":
                "OpenRouter couldn’t use that request. Check your key and send a text-only question without private details.");
            return;
        }
        PocketTools tool=PocketTools.parse(raw);
        if(tool!=null&&tool.kind==PocketTools.Kind.STATUS){
            if(!reserve(id))return;
            try{ChatArchive.append(this,id,true,raw);ChatArchive.append(this,id,false,PhoneStatus.read(this));composer.setText("");render(true);}
            finally{BUSY.remove(id);}
            return;
        }
        sendLocal();
    }
    private void offerWorkflow(String raw,MessageRoute.Decision decision){
        final String thread=id;
        BoundedWorkflow plan;
        try{plan=BoundedWorkflow.draft(decision.workflowSteps);}
        catch(IllegalArgumentException e){notice("I couldn’t make a supported plan. Nothing ran.");return;}
        new AlertDialog.Builder(this).setTitle("Review workflow")
            .setMessage(String.join("\n",plan.preview()))
            .setNegativeButton("Edit message",null)
            .setPositiveButton("Run reviewed workflow",(dlg,w)->{
                if(!workflowReviewLive(thread,raw)||!reserve(thread))return;
                try{
                    ChatArchive.append(this,thread,true,raw);
                    composer.setText("");hideKeyboard();
                    runConfirmedWorkflow(thread,plan);
                }finally{BUSY.remove(thread);}
            }).show();
    }
    private boolean workflowReviewLive(String thread,String expected){
        android.app.KeyguardManager lock=getSystemService(android.app.KeyguardManager.class);
        return foregroundSpeech&&lock!=null&&!lock.isKeyguardLocked()&&reviewMatches(thread,expected)&&contains(thread);
    }
    private void runConfirmedWorkflow(String thread,BoundedWorkflow plan){
        WorkflowAndroid.Execution execution=WorkflowAndroid.executeWithRecovery(this,plan,
            ()->workflowReviewLive(thread,""));
        ChatArchive.append(this,thread,false,execution.text);
        render(true);
        if(!execution.skipped.isEmpty()){
            List<String> skipped=Collections.unmodifiableList(new ArrayList<>(execution.skipped));
            // Wait until the original confirmation dialog has dismissed; never start a recovery here.
            ui.post(()->{
                if(!workflowReviewLive(thread,"")||busy())return;
                new AlertDialog.Builder(this).setTitle("Workflow stopped")
                    .setMessage("You can review the skipped steps separately. The earlier steps will not be repeated.")
                    .setNegativeButton("Done",null)
                    .setPositiveButton("Review skipped steps",(dialog,which)->ui.post(()->reviewSkippedWorkflow(thread,skipped)))
                    .show();
            });
        }
    }
    private void reviewSkippedWorkflow(String thread,List<String> skipped){
        if(!workflowReviewLive(thread,"")||busy())return;
        final BoundedWorkflow remaining;
        try{remaining=BoundedWorkflow.draft(skipped);}
        catch(IllegalArgumentException e){notice("Those skipped steps cannot be run separately. Nothing ran.");return;}
        new AlertDialog.Builder(this).setTitle("Review skipped steps")
            .setMessage(String.join("\n",remaining.preview()))
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Run these steps",(dialog,which)->{
                if(!workflowReviewLive(thread,"")||!reserve(thread))return;
                try{
                    ChatArchive.append(this,thread,true,"Run the reviewed skipped steps");
                    runConfirmedWorkflow(thread,remaining);
                }finally{BUSY.remove(thread);}
            }).show();
    }
    private boolean reviewMatches(String thread,String expected){
        return !isFinishing()&&!isDestroyed()&&Objects.equals(thread,id)&&
            expected.equals(composer.getText().toString().trim())&&image==null&&!(isLive()&&ImageHold.hasImage(this));
    }
    private void sendCloud(String raw,String text){
        if(!hasModel()){notice("Import Gemma 4 E2B first so it can finish your reply.");return;}
        String thread=id;
        final int epoch=spokenEpoch;
        android.app.KeyguardManager lock=getSystemService(android.app.KeyguardManager.class);
        if(lock==null||lock.isKeyguardLocked()||!reviewMatches(thread,raw)||!reserve(thread))return;
        Context scope=ProfileScope.pin(this);
        clearError(thread);
        try{
            ChatArchive.append(this,thread,true,raw);
            composer.setText("");hideKeyboard();render(true);
            BRAIN.execute(()->{
                try{
                    if(!hasThread(scope,thread))return;
                    if(!CloudKeyVault.canOffer(scope,raw)){
                        FAILURES.put(thread,"Cloud routing is off. Nothing was sent.");return;
                    }
                    OpenRouterCloud.Result result=OpenRouterCloud.send(CloudKeyVault.load(scope),text,false);
                    if(result.ok()){
                        String answer=CompanionConsultation.polishCloud(scope,text,result);
                        if(!answer.isEmpty()){
                            ChatArchive.append(scope,thread,false,answer);
                            speakNewAnswer(thread,epoch,answer);
                        }
                        else if(hasThread(scope,thread))FAILURES.put(thread,"Gemma couldn’t finish a clean reply. Try rephrasing.");
                    }
                    else if(hasThread(scope,thread))FAILURES.put(thread,result.error);
                }catch(Exception|LinkageError|OutOfMemoryError e){
                    if(hasThread(scope,thread))FAILURES.put(thread,"Gemma couldn’t finish the cloud-assisted reply.");
                }finally{BUSY.remove(thread);}
            });
        }catch(RuntimeException e){BUSY.remove(thread);notice("Couldn’t start the cloud reply.");}
    }
    private void sendLocal(){
        String question=composer.getText().toString().trim();
        Bitmap attached=image;
        if(question.isEmpty()&&attached==null)return;
        if(!hasModel()){notice("Import Gemma 4 E2B first.");return;}
        if(question.isEmpty())question="Describe this image and summarize important visible text.";
        String current=id;
        if(!reserve(current))return;
        clearError(current);
        boolean picked=attached!=null;
        Uri originalUri=picked&&LocalChatMedia.enabled(this)?originalPickedUri:null;originalPickedUri=null;
        boolean hasActiveImage=!picked&&isLive()&&ImageHold.hasImage(this);
        if(hasActiveImage)attached=ImageHold.snapshot(this);
        String earlier=ChatArchive.context(this,current);
        String turn=originalUri==null?null:LocalChatMedia.newTurn();
        ChatArchive.append(this,current,true,picked?question+IMAGE_NOTE:question,turn);
        image=null;composer.setText("");hideKeyboard();
        generate(current,question,earlier,attached,originalUri,turn,!picked&&!hasActiveImage,true);
        render(true);
    }
    private boolean reserve(String current){
        if(current==null||!contains(current)||PetService.floatingBusy(current))return false;
        if(BUSY.size()>=3){notice("Finish an existing reply first.");return false;}
        return BUSY.add(current);
    }
    private void generate(String thread,String question,String earlier,Bitmap attached,Uri originalUri,String turn,boolean allowConsult,boolean actionReview){
        Context app=ProfileScope.pin(this);
        final int epoch=spokenEpoch;
        final boolean agentPreview=AgentAndroidChat.enabled(app);
        BRAIN.execute(()->{
            try{
                if(originalUri!=null&&!LocalChatMedia.saveSelected(app,thread,turn,originalUri)&&hasThread(app,thread))
                    FAILURES.put(thread,"The original image couldn’t be saved. Check chat storage space.");
                if(agentPreview&&attached!=null){FAILURES.put(thread,AgentAndroidChat.IMAGE_UNAVAILABLE);return;}
                AgentAndroidChat.Reply result=agentPreview?AgentAndroidChat.reply(app,question,earlier,
                    ()->hasThread(app,thread),actionReview?(request->AgentActionReview.action(this,ui,false,request,
                        ()->foregroundSpeech&&epoch==spokenEpoch&&thread.equals(id)&&hasThread(app,thread)
                            &&AgentAndroidChat.enabled(app))):null,actionReview?(request->ui.post(()->{
                        if(foregroundSpeech&&epoch==spokenEpoch&&thread.equals(id)&&hasThread(app,thread)
                            &&AgentAndroidChat.enabled(app))PetService.requestAgentScreen(app,thread,request);
                        else request.complete(AgentScreenRequest.Outcome.FAILED);
                    })):null,actionReview?new AgentCloudGate(this,ui,false,()->foregroundSpeech&&epoch==spokenEpoch
                        &&thread.equals(id)&&hasThread(app,thread)):null):null;
                String answer=result!=null?result.getAnswer():allowConsult?CompanionConsultation.reply(app,question,earlier,attached,
                    ()->hasThread(app,thread)):GemmaBrain.ask(app,question,earlier,attached);
                if(answer==null||answer.trim().isEmpty())throw new IllegalStateException();
                if(result!=null)ChatArchive.append(app,thread,false,answer.trim(),turn,result.getActivityFlags());
                else ChatArchive.append(app,thread,false,answer.trim(),turn);
                speakNewAnswer(thread,epoch,answer.trim());
            }catch(Exception|LinkageError|OutOfMemoryError e){
                if(hasThread(app,thread))FAILURES.put(thread,"Friday couldn’t finish offline. Check the model and try again.");
            }finally{
                if(attached!=null&&!attached.isRecycled())attached.recycle();
                BUSY.remove(thread);
            }
        });
    }
    private void regenerate(){
        if(!hasModel()){notice("Import an offline model first.");return;}
        List<ChatArchive.Message> all=ChatArchive.read(this,id);
        ChatArchive.Message last=null;
        for(int i=all.size()-1;i>=0;i--)if(all.get(i).user){last=all.get(i);break;}
        if(last==null){notice("Send a message first.");return;}
        if(last.text.endsWith(IMAGE_NOTE)){notice("Attach that image again to ask for another answer.");return;}
        if(!reserve(id))return;
        clearError(id);
        generate(id,"Give a fresh answer to this request, instead of repeating your earlier answer: "+last.text,ChatArchive.context(this,id),null,null,null,false,false);
        updateComposer();
    }
    private void clearError(String thread){FAILURES.remove(thread);}

    private void pickImage(){
        if(decodingImage||busy())return;
        if(!GemmaModel.installed(this)){notice("Import Gemma 4 E2B to use image attachments.");return;}
        pickThread=id;
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),PICK);}
        catch(ActivityNotFoundException e){pickThread=null;notice("This phone has no image picker.");}
    }
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);
        if(request==EXPORT){
            String thread=exportThread;exportThread=null;
            if(thread!=null&&code==RESULT_OK&&data!=null&&data.getData()!=null)writeTranscript(thread,data.getData());
            return;
        }
        if(request!=PICK)return;
        String thread=pickThread;pickThread=null;
        if(code!=RESULT_OK||data==null||data.getData()==null||!Objects.equals(id,thread))return;
        Uri uri=data.getData();int generation=++selection;Context app=ProfileScope.pin(this);
        decodingImage=true;updateComposer();
        new Thread(()->{
            Bitmap picked=null;
            try{picked=ImageHold.decode(app,uri);}catch(Exception|OutOfMemoryError ignored){}
            Bitmap decoded=picked;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||generation!=selection||!Objects.equals(id,thread)){
                    if(decoded!=null)decoded.recycle();return;
                }
                decodingImage=false;
                if(decoded==null){notice("Couldn’t open that image.");updateComposer();return;}
                if(image!=null)image.recycle();
                image=decoded;originalPickedUri=uri;updateComposer();
            });
        },"Friday chat image picker").start();
    }
    private void clearImage(){
        selection++;decodingImage=false;originalPickedUri=null;
        if(image!=null){image.recycle();image=null;}
        updateComposer();
    }

    private void history(){
        if(drawer!=null)return;
        hideKeyboard();main.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        drawer=new FrameLayout(this);
        View scrim=new View(this);scrim.setBackgroundColor(0xa0000000);scrim.setOnClickListener(v->closeDrawer());
        scrim.setContentDescription("Close chat sidebar");drawer.addView(scrim,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout pane=new LinearLayout(this);pane.setOrientation(1);pane.setBackgroundColor(SURFACE);
        pane.setPadding(dp(16),dp(13),dp(16),dp(14));pane.setClickable(true);
        int panelWidth=Math.min(dp(348),getResources().getDisplayMetrics().widthPixels-dp(42));
        drawer.addView(pane,new FrameLayout.LayoutParams(panelWidth,-1,Gravity.START));
        LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
        TextView name=label("✦  "+assistant(),22,GOLD,true);head.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        Button close=button("×",this::closeDrawer);close.setContentDescription("Close sidebar");head.addView(close);pane.addView(head);
        Button create=button("＋  New chat",()->{closeDrawer();newThread();});create.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);pane.addView(create);
        EditText search=new EditText(this);search.setSingleLine(true);search.setTextSize(15);
        search.setHint("Search chats");search.setTextColor(WHITE);search.setHintTextColor(MUTED);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        search.setPadding(dp(12),dp(9),dp(12),dp(9));search.setBackground(bg(INK,EDGE,16));
        search.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(64)});
        pane.addView(search,new LinearLayout.LayoutParams(-1,dp(47)));
        final boolean[] archiveView={false};
        Button archiveFilter=button("Show archived chats",()->{});
        archiveFilter.setMinHeight(dp(48));pane.addView(archiveFilter);
        TextView empty=label("No matching chats",13,MUTED,true);
        empty.setPadding(dp(5),dp(18),0,dp(6));pane.addView(empty);
        ListView matches=new ListView(this);matches.setDivider(null);
        pane.addView(matches,new LinearLayout.LayoutParams(-1,0,1));
        ArrayAdapter<HistoryRow> adapter=new ArrayAdapter<HistoryRow>(this,android.R.layout.simple_list_item_1,new ArrayList<>()){
            @Override public boolean areAllItemsEnabled(){return false;}
            @Override public boolean isEnabled(int position){return getItem(position).item!=null;}
            @Override public View getView(int position, View reused, android.view.ViewGroup parent){
                HistoryRow row=getItem(position);
                ChatArchive.ThreadInfo item=row.item;
                if(item==null){
                    TextView heading=label(row.section,13,MUTED,true);
                    heading.setPadding(dp(5),dp(15),0,dp(5));
                    if(Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
                    return heading;
                }
                LinearLayout entry=new LinearLayout(ChatActivity.this);entry.setOrientation(1);
                entry.setPadding(dp(12),dp(8),dp(12),dp(9));entry.setMinimumHeight(dp(48));
                if(item.id.equals(id))entry.setBackground(bg(USER,EDGE,14));
                TextView name=label(item.title,15,WHITE,item.id.equals(id));
                name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);entry.addView(name);
                DateFormat fmt=DateFormat.getDateInstance(DateFormat.MEDIUM);
                entry.addView(label((archiveView[0]?"Archived · ":"")+(row.pinned?"Pinned · ":"")+
                    (item.id.equals(PetService.activeChatId())?"Live session":
                        (item.overlay?"Floating · ":"")+fmt.format(new Date(item.updated))),12,MUTED,false));
                return entry;
            }
        };
        matches.setAdapter(adapter);
        Runnable reload=()->{
            List<ChatArchive.ThreadInfo> found=ChatArchive.search(this,search.getText().toString());
            Set<String> pins=pinnedThreads(),archived=archivedThreads();
            List<HistoryRow> rows=new ArrayList<>();
            if(archiveView[0]){
                for(ChatArchive.ThreadInfo thread:found)if(isThreadArchived(thread.id,archived)){
                    if(rows.isEmpty())rows.add(new HistoryRow("Archived",null,false));
                    rows.add(new HistoryRow("",thread,pins.contains(thread.id)));
                }
            }else for(boolean pinned:new boolean[]{true,false}){
                boolean heading=false;
                for(ChatArchive.ThreadInfo thread:found)
                    if(!isThreadArchived(thread.id,archived)&&pins.contains(thread.id)==pinned){
                        if(!heading){rows.add(new HistoryRow(pinned?"Pinned":"Recent",null,false));heading=true;}
                        rows.add(new HistoryRow("",thread,pinned));
                    }
            }
            adapter.clear();adapter.addAll(rows);
            String noResults=search.length()==0
                ? (archiveView[0]?"No archived chats":"No active chats")
                : (archiveView[0]?"No matching archived chats":"No matching chats");
            empty.setText(noResults);empty.setVisibility(rows.isEmpty()?View.VISIBLE:View.GONE);
        };
        archiveFilter.setOnClickListener(v->{
            archiveView[0]=!archiveView[0];
            archiveFilter.setText(archiveView[0]?"Back to active chats":"Show archived chats");
            reload.run();
        });
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){reload.run();}
            public void afterTextChanged(android.text.Editable s){}
        });
        matches.setOnItemClickListener((parent,view,index,key)->{
            ChatArchive.ThreadInfo thread=adapter.getItem(index).item;
            if(thread!=null){closeDrawer();openThread(thread.id);}
        });
        matches.setOnItemLongClickListener((parent,view,index,key)->{
            HistoryRow row=adapter.getItem(index);
            if(row.item==null)return false;
            String pin=row.pinned?"Unpin chat":"Pin chat";
            boolean archived=archiveView[0];
            String restore=archived?"Restore chat":"Archive chat";
            String[] actions=row.item.id.equals(PetService.activeChatId())
                ? new String[]{pin}:new String[]{pin,restore};
            new AlertDialog.Builder(this).setTitle(row.item.title)
                .setItems(actions,(dialog,n)->{
                    if(n==0)setPinned(row.item.id,!row.pinned);
                    else setArchived(row.item.id,!archived);
                    reload.run();
                }).show();
            return true;
        });
        screen.addView(drawer,new FrameLayout.LayoutParams(-1,-1));
        pane.setFocusableInTouchMode(true);pane.requestFocus();reload.run();
    }
    private static final class HistoryRow {
        final String section;
        final ChatArchive.ThreadInfo item;
        final boolean pinned;
        HistoryRow(String section,ChatArchive.ThreadInfo item,boolean pinned){
            this.section=section;this.item=item;this.pinned=pinned;
        }
    }
    private Set<String> pinnedThreads(){
        return new HashSet<>(ProfileScope.prefs(this).getStringSet(PINNED,Collections.emptySet()));
    }
    private void setPinned(String thread,boolean enabled){
        if(thread==null||(enabled&&!contains(thread)))return;
        Set<String> pins=pinnedThreads();
        boolean changed=enabled?pins.add(thread):pins.remove(thread);
        if(changed)ProfileScope.prefs(this).edit().putStringSet(PINNED,pins).apply();
    }
    private Set<String> archivedThreads(){
        return new HashSet<>(ProfileScope.prefs(this).getStringSet(ARCHIVED,Collections.emptySet()));
    }
    private boolean isThreadArchived(String thread,Set<String> archive){
        return thread!=null&&!thread.equals(PetService.activeChatId())&&archive.contains(thread);
    }
    private void setArchived(String thread,boolean archived){
        if(thread==null)return;
        if(archived){
            if(!contains(thread))return;
            if(thread.equals(PetService.activeChatId())||isGenerating(thread)||PetService.floatingBusy(thread)){
                notice("Wait for the live chat or reply to finish before archiving.");
                return;
            }
        }
        Set<String> selected=archivedThreads();
        boolean changed=archived?selected.add(thread):selected.remove(thread);
        if(changed){
            SharedPreferences prefs=ProfileScope.prefs(this);
            SharedPreferences.Editor edit=prefs.edit().putStringSet(ARCHIVED,selected);
            if(archived&&thread.equals(prefs.getString(PREF,null)))edit.remove(PREF);
            edit.apply();
        }
    }
    private void closeDrawer(){
        if(drawer==null)return;
        View focused=drawer.findFocus();
        InputMethodManager ime=getSystemService(InputMethodManager.class);
        if(focused!=null&&ime!=null)ime.hideSoftInputFromWindow(focused.getWindowToken(),0);
        screen.removeView(drawer);drawer=null;main.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        main.requestFocus();
    }
    @Override public void onBackPressed(){if(drawer!=null)closeDrawer();else super.onBackPressed();}
    private void mediaHistory(){
        String thread=id;
        List<LocalChatMedia.Entry> entries=LocalChatMedia.list(this,thread);
        if(entries.isEmpty()){
            new AlertDialog.Builder(this).setTitle("Session replay")
                .setMessage("No original recordings or screenshots are saved in this chat. Enable this for future captures in Dashboard → Chat storage.")
                .setPositiveButton("Close",null).show();return;
        }
        Map<String,ChatArchive.Message> replies=new HashMap<>();
        for(ChatArchive.Message item:ChatArchive.read(this,thread))if(!item.user&&item.turn!=null)
            replies.putIfAbsent(item.turn,item);
        DateFormat time=DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT);
        String[] items=entries.stream().map(e->e.kind+" · "+time.format(new Date(e.time))+
            (replies.containsKey(e.turn)?"  ›":"" )).toArray(String[]::new);
        new AlertDialog.Builder(this).setTitle("Session replay").setItems(items,(dialog,index)->{
            LocalChatMedia.Entry entry=entries.get(index);
            ChatArchive.Message answer=replies.get(entry.turn);
            Runnable open=()->{if(entry.audio)openAudio(entry);else openImage(entry);};
            if(answer==null){open.run();return;}
            new AlertDialog.Builder(this).setTitle(entry.kind)
                .setMessage("Friday replied: "+ChatHistoryText.take(answer.text,170))
                .setPositiveButton("Jump to reply",(v,w)->{
                    if(!Objects.equals(thread,id))return;
                    View row=messageRows.get(answer.sequence);
                    if(row!=null){scroller.smoothScrollTo(0,row.getTop());row.announceForAccessibility("Linked Friday reply");}
                }).setNeutralButton(entry.audio?"Play recording":"View image",(v,w)->open.run())
                .setNegativeButton("Close",null).show();
        }).setNegativeButton("Close",null).show();
    }
    private void openAudio(LocalChatMedia.Entry entry){
        closeOriginal();
        LinearLayout controls=new LinearLayout(this);controls.setOrientation(1);
        controls.setPadding(dp(19),0,dp(19),dp(15));
        TextView info=label("Original recording · On this phone",13,MUTED,false);controls.addView(info);
        Button play=button("Preparing…",()->{});play.setEnabled(false);controls.addView(play);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Voice recording").setView(controls)
            .setNegativeButton("Close",null).create();
        originalDialog=dialog;dialog.setOnDismissListener(d->{if(originalDialog==dialog){originalDialog=null;releaseOriginal();}});
        dialog.show();
        try{
            MediaPlayer player=new MediaPlayer();originalPlayer=player;
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            player.setDataSource(entry.file.getAbsolutePath());
            player.setOnPreparedListener(p->{
                if(originalPlayer!=p||!dialog.isShowing())return;
                play.setText("Play");play.setEnabled(true);
                play.setOnClickListener(v->{
                    if(originalPlayer!=p)return;
                    if(p.isPlaying()){p.pause();play.setText("Resume");}
                    else{p.start();play.setText("Pause");}
                });
            });
            player.setOnCompletionListener(p->{if(originalPlayer==p){play.setText("Replay");p.seekTo(0);}});
            player.setOnErrorListener((p,what,extra)->{if(originalPlayer==p){play.setEnabled(false);info.setText("Couldn’t play this recording.");releaseOriginal();}return true;});
            player.prepareAsync();
        }catch(Exception e){releaseOriginal();info.setText("Couldn’t open this recording.");}
    }
    private void openImage(LocalChatMedia.Entry entry){
        closeOriginal();
        android.widget.ImageView preview=new android.widget.ImageView(this);preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setContentDescription(entry.kind);
        preview.setMinimumHeight(dp(140));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(entry.kind).setView(preview)
            .setNegativeButton("Close",null).create();
        originalDialog=dialog;
        final Bitmap[] shown={null};
        dialog.setOnDismissListener(d->{
            if(originalDialog==dialog)originalDialog=null;
            preview.setImageDrawable(null);
            if(shown[0]!=null)shown[0].recycle();
        });
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        new Thread(()->{
            Bitmap result=null;
            try{
                BitmapFactory.Options size=new BitmapFactory.Options();size.inJustDecodeBounds=true;
                BitmapFactory.decodeFile(entry.file.getAbsolutePath(),size);
                if(size.outWidth>0&&size.outHeight>0){
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;
                    while(Math.max(size.outWidth,size.outHeight)/opts.inSampleSize>1440)opts.inSampleSize*=2;
                    result=BitmapFactory.decodeFile(entry.file.getAbsolutePath(),opts);
                }
            }catch(RuntimeException|OutOfMemoryError ignored){}
            final Bitmap decoded=result;
            ui.post(()->{
                if(originalDialog!=dialog||!dialog.isShowing()){
                    if(decoded!=null)decoded.recycle();return;
                }
                if(decoded==null){dialog.dismiss();notice("Couldn’t open this image.");return;}
                shown[0]=decoded;preview.setImageBitmap(decoded);
            });
        },"Friday media preview").start();
    }
    private void releaseOriginal(){
        MediaPlayer player=originalPlayer;originalPlayer=null;
        if(player!=null)try{player.release();}catch(RuntimeException ignored){}
    }
    private void closeOriginal(){
        AlertDialog dialog=originalDialog;originalDialog=null;
        if(dialog!=null)dialog.dismiss();
        releaseOriginal();
    }
    private void exportChat(){
        String thread=id;
        if(thread==null||ChatArchive.read(this,thread).isEmpty()){notice("This chat has nothing to export.");return;}
        new AlertDialog.Builder(this).setTitle("Save a text copy of this chat?")
            .setMessage("This saves the conversation text only, not the original images or recordings. Android lets you choose the location; choose a folder on this device if you don’t want a cloud copy.")
            .setNegativeButton("Cancel",null).setPositiveButton("Choose where to save",(v,w)->{
                exportThread=thread;
                try{
                    startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                        .putExtra(Intent.EXTRA_TITLE,assistant()+" conversation.txt"),EXPORT);
                }catch(RuntimeException e){exportThread=null;notice("This phone couldn’t open the file picker.");}
            }).show();
    }
    private void writeTranscript(String thread,Uri destination){
        Context app=ProfileScope.pin(this);
        new Thread(()->{
            boolean saved=false;
            ChatArchive.ThreadInfo header=ChatArchive.find(app,thread);
            if(header!=null)try(java.io.OutputStream stream=app.getContentResolver().openOutputStream(destination,"wt")){
                if(stream!=null){
                    try(java.io.Writer out=new java.io.OutputStreamWriter(stream,java.nio.charset.StandardCharsets.UTF_8)){
                        out.write(header.title);out.write("\n\n");
                        for(ChatArchive.Message message:ChatArchive.read(app,thread)){
                            out.write(message.user?"You: ":ProfileScope.of(app).nameForUser()+": ");
                            out.write(message.text);out.write("\n\n");
                        }
                    }
                    saved=true;
                }
            }catch(Exception ignored){}
            String outcome=saved?"Text copy saved.":"Couldn’t finish saving this chat.";
            ui.post(()->{if(!isFinishing()&&!isDestroyed())notice(outcome);});
        },"Friday transcript export").start();
    }
    private void menu(){
        String thread=id;
        boolean pinned=pinnedThreads().contains(thread),archived=isThreadArchived(thread,archivedThreads());
        List<String> actions=new ArrayList<>(Arrays.asList("New chat","Rename chat","Generate another reply","Save chat as text","Delete chat",
            pinned?"Unpin chat":"Pin chat"));
        if(!isLive())actions.add(archived?"Restore chat":"Archive chat");
        String[] options=actions.toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("Chat options").setItems(options,(d,choice)->{
            switch(choice){
                case 0:newThread();break;
                case 1:rename();break;
                case 2:regenerate();break;
                case 3:exportChat();break;
                case 4:delete();break;
                case 5:setPinned(thread,!pinned);break;
                case 6:setArchived(thread,!archived);render(false);break;
                default:break;
            }
        }).show();
    }
    private void rename(){
        String thread=id;
        EditText field=new EditText(this);field.setSingleLine();field.setText(threadTitle(thread));field.selectAll();
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Rename chat").setView(field)
            .setPositiveButton("Save",(d,w)->{
                String value=field.getText().toString().trim();
                if(!value.isEmpty()){ChatArchive.rename(this,thread,value);render(false);}
            }).setNegativeButton("Cancel",null).create();
        dialog.show();
    }
    private void delete(){
        String thread=id;
        if(isLive()){notice("Let Friday go to sleep before deleting this live chat.");return;}
        new AlertDialog.Builder(this).setTitle("Delete this chat?")
            .setMessage("This permanently removes its saved messages and original media from Friday on this phone.")
            .setPositiveButton("Delete",(d,w)->{
                ChatArchive.delete(this,thread);setPinned(thread,false);setArchived(thread,false);clearError(thread);
                String next=mostRecent();if(next==null)next=ChatArchive.create(this,false);
                openThread(next);
            }).setNegativeButton("Cancel",null).show();
    }
    private void newThread(){openThread(ChatArchive.create(this,false));}
    private void openThread(String thread){
        if(!contains(thread))return;
        if(!Objects.equals(id,thread)){
            resetSpoken();clearImage();hideKeyboard();composer.setText("");id=thread;remember();
        }
        render(true);
    }
    private String mostRecent(){
        List<ChatArchive.ThreadInfo> chats=ChatArchive.list(this);
        Set<String> archived=archivedThreads();
        for(ChatArchive.ThreadInfo t:chats)if(!t.overlay&&!isThreadArchived(t.id,archived))return t.id;
        for(ChatArchive.ThreadInfo t:chats)if(!isThreadArchived(t.id,archived))return t.id;
        return null;
    }
    private String threadTitle(String thread){
        ChatArchive.ThreadInfo info=ChatArchive.find(this,thread);
        return info==null?"Chat":info.title;
    }
    private boolean contains(String thread){return hasThread(this,thread);}
    private static boolean hasThread(Context c,String thread){
        return ChatArchive.find(c,thread)!=null;
    }
    private void remember(){
        ChatArchive.ThreadInfo info=ChatArchive.find(this,id);
        if(info!=null&&!info.overlay&&!isThreadArchived(id,archivedThreads()))
            ProfileScope.prefs(this).edit().putString(PREF,id).apply();
    }
    private void messageActions(String text){
        new AlertDialog.Builder(this).setTitle("Message").setItems(new String[]{"Copy text","Share text…"},(d,n)->{
            if(n==0){
                ClipboardManager clipboard=getSystemService(ClipboardManager.class);
                if(clipboard==null)return;
                ClipData clip=ClipData.newPlainText("Friday message",text);
                PersistableBundle tagged=new PersistableBundle();tagged.putBoolean("android.content.extra.IS_SENSITIVE",true);
                clip.getDescription().setExtras(tagged);clipboard.setPrimaryClip(clip);notice("Copied.");
            }else{
                Intent share=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text);
                try{startActivity(Intent.createChooser(share,"Review and share message"));}
                catch(ActivityNotFoundException e){notice("No share app found.");}
            }
        }).setNegativeButton("Cancel",null).show();
    }
    private void hideKeyboard(){
        InputMethodManager ime=getSystemService(InputMethodManager.class);
        if(ime!=null&&composer!=null)ime.hideSoftInputFromWindow(composer.getWindowToken(),0);
    }
    private void notice(String text){Toast.makeText(this,text,Toast.LENGTH_SHORT).show();}
    private Button button(String title,Runnable click){
        Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setTextColor(WHITE);
        b.setTextSize(title.length()<3?22:14);b.setMinWidth(dp(44));b.setMinimumWidth(dp(44));
        b.setMinHeight(dp(48));b.setPadding(dp(8),0,dp(8),0);
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x30ffbc73),null,bg(Color.WHITE,Color.WHITE,18)));b.setOnClickListener(v->click.run());return b;
    }
    private TextView label(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private GradientDrawable bg(int color,int border,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),border);return d;
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
