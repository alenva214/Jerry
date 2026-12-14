package com.jerry.pet;

import android.content.Context;
import android.graphics.Typeface;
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
    private final Runnable touch,screenshot;
    private final Consumer<String> result;
    private LinearLayout page;

    OrbRoutines(Context c,MiniChat chat,Runnable touch,Runnable screenshot,Consumer<String> result){
        this.c=c;this.chat=chat;this.touch=touch;this.screenshot=screenshot;this.result=result;store=new RoutineStore(c);
    }
    private void page(String title,Runnable back){
        page=new LinearLayout(c);page.setOrientation(LinearLayout.VERTICAL);
        button("‹ "+(back==null?"Chat":"Routines"),back==null?chat::endInline:back);
        label(title,18).setTypeface(null,Typeface.BOLD);
    }
    void tools(){
        page("Jarvis tools",null);
        button("Teach or run a routine",this::library);
        button("Capture & describe screen",screenshot);
        label("Android asks before sharing a screen. Your reply joins this chat.",13);
        chat.showInline(page);
    }
    void library(){
        page("Routines",null);
        label("Pick actions to teach Jarvis. Review them before every run.",13);
        button("+ Teach a routine",()->edit(null));
        for(RoutineSpec r:store.read()){
            button(r.name,()->preview(r));
        }
        chat.showInline(page);
    }
    void open(String name){
        RoutineSpec match=store.find(name);
        if(match!=null){preview(match);return;}
        library();result.accept("No routine called "+name+".");
    }
    private void edit(RoutineSpec previous){
        page(previous==null?"Teach a routine":"Edit "+previous.name,this::library);
        EditText name=field("Routine name",32,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        CheckBox checklist=new CheckBox(c);
        checklist.setTextColor(0xffffe5c8);checklist.setText("1. Show my checklist");page.addView(checklist);
        label("2. Start a timer (optional)",14);
        EditText timer=field("Minutes",3,InputType.TYPE_CLASS_NUMBER);
        label("3. Open a screen (optional)",14);
        RoutineSpec.Target[] targets=RoutineSpec.Target.values();
        final RoutineSpec.Target[] target={previous==null?RoutineSpec.Target.NONE:previous.target};
        RadioGroup group=new RadioGroup(c);
        for(RoutineSpec.Target value:targets){
            RadioButton b=new RadioButton(c);b.setId(View.generateViewId());b.setText(value.label);
            b.setTextColor(0xffffe5c8);group.addView(b);if(value==target[0])group.check(b.getId());
            b.setOnClickListener(v->{target[0]=value;touch.run();});
        }
        page.addView(group);
        if(previous!=null){
            name.setText(previous.name);checklist.setChecked(previous.checklist);
            if(previous.minutes>0)timer.setText(Integer.toString(previous.minutes));
        }
        checklist.setOnCheckedChangeListener((v,checked)->touch.run());
        TextView error=label("",13);
        button("Save and preview",()->{
            String title=name.getText().toString(),raw=timer.getText().toString().trim();
            if(!RoutineSpec.validName(title)){name.setError("Use 1–32 letters, digits, spaces, dashes or underscores.");return;}
            try{
                RoutineSpec entry=new RoutineSpec(previous==null?UUID.randomUUID().toString():previous.id,
                    title,previous==null?title:previous.timerLabel,checklist.isChecked(),
                    raw.isEmpty()?0:Integer.parseInt(raw),target[0]);
                String failure=store.save(entry,previous!=null);
                if(failure!=null){error.setText(failure);return;}
                preview(entry);
            }catch(IllegalArgumentException e){error.setText("Pick at least one action. A timer can be up to 120 minutes.");}
        });
        chat.showInline(page);
    }
    private void preview(RoutineSpec r){
        page(r.name,this::library);
        label(RoutineRunner.preview(c,r),14);
        if(RoutineRunner.hasActions(r)){
            button("Run routine",()->{
                // Clear the review before any action so one confirmation can run once.
                chat.endInline();result.accept(RoutineRunner.run(c,r));
            });
        }else button("Done",chat::endInline);
        button("Edit routine",()->edit(r));
        if(r.minutes>0)button("Stop routine timer",()->result.accept(TimerBell.cancel(c,r.timerName())?
            "Routine timer stopped.":"No active timer for this routine."));
        chat.showInline(page);
    }
    private EditText field(String hint,int limit,int type){
        EditText f=new EditText(c);f.setSingleLine(true);f.setInputType(type);
        f.setTextColor(0xffffe5c8);f.setHintTextColor(0xffd2bfae);f.setHint(hint);
        f.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|
            android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        f.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        f.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int n,int k){}
            public void onTextChanged(CharSequence s,int a,int prior,int n){touch.run();}
            public void afterTextChanged(Editable e){}
        });
        page.addView(f,new LinearLayout.LayoutParams(-1,-2));return f;
    }
    private TextView label(String value,int size){
        TextView v=new TextView(c);v.setText(value);v.setTextSize(size);v.setTextColor(0xffffe5c8);
        page.addView(v,new LinearLayout.LayoutParams(-1,-2));return v;
    }
    private void button(String label,Runnable action){
        Button b=new Button(c);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->{touch.run();action.run();});
        page.addView(b,new LinearLayout.LayoutParams(-1,-2));
    }
}
