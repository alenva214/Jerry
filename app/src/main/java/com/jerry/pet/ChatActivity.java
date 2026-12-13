package com.jerry.pet;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.File;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;

/** Full, offline chat. Only the user's phone stores text; picked images are used once in RAM. */
public final class ChatActivity extends androidx.appcompat.app.AppCompatActivity {
    private static final String EXTRA="com.jerry.pet.MANUAL_THREAD";
    private static final String IMAGE_NOTE="\n[Image attached; not saved]";
    private static final String PREF="manual_chat_open";
    private static final int PICK=74;
    private static final int INK=0xff17181d, SURFACE=0xff24252d, EDGE=0xff41424f,
        WHITE=0xfff5f3ee, MUTED=0xffb8b9c5, GOLD=0xffffd192, USER=0xff3e352c;
    private static final int MAX_TEXT=2200;
    private static final ExecutorService BRAIN=Executors.newSingleThreadExecutor(r->new Thread(r,"Jarvis full chat"));
    private static final Set<String> BUSY=ConcurrentHashMap.newKeySet();
    private static final Map<String,String> FAILURES=new ConcurrentHashMap<>();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private LinearLayout messages;
    private ScrollView scroller;
    private TextView title,state,attachment;
    private EditText composer;
    private Button send;
    private String id;
    private String pickThread;
    private Bitmap image;
    private int selection;
    private boolean decodingImage,oldBusy;
    private final Runnable refresh=new Runnable(){
        @Override public void run(){
            if(isFinishing()||isDestroyed())return;
            if(id!=null&&BUSY.contains(id)!=oldBusy)render(false);
            ui.postDelayed(this,350);
        }
    };

    static Intent launch(Context c){return launch(c,null);}
    static Intent launch(Context c,String thread){
        Intent i=new Intent(c,ChatActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if(thread!=null)i.putExtra(EXTRA,thread);
        return i;
    }
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().setStatusBarColor(INK);getWindow().setNavigationBarColor(INK);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        String requested=saved==null?getIntent().getStringExtra(EXTRA):saved.getString("thread");
        if(requested==null)requested=getSharedPreferences("pet",0).getString(PREF,null);
        id=contains(requested)?requested:mostRecent();
        if(id==null)id=ChatArchive.create(this,false);
        build();
        if(saved!=null){
            composer.setText(saved.getString("draft",""));
            pickThread=saved.getString("pick");
        }
        remember();
        render(true);
    }
    @Override protected void onNewIntent(Intent i){
        super.onNewIntent(i);setIntent(i);
        String thread=i.getStringExtra(EXTRA);
        if(contains(thread))openThread(thread);
    }
    @Override protected void onSaveInstanceState(Bundle saved){
        saved.putString("thread",id);saved.putString("draft",composer.getText().toString());
        saved.putString("pick",pickThread);super.onSaveInstanceState(saved);
    }
    @Override protected void onStart(){super.onStart();ui.removeCallbacks(refresh);ui.post(refresh);}
    @Override protected void onResume(){super.onResume();if(id!=null)render(false);}
    @Override protected void onStop(){ui.removeCallbacks(refresh);super.onStop();}
    @Override protected void onDestroy(){ui.removeCallbacksAndMessages(null);clearImage();super.onDestroy();}

    private void build(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(INK);
        setContentView(root);
        LinearLayout bar=new LinearLayout(this);bar.setOrientation(0);bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8),dp(5),dp(8),dp(5));bar.setBackgroundColor(SURFACE);
        Button back=button("‹",this::finish);back.setContentDescription("Close full chat");bar.addView(back);
        LinearLayout caption=new LinearLayout(this);caption.setOrientation(1);caption.setPadding(dp(6),0,dp(6),0);
        title=label("",18,WHITE,true);title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);caption.addView(title);
        caption.addView(label("OFFLINE CHAT  ·  ON THIS PHONE",10,MUTED,true));
        bar.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        bar.addView(button("Chats",this::history));
        Button more=button("⋮",this::menu);more.setContentDescription("Chat options");bar.addView(more);
        root.addView(bar);

        scroller=new ScrollView(this);scroller.setFillViewport(true);scroller.setClipToPadding(false);
        messages=new LinearLayout(this);messages.setOrientation(1);
        messages.setPadding(dp(14),dp(18),dp(14),dp(12));scroller.addView(messages);
        root.addView(scroller,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(1);
        bottom.setPadding(dp(10),dp(7),dp(10),dp(8));bottom.setBackgroundColor(SURFACE);root.addView(bottom);
        state=label("",12,MUTED,false);state.setPadding(dp(6),0,dp(6),dp(5));bottom.addView(state);
        attachment=label("",13,GOLD,true);attachment.setPadding(dp(6),dp(5),dp(6),dp(8));
        attachment.setOnClickListener(v->clearImage());bottom.addView(attachment);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.BOTTOM);bottom.addView(row);
        Button add=button("＋",this::pickImage);add.setContentDescription("Attach screenshot or photo");row.addView(add);
        composer=new EditText(this);composer.setTextColor(WHITE);composer.setHintTextColor(MUTED);
        composer.setHint("Message Jerry");composer.setTextSize(16);composer.setMaxLines(4);
        composer.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        composer.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        composer.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(MAX_TEXT)});
        composer.setPadding(dp(13),dp(9),dp(13),dp(9));composer.setBackground(bg(INK,EDGE,15));
        row.addView(composer,new LinearLayout.LayoutParams(0,-2,1));
        send=button("Send",this::send);send.setTextColor(GOLD);row.addView(send);
    }

    private void render(boolean bottom){
        if(id==null||title==null)return;
        int previous=scroller.getScrollY();
        boolean following=messages.getHeight()-scroller.getHeight()-previous<dp(75);
        List<ChatArchive.Message> all=ChatArchive.read(this,id);
        title.setText(threadTitle(id));
        messages.removeAllViews();
        if(all.isEmpty()){
            TextView greeting=label("What’s on your mind?",24,WHITE,true);
            greeting.setPadding(dp(10),dp(17),dp(10),dp(9));messages.addView(greeting);
            TextView help=label("Type a question, or use ＋ to pick a photo or screenshot. Replies stay on your phone. Hold a message to copy or share it.",15,MUTED,false);
            help.setPadding(dp(10),0,dp(10),dp(12));messages.addView(help);
        }
        for(ChatArchive.Message item:all)bubble(item);
        oldBusy=BUSY.contains(id);
        updateComposer();
        scroller.post(()->scroller.scrollTo(0,bottom||following?messages.getHeight():previous));
    }
    private void bubble(ChatArchive.Message item){
        int max=Math.min(dp(660),Math.max(dp(125),getResources().getDisplayMetrics().widthPixels-dp(80)));
        LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);
        tile.setPadding(dp(13),dp(8),dp(13),dp(9));
        tile.setBackground(bg(item.user?USER:SURFACE,item.user?0xff766045:EDGE,16));
        TextView who=label(item.user?"YOU":"JERRY",10,item.user?GOLD:MUTED,true);tile.addView(who);
        TextView body=label(item.text,16,WHITE,false);body.setMaxWidth(max);body.setLineSpacing(dp(2),1.03f);
        body.setPadding(0,dp(3),0,0);tile.addView(body);
        View.OnLongClickListener actions=v->{messageActions(item.text);return true;};
        tile.setOnLongClickListener(actions);body.setOnLongClickListener(actions);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);
        p.gravity=item.user?Gravity.END:Gravity.START;p.bottomMargin=dp(10);messages.addView(tile,p);
    }
    private void updateComposer(){
        if(send==null||id==null)return;
        boolean busy=BUSY.contains(id);send.setEnabled(!busy&&!decodingImage);
        String error=FAILURES.get(id);
        state.setText(busy?"Jarvis is thinking…":decodingImage?"Opening selected image…":
            error!=null?error:hasModel()?"Model ready  ·  On-device replies":"Import an offline model in Jerry settings to get replies.");
        attachment.setText("Image attached for this reply  ·  tap to remove");
        attachment.setVisibility(image==null?View.GONE:View.VISIBLE);
    }
    private boolean hasModel(){return GemmaModel.installed(this)||new File(getFilesDir(),"jerry.task").isFile();}

    private void send(){
        String question=composer.getText().toString().trim();
        Bitmap attached=image;
        if(question.isEmpty()&&attached==null)return;
        if(!hasModel()){notice("Import Gemma or a compatible offline model first.");return;}
        if(attached!=null&&!GemmaModel.installed(this)){notice("Import Gemma 4 E2B for images in full chat.");return;}
        if(question.isEmpty())question="Describe this image and summarize important visible text.";
        String current=id;
        if(!reserve(current))return;
        clearError(current);
        String earlier=ChatArchive.context(this,current);
        ChatArchive.append(this,current,true,attached==null?question:question+IMAGE_NOTE);
        image=null;composer.setText("");hideKeyboard();
        generate(current,question,earlier,attached);
        render(true);
    }
    private boolean reserve(String current){
        if(current==null||!contains(current))return false;
        if(BUSY.size()>=3){notice("Finish an existing reply first.");return false;}
        return BUSY.add(current);
    }
    private void generate(String thread,String question,String earlier,Bitmap attached){
        Context app=getApplicationContext();
        BRAIN.execute(()->{
            try{
                String answer=GemmaModel.installed(app)?GemmaBrain.ask(app,question,earlier,attached):LocalBrain.ask(app,question,earlier,attached,null);
                if(answer==null||answer.trim().isEmpty())throw new IllegalStateException();
                ChatArchive.append(app,thread,false,answer.trim());
            }catch(Exception|LinkageError|OutOfMemoryError e){
                if(hasThread(app,thread))FAILURES.put(thread,"Jarvis couldn’t finish offline. Check the model and try again.");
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
        generate(id,"Give a fresh answer to this request, instead of repeating your earlier answer: "+last.text,ChatArchive.context(this,id),null);
        updateComposer();
    }
    private void clearError(String thread){FAILURES.remove(thread);}

    private void pickImage(){
        if(decodingImage||BUSY.contains(id))return;
        if(!GemmaModel.installed(this)){notice("Import Gemma 4 E2B to use image attachments.");return;}
        pickThread=id;
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),PICK);}
        catch(ActivityNotFoundException e){pickThread=null;notice("This phone has no image picker.");}
    }
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);
        if(request!=PICK)return;
        String thread=pickThread;pickThread=null;
        if(code!=RESULT_OK||data==null||data.getData()==null||!Objects.equals(id,thread))return;
        Uri uri=data.getData();int generation=++selection;Context app=getApplicationContext();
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
                image=decoded;updateComposer();
            });
        },"Jarvis chat image picker").start();
    }
    private void clearImage(){
        selection++;decodingImage=false;
        if(image!=null){image.recycle();image=null;}
        updateComposer();
    }

    private void history(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),0,dp(18),0);
        EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Search chats");
        search.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(64)});
        box.addView(search,new LinearLayout.LayoutParams(-1,-2));
        ListView matches=new ListView(this);box.addView(matches,new LinearLayout.LayoutParams(-1,dp(315)));
        ArrayList<ChatArchive.ThreadInfo> shown=new ArrayList<>();
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>());
        matches.setAdapter(adapter);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Chat history").setView(box)
           .setPositiveButton("New chat",(d,w)->newThread()).setNegativeButton("Close",null).create();
        Runnable refresh=()->{
            List<ChatArchive.ThreadInfo> found=ChatArchive.search(this,search.getText().toString());
            shown.clear();shown.addAll(found);
            ArrayList<String> labels=new ArrayList<>();
            DateFormat date=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT);
            for(ChatArchive.ThreadInfo t:shown)
                labels.add(t.title+(t.overlay?"  ·  Floating session":"")+"\n"+date.format(new Date(t.updated)));
            if(labels.isEmpty())labels.add("No matching chats");
            adapter.clear();adapter.addAll(labels);
        };
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){ui.removeCallbacks(refresh);ui.postDelayed(refresh,200);}
            public void afterTextChanged(android.text.Editable s){}
        });
        matches.setOnItemClickListener((parent,view,index,id)->{
            if(index<shown.size()){openThread(shown.get(index).id);dialog.dismiss();}
        });
        dialog.setOnDismissListener(d->ui.removeCallbacks(refresh));
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        refresh.run();
    }
    private void menu(){
        String[] options={"New chat","Rename chat","Generate another reply","Delete chat"};
        new AlertDialog.Builder(this).setTitle("Chat options").setItems(options,(d,choice)->{
            switch(choice){
                case 0:newThread();break;
                case 1:rename();break;
                case 2:regenerate();break;
                case 3:delete();break;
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
        new AlertDialog.Builder(this).setTitle("Delete this chat?")
            .setMessage("This permanently removes its saved messages from Jarvis on this phone.")
            .setPositiveButton("Delete",(d,w)->{
                ChatArchive.delete(this,thread);clearError(thread);
                String next=mostRecent();if(next==null)next=ChatArchive.create(this,false);
                openThread(next);
            }).setNegativeButton("Cancel",null).show();
    }
    private void newThread(){openThread(ChatArchive.create(this,false));}
    private void openThread(String thread){
        if(!contains(thread))return;
        if(!Objects.equals(id,thread)){
            clearImage();hideKeyboard();composer.setText("");id=thread;remember();
        }
        render(true);
    }
    private String mostRecent(){
        List<ChatArchive.ThreadInfo> chats=ChatArchive.list(this);
        for(ChatArchive.ThreadInfo t:chats)if(!t.overlay)return t.id;
        return chats.isEmpty()?null:chats.get(0).id;
    }
    private String threadTitle(String thread){
        for(ChatArchive.ThreadInfo t:ChatArchive.list(this))if(t.id.equals(thread))return t.title;
        return "Chat";
    }
    private boolean contains(String thread){return hasThread(this,thread);}
    private static boolean hasThread(Context c,String thread){
        if(thread!=null)for(ChatArchive.ThreadInfo t:ChatArchive.list(c))if(thread.equals(t.id))return true;
        return false;
    }
    private void remember(){getSharedPreferences("pet",0).edit().putString(PREF,id).apply();}
    private void messageActions(String text){
        new AlertDialog.Builder(this).setTitle("Message").setItems(new String[]{"Copy text","Share text…"},(d,n)->{
            if(n==0){
                ClipboardManager clipboard=getSystemService(ClipboardManager.class);
                if(clipboard==null)return;
                ClipData clip=ClipData.newPlainText("Jarvis message",text);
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
        b.setTextSize(14);b.setMinWidth(dp(44));b.setMinimumWidth(dp(44));
        b.setMinHeight(dp(48));b.setPadding(dp(8),0,dp(8),0);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(SURFACE));b.setOnClickListener(v->click.run());return b;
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
