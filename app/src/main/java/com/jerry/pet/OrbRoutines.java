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
    private java.util.function.Predicate<ContactCommand> callReview;
    private Consumer<String> pocketTools;
    private Runnable toolkit;
    private Consumer<android.content.Intent> openTool;
    void enableAdvancedTools(Consumer<android.content.Intent> action){openTool=action;}
    void enableToolkit(Runnable action){toolkit=action;}
    void enablePocketTools(Consumer<String> consumer){pocketTools=consumer;}
    void enableCallReview(java.util.function.Predicate<ContactCommand> review){callReview=review;}
    private java.util.function.BooleanSupplier workflowLive=()->false;
    private java.util.function.BiConsumer<String,Consumer<String>> workflowPlanner;
    void enableWorkflows(java.util.function.BooleanSupplier live,
                         java.util.function.BiConsumer<String,Consumer<String>> planner){
        workflowLive=live;workflowPlanner=planner;
    }

    OrbRoutines(Context c,MiniChat chat,Runnable touch,Runnable screenshot,Runnable chooseImage,Runnable markScreen,Runnable markCurrent,java.util.function.BooleanSupplier clearImage,Consumer<String> result){
        this.c=c;this.chat=chat;this.touch=touch;this.screenshot=screenshot;this.chooseImage=chooseImage;this.markScreen=markScreen;this.markCurrent=markCurrent;this.clearImage=clearImage;this.result=result;store=new RoutineStore(c);
    }
    private void page(String title,Runnable back){
        page(title,back,back==null?"Chat":"Routines");
    }
    private void page(String title,Runnable back,String backLabel){
        page=new LinearLayout(c);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(2),dp(4),dp(2),dp(8));content=page;
        button("‹ "+backLabel,back==null?chat::endInline:back);
        label(title,18).setTypeface(null,Typeface.BOLD);
    }
    void tools(){
        page(ProfileScope.of(c).nameForUser()+" tools",null);
        card("Tasks and calls");
        button("Teach or run a routine",this::library);
        button("Plan a workflow",()->editWorkflow(""));
        if(openTool!=null)button("Task queue",()->openTool.accept(BrainDumpActivity.launch(c)));
        if(openTool!=null)button("Task activity",()->openTool.accept(WorkflowTimelineActivity.launch(c)));
        if(openTool!=null)button("Agent readiness",()->openTool.accept(AgentReadinessActivity.launch(c)));
        if(callReview!=null)button("Call a contact or number",this::call);
        card("Phone and air gestures");
        if(pocketTools!=null){
            button("Phone status",this::phoneStatus);
            button("Air gestures",this::airGestures);
        }
        if(openTool!=null){
            button("App time",()->openTool.accept(LocalUsageActivity.launch(c)));
            button("Motion watch",()->openTool.accept(MotionWatchActivity.launch(c)));
            button("Android assistant shortcut",()->openTool.accept(new android.content.Intent(c,AssistantRoleActivity.class)));
        }
        card("Translation and images");
        if(openTool!=null)button("Speak and translate",()->openTool.accept(VoiceTranslateActivity.launch(c)));
        if(pocketTools!=null)button("Translate on this phone",this::translate);
        button("Capture & describe screen",screenshot);
        button("Capture & mark screen",markScreen);
        if(ImageHold.hasImage(c)){
            label("Image in this chat · included with follow-up questions",13);
            button("Mark current screenshot",markCurrent);
            if(pocketTools!=null)button("Solve or read current image",this::imageTools);
            button("Remove current image",()->{if(clearImage.getAsBoolean())tools();});
        }else label("No image in this chat",13);
        button("Choose screenshot or photo",chooseImage);
        if(openTool!=null)button("Take a photo and ask",()->openTool.accept(CameraAskActivity.launch(c)));
        label("Android asks before sharing a screen. Your reply joins this chat.",13);
        if(openTool!=null){
            card("Documents and records");
            button("Open or copy a text document",()->openTool.accept(NativeDocumentActivity.launch(c)));
            button("Expense log",()->openTool.accept(ExpenseActivity.launch(c,ProfileScope.of(c).value)));
            button("Review pasted inbox text",()->openTool.accept(IntakeInboxActivity.launch(c,ProfileScope.of(c).value)));
            card("Optional online tools");
            button("Live information",()->openTool.accept(PublicInfoActivity.launch(c)));
            button("Home Assistant lights",()->openTool.accept(HomeLightActivity.launch(c)));
        }
        if(toolkit!=null){card("Files and permissions");button("Open app toolbox",toolkit);}
        chat.showInline(page);
    }
    private void airGestures(){
        page("Air gestures",this::tools,"Tools");
        AirGesturePanel panel=new AirGesturePanel(c,workflowLive,screenshot);
        page.addView(panel,new LinearLayout.LayoutParams(-1,-2));
        chat.showInline(page);
    }
    private void phoneStatus(){
        page("Phone status",this::tools,"Tools");
        label(PhoneStatus.read(c),14);
        button("Refresh",this::phoneStatus);
        chat.showInline(page);
    }
    private void translate(){
        page("Translate on this phone",this::tools,"Tools");
        label("Choose a language and enter text. Gemma translates locally; the result joins this chat.",13);
        Spinner languages=new Spinner(c);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(c,android.R.layout.simple_spinner_item,PocketTools.LANGUAGES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        languages.setAdapter(adapter);content.addView(languages);
        EditText text=field("Text to translate",1000,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        text.setSingleLine(false);text.setMinLines(2);text.setSaveEnabled(false);
        button("Translate",()->{
            String value=text.getText().toString().trim();
            if(value.isEmpty()){text.setError("Enter text to translate.");return;}
            submitPocket("Translate to "+languages.getSelectedItem()+": "+value);
        });
        chat.showInline(page);
    }
    private void imageTools(){
        page("Solve or read current image",this::tools,"Tools");
        label("Gemma uses only the image you already chose or captured. Nothing goes to the cloud.",13);
        button("Solve visible math",()->submitPocket("Solve math in current image"));
        button("Explain visible error",()->submitPocket("Explain error in current image"));
        button("Read receipt total",()->submitPocket("Read receipt in current image"));
        chat.showInline(page);
    }
    private void submitPocket(String request){
        chat.endInline();pocketTools.accept(request);
    }
    private void call(){
        page("Call a contact or number",this::tools,"Tools");
        label("Enter a saved name or phone number. You’ll review the recipient before calling.",13);
        EditText recipient=field("Contact name or number",75,InputType.TYPE_CLASS_TEXT);
        recipient.setSaveEnabled(false);
        TextView note=label("",13);
        button("Review recipient",()->{
            ContactCommand command=ContactCommand.parse("Call "+recipient.getText().toString().trim());
            if(command.kind!=ContactCommand.Kind.NAME&&command.kind!=ContactCommand.Kind.NUMBER){
                recipient.setError("Enter a contact name or an ordinary phone number.");return;
            }
            if(callReview.test(command))recipient.setText("");
            else note.setText("Couldn’t open call review. Make sure the phone is unlocked and try again.");
        });
        chat.showInline(page);
    }
    void editWorkflow(String initial){
        page("Workflow planner",this::tools);
        label("Draft with Gemma offline or edit steps yourself. Nothing runs until you review and confirm.",13);
        EditText goal=field("Describe what to do",240,android.text.InputType.TYPE_CLASS_TEXT);
        label("One per line: checklist, timer 25, volume 30, open wifi settings, open bluetooth settings, or open display settings.",12);
        EditText steps=field("Enter steps",230,android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        steps.setSingleLine(false);steps.setMinLines(3);steps.setText(initial);
        TextView note=label("",13);
        final LinearLayout editor=page;
        if(workflowPlanner!=null)button("Draft from request",()->{
            String request=goal.getText().toString().trim();
            if(request.isEmpty()){note.setText("Describe a task first.");return;}
            final String before=steps.getText().toString();
            note.setText("Drafting on this phone…");
            workflowPlanner.accept(request,answer->{
                if(page!=editor||!editor.isShown()||!workflowLive.getAsBoolean())return;
                try{
                    plan(answer);
                    if(before.equals(steps.getText().toString())){
                        steps.setText(answer);note.setText("Edit or review the draft.");
                    }else note.setText("Kept your edits. Draft again if needed.");
                }catch(IllegalArgumentException e){note.setText("No supported draft. Enter steps manually or check the model.");}
            });
        });
        button("Review steps",()->{
            String raw=steps.getText().toString();
            try{reviewWorkflow(plan(raw),raw);}catch(IllegalArgumentException e){note.setText(e.getMessage());}
        });
        chat.showInline(page);
    }
    private BoundedWorkflow plan(String lines){
        if(lines==null)throw new IllegalArgumentException("Enter steps first.");
        return BoundedWorkflow.draft(java.util.Arrays.asList(lines.trim().split("\\r?\\n",-1)));
    }
    private void reviewWorkflow(BoundedWorkflow reviewed,String original){
        page("Review workflow",()->editWorkflow(original));
        int n=1;
        for(String step:reviewed.preview())label((n++)+". "+step,14);
        label("Only the steps shown here will run. If one fails, the rest won’t start.",12);
        button("Edit steps",()->editWorkflow(original));
        button("Run reviewed workflow",()->{
            if(!workflowLive.getAsBoolean()){result.accept("This session is no longer available.");return;}
            chat.endInline();
            WorkflowAndroid.Execution execution=WorkflowAndroid.executeWithRecovery(c,reviewed,workflowLive);
            result.accept(execution.text);
            if(!execution.skipped.isEmpty()&&workflowLive.getAsBoolean())recoverWorkflow(execution);
        });
        chat.showInline(page);
    }
    private void recoverWorkflow(WorkflowAndroid.Execution execution){
        page("Workflow stopped",null);
        label(execution.text,13);
        label("You can review the skipped steps separately. Completed steps and the failed step won’t be repeated.",12);
        button("Review skipped steps",()->{
            if(workflowLive.getAsBoolean())offerWorkflow(execution.skipped);
            else chat.endInline();
        });
        chat.showInline(page);
    }
    void offerWorkflow(java.util.List<String> steps){
        String original=String.join("\n",steps);
        reviewWorkflow(plan(original),original);
    }
    void library(){
        page("Routines",null);
        label("Bundle actions you use together. Friday previews them before it changes anything.",13);
        java.util.List<RoutineSpec> routines=store.read();
        if(routines.isEmpty())label("No routines yet. Pick a template below or teach your own.",13);
        for(RoutineSpec r:routines){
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
        edit(previous,initialName,check,mins,sound,screen,null);
    }
    private void copyRoutine(RoutineSpec source){
        edit(null,"",source.checklist,source.minutes,source.volume,source.target,source);
    }
    private void edit(RoutineSpec previous,String initialName,boolean check,int mins,int sound,RoutineSpec.Target screen,RoutineSpec source){
        page(source!=null?"Copy "+source.name:previous==null?"Teach a routine":"Edit "+previous.name,
            source==null?this::library:()->preview(source));
        if(source!=null)label("Choose a new name and adjust the steps. The original stays unchanged. No actions run when you save.",13);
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
        button("Preview changes",()->{
            String title=name.getText().toString(),raw=timer.getText().toString().trim();
            if(!RoutineSpec.validName(title)){name.setError("Use 1–32 letters, digits, spaces, dashes or underscores.");return;}
            try{
                RoutineSpec entry=new RoutineSpec(previous==null?UUID.randomUUID().toString():previous.id,
                    title,previous==null?title:previous.timerLabel,checklist.isChecked(),
                    raw.isEmpty()?0:Integer.parseInt(raw),target[0],volume.length()==0?-1:Integer.parseInt(volume.getText().toString()));
                reviewDraft(entry,previous,source);
            }catch(IllegalArgumentException e){error.setText("Pick at least one action. Check that minutes are 0–120 and volume is 0–100%.");}
        });
        chat.showInline(page);
    }
    private void reviewDraft(RoutineSpec draft,RoutineSpec previous,RoutineSpec source){
        Runnable revise=()->edit(previous,draft.name,draft.checklist,draft.minutes,draft.volume,draft.target,source);
        page("Preview: "+draft.name,revise,"Edit draft");
        label(previous==null?"This routine is not saved yet.":"The saved routine stays unchanged until you save these edits.",13);
        card("Steps in this draft");
        label(RoutineRunner.preview(c,draft),14);
        content=page;
        label("Saving won’t run these steps.",13);
        TextView note=label("",13);
        final LinearLayout review=page;
        button("Save routine",()->{
            if(page!=review||!review.isShown()||!workflowLive.getAsBoolean())return;
            String failure=store.save(draft,previous!=null);
            if(failure!=null){note.setText(failure);return;}
            preview(draft);
        });
        button("Discard draft",()->{
            if(previous!=null)preview(previous);
            else if(source!=null)preview(source);
            else library();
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
        button("Copy as new routine",()->copyRoutine(r));
        if(r.jarvisTimer())button("Stop Friday timer",()->result.accept(TimerBell.cancel(c,r.timerName())?
            "Routine timer stopped.":"No active timer for this routine."));
        if(r.phoneTimer())label("Pause or cancel this timer in Phone Clock.",13);
        button("Remove saved routine…",()->confirmRemove(r));
        chat.showInline(page);
    }
    private void confirmRemove(RoutineSpec r){
        page("Remove "+r.name+"?",()->preview(r));
        label("This removes the saved routine and disables its Home screen shortcut. Running timers won’t stop.",13);
        TextView note=label("",13);
        button("Keep routine",()->preview(r));
        button("Remove routine",()->{
            String failure=store.remove(r.id);
            if(failure!=null){note.setText(failure);return;}
            library();
            result.accept("Removed the routine "+r.name+".");
        });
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
