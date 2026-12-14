package com.jerry.pet;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;

public final class RoutineActivity extends Activity  implements ProfileScope.Owner {
    private CompanionLook look;
    @Override public CompanionLook profile(){return look==null?ProfileScope.selected(this):look;}

    static final String PINNED_ID="com.jerry.pet.PINNED_ID";
    private static final String EXTRA="com.jerry.pet.ROUTINE_NAME";
    private RoutineStore routines;
    private LinearLayout page;
    private AlertDialog review;
    static Intent launch(Context c,String name){
        return new Intent(c,RoutineActivity.class).putExtra(EXTRA,name).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);look=ProfileScope.from(this,getIntent());
        routines=new RoutineStore(this);
        showLibrary();
        if(state==null){
            String id=getIntent().getStringExtra(PINNED_ID);
            if(id!=null){
                RoutineSpec item=null;
                if(RoutineSpec.validId(id))for(RoutineSpec r:routines.read())if(r.id.equals(id)){item=r;break;}
                if(item==null)toast("This routine was removed.");else preview(item);
                return;
            }
            String name=getIntent().getStringExtra(EXTRA);
            if(name!=null&&RoutineSpec.validName(name)){
                RoutineSpec match=routines.find(name);
                if(match!=null)preview(match);else toast("No routine called "+name+".");
            }
        }
    }
    private void showLibrary(){
        ScrollView view=new ScrollView(this);page=new LinearLayout(this);page.setOrientation(1);
        int pad=(int)(18*getResources().getDisplayMetrics().density);page.setPadding(pad,pad,pad,pad);
        view.addView(page);setContentView(view);
        label("Teach Friday once",24);
        label("Save a short routine, then say Run routine followed by its name. Friday shows the exact steps before every run.",15);
        button("New routine",()->edit(null));
        for(RoutineSpec r:routines.read()){
            label(r.name,19);
            button("Preview "+r.name,()->preview(r));
            button("Edit "+r.name,()->edit(r));
            button("Add "+r.name+" to Home screen",()->pin(r));
            if(r.jarvisTimer())button("Stop Friday timer for "+r.name,()->toast(TimerBell.cancel(this,r.timerName())?"Routine timer stopped.":"No active timer for this routine."));
            button("Delete "+r.name,()->new AlertDialog.Builder(this).setTitle("Delete "+r.name+"?")
                .setMessage("This removes the saved routine, not any timer that is already running.")
                .setPositiveButton("Delete",(d,w)->{
                    List<RoutineSpec> rows=routines.read();
                    rows.removeIf(x->RoutineSpec.key(x.name).equals(RoutineSpec.key(r.name)));
                    if(routines.store(rows)){RoutineShortcutActivity.disable(this,r.id);showLibrary();}else toast("Couldn’t save the change.");
                }).setNegativeButton("Cancel",null).show());
        }
    }
    private void edit(RoutineSpec existing){
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);
        int pad=(int)(20*getResources().getDisplayMetrics().density);form.setPadding(pad,0,pad,0);
        EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Routine name");
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        form.addView(name);
        CheckBox checklist=new CheckBox(this);checklist.setText("Show my checklist first");form.addView(checklist);
        EditText duration=new EditText(this);duration.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        duration.setHint("Timer minutes (0 to skip)");duration.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});form.addView(duration);
        EditText volume=new EditText(this);
        volume.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        volume.setHint("Media volume 0–100% (optional)");form.addView(volume);
        Spinner spinner=new Spinner(this);
        RoutineSpec.Target[] targets=RoutineSpec.Target.values();
        String[] names=Arrays.stream(targets).map(t->t.label).toArray(String[]::new);
        ArrayAdapter<String> choices=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);
        choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(choices);form.addView(spinner);
        if(existing!=null){
            name.setText(existing.name);checklist.setChecked(existing.checklist);
            if(existing.volume>=0)volume.setText(Integer.toString(existing.volume));
            duration.setText(String.valueOf(existing.minutes));spinner.setSelection(existing.target.ordinal());

        }
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(existing==null?"New routine":"Edit routine")
            .setView(form).setPositiveButton("Save",null).setNegativeButton("Cancel",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try{
                String text=duration.getText().toString();
                String title=name.getText().toString();
                RoutineSpec r=new RoutineSpec(existing==null?UUID.randomUUID().toString():existing.id,
                    title,existing==null?title:existing.timerLabel,checklist.isChecked(),
                    text.isEmpty()?0:Integer.parseInt(text),targets[spinner.getSelectedItemPosition()],volume.length()==0?-1:Integer.parseInt(volume.getText().toString()));
                String error=routines.save(r,existing!=null);
                if(error==null){dialog.dismiss();showLibrary();}
                else name.setError(error);
            }catch(IllegalArgumentException e){toast("Pick at least one step. Timer: 0–120 minutes. Volume: 0–100%.");}
        }));
        dialog.show();
    }
    private void pin(RoutineSpec r){
        new AlertDialog.Builder(this).setTitle("Add routine to Home screen?")
            .setMessage("Your launcher will display the name "+r.name+". Tapping the shortcut only opens a review; it never runs steps automatically.")
            .setPositiveButton("Ask launcher",(dialog,which)->{
                if(!RoutineShortcutActivity.pin(this,r))toast("This launcher couldn’t add the shortcut.");
            }).setNegativeButton("Cancel",null).show();
    }
    private void preview(RoutineSpec r){
        String steps=RoutineRunner.preview(this,r);
        boolean runs=RoutineRunner.hasActions(r);
        review=new AlertDialog.Builder(this).setTitle(runs?"Run "+r.name+"?":r.name).setMessage(steps)
            .setPositiveButton(runs?"Run":"Done",runs?(d,w)->toast(RoutineRunner.run(this,r)):null)
            .setNegativeButton("Cancel",null).show();
    }
    private void button(String title,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setOnClickListener(v->action.run());page.addView(b,new LinearLayout.LayoutParams(-1,ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    private void label(String title,int size){TextView t=new TextView(this);t.setText(title);t.setTextSize(size);page.addView(t);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
