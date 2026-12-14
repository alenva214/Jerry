package com.jerry.pet;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.view.View;
import android.widget.*;
import java.util.UUID;
import java.util.function.Consumer;

/** Inline editor and explicit run review. Only the existing fixed Android actions can run. */
final class OrbRoutines {
    private final Context c;
    private final MiniChat chat;
    private final RoutineStore store;
    private final Runnable touch,screenshot,chooseImage,markScreen,markCurrent;
    private final Consumer<String> result;
    private final java.util.function.BooleanSupplier clearImage;
    private LinearLayout page,content;

    OrbRoutines(Context c,MiniChat chat,Runnable touch,Runnable screenshot,Runnable chooseImage,Runnable markScreen,Runnable markCurrent,java.util.function.BooleanSupplier clearImage,Consumer<String> result){
        this.c=c;this.chat=chat;this.touch=touch;this.screenshot=screenshot;this.chooseImage=chooseImage;this.markScreen=markScreen;this.markCurrent=markCurrent;this.clearImage=clearImage;this.result=result;store=new RoutineStore(c);
    }
    private void page(String title,Runnable back){
        page=new LinearLayout(c);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(2),dp(4),dp(2),dp(8));content=page;
        button("‹ "+(back==null?"Chat":"Routines"),back==null?chat::endInline:back);
        label(title,18).setTypeface(null,Typeface.BOLD);
    }
    void tools(){
        page("Friday tools",null);
        button("Teach or run a routine",this::library);
        button("Capture & describe screen",screenshot);
        button("Capture & mark screen",markScreen);
        if(ImageHold.hasImage()){
            label("Image in this chat · included with follow-up questions",13);
            button("Mark current screenshot",markCurrent);
            button("Remove current image",()->{if(clearImage.getAsBoolean())tools();});
        }else label("No image in this chat",13);
        button("Choose screenshot or photo",chooseImage);
        label("Android asks before sharing a screen. Your reply joins this chat.",13);
        chat.showInline(page);
    }
    void library(){
        page("Routines",null);
        label("Bundle actions you use together. Friday previews them before it changes anything.",13);
        for(RoutineSpec r:store.read()){
            card(r.name);
            label(summary(r),12);
            button("Review routine",()->preview(r));
        }
        content=page;
        button("+ Teach a routine",()->edit(null));
        card("Start with a template");
        button("Study sprint · Checklist + 25 min",()->edit(null,"Study sprint",true,25,20,RoutineSpec.Target.CLOCK));
        button("Quiet work · Media + phone settings",()->edit(null,"Quiet work",false,0,0,RoutineSpec.Target.DND));
        chat.showInline(page);
    }
    void open(String name){
        RoutineSpec match=store.find(name);
        if(match!=null){preview(match);return;}
        library();result.accept("No routine called "+name+".");
    }
    private void edit(RoutineSpec previous){
        edit(previous,previous==null?"":previous.name,previous!=null&&previous.checklist,previous==null?0:previous.minutes,
            previous==null?-1:previous.volume,previous==null?RoutineSpec.Target.NONE:previous.target);
    }
    private void edit(RoutineSpec previous,String initialName,boolean check,int mins,int sound,RoutineSpec.Target screen){
        page(previous==null?"Teach a routine":"Edit "+previous.name,this::library);
        card("Routine name");
        EditText name=field("Routine name",32,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        card("01  ·  Checklist and sound");
        CheckBox checklist=new CheckBox(c);
        checklist.setTextColor(0xffe4edff);checklist.setText("Show my checklist");content.addView(checklist);
        EditText volume=field("Media volume % (optional)",3,InputType.TYPE_CLASS_NUMBER);
        card("02  ·  Countdown");
        EditText timer=field("Minutes",3,InputType.TYPE_CLASS_NUMBER);
        card("03  ·  Finish on a screen");
        label("Pick Phone Clock to send the timer there instead of keeping it in Friday.",12);
        RoutineSpec.Target[] targets=RoutineSpec.Target.values();
        final RoutineSpec.Target[] target={screen};
        RadioGroup group=new RadioGroup(c);
        for(RoutineSpec.Target value:targets){
            RadioButton b=new RadioButton(c);b.setId(View.generateViewId());b.setText(value.label);
            b.setTextColor(0xffe4edff);group.addView(b);if(value==target[0])group.check(b.getId());
            b.setOnClickListener(v->{target[0]=value;touch.run();});
        }
        content.addView(group);
        name.setText(initialName);checklist.setChecked(check);
        if(mins>0)timer.setText(Integer.toString(mins));
        if(sound>=0)volume.setText(Integer.toString(sound));
        content=page;
        checklist.setOnCheckedChangeListener((v,checked)->touch.run());
        TextView error=label("",13);
        button("Save and preview",()->{
            String title=name.getText().toString(),raw=timer.getText().toString().trim();
            if(!RoutineSpec.validName(title)){name.setError("Use 1–32 letters, digits, spaces, dashes or underscores.");return;}
            try{
                RoutineSpec entry=new RoutineSpec(previous==null?UUID.randomUUID().toString():previous.id,
                    title,previous==null?title:previous.timerLabel,checklist.isChecked(),
                    raw.isEmpty()?0:Integer.parseInt(raw),target[0],volume.length()==0?-1:Integer.parseInt(volume.getText().toString()));
                String failure=store.save(entry,previous!=null);
                if(failure!=null){error.setText(failure);return;}
                preview(entry);
            }catch(IllegalArgumentException e){error.setText("Pick at least one action. Check that minutes are 0–120 and volume is 0–100%.");}
        });
        chat.showInline(page);
    }
    private void preview(RoutineSpec r){
        page(r.name,this::library);
        card("Before you run");
        label(RoutineRunner.preview(c,r),14);
        content=page;
        if(RoutineRunner.hasActions(r)){
            button("Run routine",()->{
                // Clear the review before any action so one confirmation can run once.
                chat.endInline();result.accept(RoutineRunner.run(c,r));
            });
        }else button("Done",chat::endInline);
        button("Edit routine",()->edit(r));
        if(r.jarvisTimer())button("Stop Friday timer",()->result.accept(TimerBell.cancel(c,r.timerName())?
            "Routine timer stopped.":"No active timer for this routine."));
        if(r.phoneTimer())label("Pause or cancel this timer in Phone Clock.",13);
        chat.showInline(page);
    }
    private EditText field(String hint,int limit,int type){
        EditText f=new EditText(c);f.setSingleLine(true);f.setInputType(type);
        f.setTextColor(0xffe4edff);f.setHintTextColor(0xffaeb8db);f.setHint(hint);
        f.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|
            android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        f.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        f.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int n,int k){}
            public void onTextChanged(CharSequence s,int a,int prior,int n){touch.run();}
            public void afterTextChanged(Editable e){}
        });
        content.addView(f,new LinearLayout.LayoutParams(-1,-2));return f;
    }
    private TextView label(String value,int size){
        TextView v=new TextView(c);v.setText(value);v.setTextSize(size);v.setTextColor(0xffe4edff);
        content.addView(v,new LinearLayout.LayoutParams(-1,-2));return v;
    }
    private int dp(int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    private void card(String title){
        LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(9),dp(6),dp(9),dp(6));
        GradientDrawable fill=new GradientDrawable();fill.setColor(0xe6222946);fill.setCornerRadius(dp(12));
        fill.setStroke(dp(1),0xff465286);box.setBackground(fill);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(7);
        page.addView(box,lp);content=box;label(title,15).setTypeface(null,Typeface.BOLD);
    }
    private String summary(RoutineSpec r){
        java.util.List<String> things=new java.util.ArrayList<>();
        if(r.checklist)things.add("Checklist");
        if(r.volume>=0)things.add("Volume "+r.volume+"%");
        if(r.minutes>0)things.add(r.minutes+" min"+(r.phoneTimer()?" in Clock":""));
        if(r.target!=RoutineSpec.Target.NONE&&!r.phoneTimer())things.add(r.target.label);
        return String.join(" · ",things);
    }
    private void button(String label,Runnable action){
        Button b=new Button(c);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->{touch.run();action.run();});
        content.addView(b,new LinearLayout.LayoutParams(-1,-2));
    }
}
