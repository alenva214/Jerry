package com.jerry.pet;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.ArrayDeque;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A resizable, RAM-only chat overlay. No message leaves the device from this window. */
final class MiniChat {
    private final Context context;
    private final WindowManager windows;
    private final Supplier<Rect> bounds;
    private final Runnable activity;
    private final Consumer<String> submit;
    private final ArrayDeque<Line> history=new ArrayDeque<>();
    private WindowManager.LayoutParams params;
    private LinearLayout card,lines;
    private TextView status;
    private ScrollView scroll;
    private EditText input;
    private boolean busy;
    private String draft="";
    private int lastX=Integer.MIN_VALUE,lastY,lastW,lastH;

    MiniChat(Context c,WindowManager windows,Supplier<Rect> bounds,Runnable activity,Consumer<String> submit){
        this.context=c;this.windows=windows;this.bounds=bounds;this.activity=activity;this.submit=submit;
    }
    boolean visible(){return card!=null;}
    void busy(boolean value){busy=value;if(status!=null)status.setText(value?"JARVIS is working…":"Offline • Enter or tap Send");}
    void addUser(String line){add(true,line);}
    void addReply(String line){add(false,line);}
    void clear(){history.clear();draft="";if(input!=null)input.setText("");if(lines!=null){lines.removeAllViews();empty();}}
    void show(Rect mouse){
        if(card!=null){focus();return;}
        Rect area=bounds.get();
        int w=lastW>0?lastW:dp(340),h=lastH>0?lastH:dp(300);
        int x=lastX!=Integer.MIN_VALUE?lastX:area.centerX()-w/2;
        int y=lastX!=Integer.MIN_VALUE?lastY:Math.max(area.top,mouse==null?area.top+dp(12):mouse.top-h-dp(12));
        params=new WindowManager.LayoutParams(w,h,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.LEFT;
        params.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        params.setTitle("JARVIS mini chat");
        layout(x,y,w,h,false);
        card=new LinearLayout(context){
            @Override public boolean dispatchKeyEvent(KeyEvent event){
                if(event.getKeyCode()==KeyEvent.KEYCODE_BACK&&event.getAction()==KeyEvent.ACTION_UP){close();return true;}
                return super.dispatchKeyEvent(event);
            }
        };
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14),dp(8),dp(14),dp(5));
        card.setBackground(fill(0xff221e2a,18,0xff5b4b6a));
        LinearLayout header=row();
        TextView title=text("JARVIS  ·  mini chat",17,0xffffd093);title.setTypeface(null,Typeface.BOLD);
        title.setContentDescription("JARVIS mini chat. Drag the title to move the window.");
        header.addView(title,new LinearLayout.LayoutParams(0,dp(42),1));
        movement(title,false);
        TextView close=text("×",25,0xfff8e9ff);close.setGravity(Gravity.CENTER);
        close.setContentDescription("Close JARVIS mini chat");close.setOnClickListener(v->close());
        header.addView(close,new LinearLayout.LayoutParams(dp(42),dp(42)));
        card.addView(header);
        scroll=new ScrollView(context);scroll.setFillViewport(true);
        lines=new LinearLayout(context);lines.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(lines,new ScrollView.LayoutParams(-1,-2));
        card.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(history.isEmpty())empty();else for(Line line:history)drawLine(line);
        status=text("",11,0xffbfb2ca);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        card.addView(status);busy(busy);
        LinearLayout compose=row();
        input=new EditText(context);
        input.setTextSize(14);input.setTextColor(0xfff9f2fa);input.setHintTextColor(0xffbfb2ca);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setSingleLine(true);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(900)});
        input.setContentDescription("Message to JARVIS");input.setHint("Type to JARVIS");
        input.setPadding(dp(11),dp(6),dp(11),dp(6));input.setBackground(fill(0xff302938,13,0xff51445c));
        input.setText(draft);input.setSelection(input.length());
        input.setOnEditorActionListener((v,id,event)->{
            if(id!=EditorInfo.IME_ACTION_SEND&&(event==null||event.getKeyCode()!=KeyEvent.KEYCODE_ENTER))return false;
            if(event==null||event.getAction()==KeyEvent.ACTION_UP)send();
            return true;
        });
        compose.addView(input,new LinearLayout.LayoutParams(0,dp(46),1));
        TextView send=text("Send",13,0xff2d1930);send.setGravity(Gravity.CENTER);
        send.setTypeface(null,Typeface.BOLD);send.setBackground(fill(0xffffc78b,13,0xffe1a46d));
        send.setOnClickListener(v->send());send.setContentDescription("Send message to JARVIS");
        LinearLayout.LayoutParams sendSize=new LinearLayout.LayoutParams(dp(57),dp(44));
        sendSize.leftMargin=dp(7);compose.addView(send,sendSize);
        card.addView(compose);
        TextView resize=text("↘  Resize",11,0xffcfc3d7);resize.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
        resize.setContentDescription("Drag to resize JARVIS mini chat");
        movement(resize,true);card.addView(resize,new LinearLayout.LayoutParams(-1,dp(26)));
        try{windows.addView(card,params);}
        catch(RuntimeException e){card=null;input=null;lines=null;status=null;scroll=null;throw e;}
        bottom();focus();
    }
    void close(){
        if(card==null)return;
        draft=input==null?"":input.getText().toString();
        lastX=params.x;lastY=params.y;lastW=params.width;lastH=params.height;
        try{
            if(input!=null)context.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);
            windows.removeViewImmediate(card);
        }catch(RuntimeException ignored){}
        card=null;input=null;scroll=null;lines=null;status=null;
    }
    void reclamp(){if(params!=null&&card!=null)layout(params.x,params.y,params.width,params.height,true);}
    private void send(){
        if(input==null)return;
        String value=input.getText().toString().trim();
        if(value.isEmpty())return;
        if(busy){Toast.makeText(context,"Wait for JARVIS to finish the current reply.",Toast.LENGTH_SHORT).show();return;}
        input.setText("");draft="";
        submit.accept(value);
    }
    private void focus(){
        EditText editor=input;if(editor==null)return;
        editor.requestFocus();
        editor.postDelayed(()->{
            if(input!=editor)return;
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
        ChatDock fit=ChatDock.clamp(area.left,area.top,area.right,area.bottom,x,y,w,h,dp(240),dp(190));
        params.x=fit.x;params.y=fit.y;params.width=fit.w;params.height=fit.h;
        if(update&&card!=null)try{windows.updateViewLayout(card,params);}catch(RuntimeException ignored){}
    }
    private void add(boolean user,String value){
        String clipped=value.length()>1600?value.substring(0,1600):value;
        Line line=new Line(user,clipped);
        boolean limited=history.size()>=24;
        if(limited)history.removeFirst();
        history.addLast(line);
        if(lines==null)return;
        if(history.size()==1)lines.removeAllViews();
        else if(limited)lines.removeViewAt(0);
        drawLine(line);bottom();
    }
    private void drawLine(Line line){
        TextView bubble=text((line.user?"You\n":"JARVIS\n")+line.value,14,line.user?0xffffebd8:0xfffaf3ff);
        bubble.setPadding(dp(11),dp(7),dp(11),dp(7));
        bubble.setBackground(fill(line.user?0xff4b3440:0xff322642,13,0xff4d3c5c));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
        lp.gravity=line.user?Gravity.RIGHT:Gravity.LEFT;lp.bottomMargin=dp(6);
        lines.addView(bubble,lp);
    }
    private void empty(){
        TextView hint=text("Type a command or ask a question. Voice still works from the mouse.",13,0xffcabdd2);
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
        final boolean user;final String value;
        Line(boolean user,String value){this.user=user;this.value=value;}
    }
}
