package com.jerry.pet;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.List;
import java.util.ArrayDeque;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A resizable view of the current local session. Images and microphone recordings are not stored. */
final class MiniChat {
    private final Context context;
    private final WindowManager windows;
    private String assistantName(){return ProfileScope.of(context).nameForUser();}
    private ChatPalette palette(){return ChatPalette.of(context);}
    private int accent(){return palette().accent;}
    private final Supplier<Rect> bounds;
    private final Runnable activity, openFull, openTools;
    private final Consumer<String> submit;
    private final ArrayDeque<Line> history=new ArrayDeque<>();
    private WindowManager.LayoutParams params;
    private LinearLayout card,lines,compose;
    private ScrollView inline;
    private TextView status;
    private ScrollView scroll;
    private EditText input;
    private boolean busy, waitingForFull;
    private String draft="";
    private int lastX=Integer.MIN_VALUE,lastY,lastW,lastH;

    MiniChat(Context c,WindowManager windows,Supplier<Rect> bounds,Runnable activity,Consumer<String> submit,Runnable openFull,Runnable openTools){
        this.context=c;this.windows=windows;this.bounds=bounds;this.activity=activity;this.submit=submit;this.openFull=openFull;this.openTools=openTools;
    }
    boolean visible(){return card!=null;}
    void busy(boolean value){busy=value;if(status!=null)status.setText(value?"Working…":"Same live conversation");}
    boolean fullCheck(boolean waiting){boolean changed=waitingForFull!=waiting;waitingForFull=waiting;return changed;}
    void sync(List<ChatArchive.Message> saved){
        history.clear();
        int remaining=Math.max(0,saved.size()-60);
        for(int i=remaining;i<saved.size();i++){
            ChatArchive.Message entry=saved.get(i);
            history.addLast(new Line(entry.user,entry.text,entry.activityFlags));
        }
        if(lines==null)return;
        lines.removeAllViews();
        if(history.isEmpty())empty();
        else for(Line line:history)drawLine(line);
        bottom();
    }
    void clear(){history.clear();draft="";if(input!=null)input.setText("");if(lines!=null){lines.removeAllViews();empty();}}
    void show(Rect mouse){show(mouse,true);}
    void show(Rect mouse,boolean keyboard){
        if(card!=null){if(keyboard&&inline==null)focus();return;}
        Rect area=bounds.get();
        int w=lastW>0?lastW:ChatDock.defaultWidth(area.width(),dp(224),dp(276)),h=lastH>0?lastH:dp(254);
        int x=lastX!=Integer.MIN_VALUE?lastX:area.centerX()-w/2;
        int y=lastX!=Integer.MIN_VALUE?lastY:Math.max(area.top,mouse==null?area.top+dp(12):mouse.top-h-dp(12));
        params=new WindowManager.LayoutParams(w,h,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.LEFT;
        params.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        params.setTitle(assistantName()+" mini chat");
        layout(x,y,w,h,false);
        card=new LinearLayout(context){
            @Override public boolean dispatchKeyEvent(KeyEvent event){
                if(event.getKeyCode()==KeyEvent.KEYCODE_BACK&&event.getAction()==KeyEvent.ACTION_UP){if(inline!=null)endInline();else close();return true;}
                return super.dispatchKeyEvent(event);
            }
        };
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10),dp(3),dp(10),dp(4));
        card.setBackground(fill(palette().surface,20,palette().border));
        card.setElevation(dp(9));
        LinearLayout header=row();
        TextView title=text(assistantName(),15,accent());title.setTypeface(null,Typeface.BOLD);
        title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setContentDescription(assistantName()+" mini chat. Drag the title to move the window.");
        header.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
        movement(title,false);
        TextView routines=text("≡",20,accent());routines.setGravity(Gravity.CENTER);
        routines.setContentDescription("Open "+assistantName()+" tools");
        routines.setOnClickListener(v->openTools.run());
        header.addView(routines,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView expand=text("↗",20,accent());expand.setGravity(Gravity.CENTER);
        expand.setContentDescription("Open this conversation in full chat");
        expand.setOnClickListener(v->openFull.run());
        header.addView(expand,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView close=text("×",25,palette().text);close.setGravity(Gravity.CENTER);
        close.setContentDescription("Close mini chat");close.setOnClickListener(v->close());
        header.addView(close,new LinearLayout.LayoutParams(dp(48),dp(48)));
        card.addView(header);
        View divider=new View(context);divider.setBackgroundColor(palette().border);
        card.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        scroll=new ScrollView(context);scroll.setFillViewport(true);
        lines=new LinearLayout(context);lines.setOrientation(LinearLayout.VERTICAL);
        lines.setPadding(0,dp(7),0,dp(4));
        scroll.addView(lines,new ScrollView.LayoutParams(-1,-2));
        scroll.setOnTouchListener((view,event)->{activity.run();return false;});
        card.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(history.isEmpty())empty();else for(Line line:history)drawLine(line);
        status=text("",11,palette().muted);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        card.addView(status);busy(busy);
        compose=row();
        input=new EditText(context);
        input.setTextSize(14);input.setTextColor(palette().text);input.setHintTextColor(palette().muted);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND|EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setSingleLine(true);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(900)});
        input.setContentDescription("Message to "+assistantName());input.setHint("Message "+assistantName());
        input.setPadding(dp(11),dp(6),dp(11),dp(6));input.setBackground(fill(palette().raised,17,palette().border));
        input.setText(draft);input.setSelection(input.length());
        input.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){activity.run();}
            public void afterTextChanged(android.text.Editable s){}
        });
        input.setOnEditorActionListener((v,id,event)->{
            if(id!=EditorInfo.IME_ACTION_SEND&&(event==null||event.getKeyCode()!=KeyEvent.KEYCODE_ENTER))return false;
            if(event==null||event.getAction()==KeyEvent.ACTION_UP)send();
            return true;
        });
        compose.addView(input,new LinearLayout.LayoutParams(0,dp(48),1));
        TextView send=text("↑",21,palette().ink);send.setGravity(Gravity.CENTER);
        send.setTypeface(null,Typeface.BOLD);send.setBackground(fill(accent(),16,accent()));
        send.setOnClickListener(v->send());send.setContentDescription("Send message to "+assistantName());
        LinearLayout.LayoutParams sendSize=new LinearLayout.LayoutParams(dp(48),dp(48));
        sendSize.leftMargin=dp(7);compose.addView(send,sendSize);
        card.addView(compose);
        TextView resize=text("↘  Resize",11,palette().muted);resize.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
        resize.setContentDescription("Drag to resize "+assistantName()+" mini chat");
        movement(resize,true);card.addView(resize,new LinearLayout.LayoutParams(-1,dp(26)));
        try{windows.addView(card,params);}
        catch(RuntimeException e){card=null;input=null;lines=null;status=null;scroll=null;throw e;}
        bottom();if(keyboard)focus();else{card.setFocusableInTouchMode(true);card.requestFocus();}
    }
    void close(){
        if(card==null)return;
        draft=input==null?"":input.getText().toString();
        lastX=params.x;lastY=params.y;lastW=params.width;lastH=params.height;
        try{
            hideKeyboard();
            windows.removeViewImmediate(card);
        }catch(RuntimeException ignored){}
        card=null;input=null;scroll=null;lines=null;status=null;inline=null;compose=null;
    }
    void showInline(View panel){
        if(card==null)return;
        hideKeyboard();
        if(inline!=null)card.removeView(inline);
        inline=new ScrollView(context);inline.setFillViewport(true);
        inline.addView(panel,new ScrollView.LayoutParams(-1,-2));
        scroll.setVisibility(View.GONE);status.setVisibility(View.GONE);compose.setVisibility(View.GONE);
        card.addView(inline,1,new LinearLayout.LayoutParams(-1,0,1));
        card.setFocusableInTouchMode(true);card.requestFocus();
        activity.run();
    }
    void endInline(){
        if(inline==null)return;
        hideKeyboard();
        card.removeView(inline);inline=null;
        scroll.setVisibility(View.VISIBLE);status.setVisibility(View.VISIBLE);compose.setVisibility(View.VISIBLE);
        card.requestFocus();activity.run();bottom();
    }
    private void hideKeyboard(){
        try{context.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(card.getWindowToken(),0);}
        catch(RuntimeException ignored){}
    }
    void reclamp(){if(params!=null&&card!=null)layout(params.x,params.y,params.width,params.height,true);}
    private void send(){
        if(input==null)return;
        String value=input.getText().toString().trim();
        if(value.isEmpty())return;
        if(busy){Toast.makeText(context,"Wait for "+assistantName()+" to finish the current reply.",Toast.LENGTH_SHORT).show();return;}
        input.setText("");draft="";
        submit.accept(value);
    }
    private void focus(){
        EditText editor=input;if(editor==null)return;
        editor.requestFocus();
        editor.postDelayed(()->{
            if(input!=editor||inline!=null)return;
            try{context.getSystemService(InputMethodManager.class).showSoftInput(editor,InputMethodManager.SHOW_IMPLICIT);}
            catch(RuntimeException ignored){}
        },160);
    }
    private void movement(View grip,boolean resize){
        grip.setOnTouchListener(new View.OnTouchListener(){
            float sx,sy;int x,y,w,h;
            @Override public boolean onTouch(View v,MotionEvent e){
                if(params==null)return false;
                if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
                    sx=e.getRawX();sy=e.getRawY();x=params.x;y=params.y;w=params.width;h=params.height;
                    activity.run();return true;
                }
                if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
                    int dx=Math.round(e.getRawX()-sx),dy=Math.round(e.getRawY()-sy);
                    if(resize){
                        Rect area=bounds.get();
                        layout(x,y,Math.min(w+dx,area.right-x),Math.min(h+dy,area.bottom-y),true);
                    }else layout(x+dx,y+dy,w,h,true);
                    activity.run();return true;
                }
                return true;
            }
        });
    }
    private void layout(int x,int y,int w,int h,boolean update){
        Rect area=bounds.get();
        ChatDock fit=ChatDock.clamp(area.left,area.top,area.right,area.bottom,x,y,w,h,dp(222),dp(212));
        params.x=fit.x;params.y=fit.y;params.width=fit.w;params.height=fit.h;
        if(update&&card!=null)try{windows.updateViewLayout(card,params);}catch(RuntimeException ignored){}
    }
    private void drawLine(Line line){
        TextView bubble=text(line.value,14,palette().text);
        if(!line.user)ChatMarkdown.apply(bubble,line.value);
        bubble.setPadding(dp(11),dp(7),dp(11),dp(7));
        bubble.setBackground(line.user?fill(palette().raised,15,palette().border):fill(palette().canvas,15,palette().border));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
        lp.gravity=line.user?Gravity.RIGHT:Gravity.LEFT;lp.bottomMargin=dp(6);
        if(line.user||line.activityFlags==0)lines.addView(bubble,lp);
        else{
            LinearLayout tile=new LinearLayout(context);tile.setOrientation(LinearLayout.VERTICAL);
            tile.addView(bubble,new LinearLayout.LayoutParams(-2,-2));
            AgentActivityDisclosure.attach(context,tile,line.activityFlags,palette().muted);
            lines.addView(tile,lp);
        }
    }
    private void empty(){
        TextView hint=text("Type a message or speak to "+assistantName()+". Both stay in this chat.",13,palette().muted);
        hint.setPadding(dp(4),dp(8),dp(4),dp(4));lines.addView(hint);
    }
    private void bottom(){ScrollView view=scroll;if(view!=null)view.post(()->view.scrollTo(0,view.getChildAt(0).getHeight()));}
    private LinearLayout row(){LinearLayout r=new LinearLayout(context);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
    private TextView text(String value,int size,int color){TextView t=new TextView(context);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    private int dp(int n){return Math.round(n*context.getResources().getDisplayMetrics().density);}
    private GradientDrawable fill(int color,int radius,int outline){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),outline);return d;
    }
    private static final class Line {
        final boolean user;final String value;final int activityFlags;
        Line(boolean user,String value,int flags){this.user=user;this.value=value;this.activityFlags=flags;}
    }
}
