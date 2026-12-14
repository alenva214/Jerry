package com.jerry.pet;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.os.Bundle;
import android.provider.*;
import android.view.ViewGroup;
import android.widget.*;
import org.json.*;
import java.util.*;

public final class RoutineActivity extends Activity {
    static final String PINNED_ID="com.jerry.pet.PINNED_ID";
    private static final String EXTRA="com.jerry.pet.ROUTINE_NAME", KEY="entries";
    private static final int LIMIT=16;
    private LinearLayout page;
    private AlertDialog review;
    static Intent launch(Context c,String name){
        return new Intent(c,RoutineActivity.class).putExtra(EXTRA,name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        showLibrary();
        if(state==null){
            String id=getIntent().getStringExtra(PINNED_ID);
            if(id!=null){
                RoutineSpec item=null;
                if(RoutineSpec.validId(id))for(RoutineSpec r:read())if(r.id.equals(id)){item=r;break;}
                if(item==null)toast("This routine was removed.");else preview(item);
                return;
            }
            String name=getIntent().getStringExtra(EXTRA);
            if(name!=null&&RoutineSpec.validName(name)){
                RoutineSpec match=find(name);
                if(match!=null)preview(match);else toast("No routine called "+name+".");
            }
        }
    }
    private SharedPreferences prefs(){return getSharedPreferences("jarvis_routines",MODE_PRIVATE);}
    private List<RoutineSpec> read(){
        List<RoutineSpec> result=new ArrayList<>();
        try{
            JSONArray rows=new JSONArray(prefs().getString(KEY,"[]"));
            for(int i=0;i<rows.length()&&result.size()<LIMIT;i++){
                try{
                    JSONObject j=rows.getJSONObject(i);
                    String name=j.getString("name");
                    result.add(new RoutineSpec(j.optString("id",RoutineSpec.legacyId(name)),name,j.optString("timer",name),j.getBoolean("checklist"),
                        j.getInt("minutes"),RoutineSpec.Target.valueOf(j.getString("target"))));
                }catch(RuntimeException|JSONException ignored){}
            }
        }catch(JSONException ignored){}
        return result;
    }
    private RoutineSpec find(String name){
        for(RoutineSpec r:read())if(RoutineSpec.key(r.name).equals(RoutineSpec.key(name)))return r;
        return null;
    }
    private boolean store(List<RoutineSpec> rows){
        JSONArray a=new JSONArray();
        try{
            for(RoutineSpec r:rows)a.put(new JSONObject().put("id",r.id).put("timer",r.timerLabel).put("name",r.name).put("checklist",r.checklist)
                .put("minutes",r.minutes).put("target",r.target.name()));
        }catch(JSONException e){return false;}
        return prefs().edit().putString(KEY,a.toString()).commit();
    }
    private void showLibrary(){
        ScrollView view=new ScrollView(this);page=new LinearLayout(this);page.setOrientation(1);
        int pad=(int)(18*getResources().getDisplayMetrics().density);page.setPadding(pad,pad,pad,pad);
        view.addView(page);setContentView(view);
        label("Teach Jarvis once",24);
        label("Save a short routine, then say Run routine followed by its name. Jarvis shows the exact steps before every run.",15);
        button("New routine",()->edit(null));
        for(RoutineSpec r:read()){
            label(r.name,19);
            button("Preview "+r.name,()->preview(r));
            button("Edit "+r.name,()->edit(r));
            button("Add "+r.name+" to Home screen",()->pin(r));
            if(r.minutes>0)button("Stop timer for "+r.name,()->toast(TimerBell.cancel(this,r.timerName())?"Routine timer stopped.":"No active timer for this routine."));
            button("Delete "+r.name,()->new AlertDialog.Builder(this).setTitle("Delete "+r.name+"?")
                .setMessage("This removes the saved routine, not any timer that is already running.")
                .setPositiveButton("Delete",(d,w)->{
                    List<RoutineSpec> rows=read();
                    rows.removeIf(x->RoutineSpec.key(x.name).equals(RoutineSpec.key(r.name)));
                    if(store(rows)){RoutineShortcutActivity.disable(this,r.id);showLibrary();}else toast("Couldn’t save the change.");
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
        Spinner spinner=new Spinner(this);
        RoutineSpec.Target[] targets=RoutineSpec.Target.values();
        String[] names=Arrays.stream(targets).map(t->t.label).toArray(String[]::new);
        ArrayAdapter<String> choices=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);
        choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(choices);form.addView(spinner);
        if(existing!=null){
            name.setText(existing.name);checklist.setChecked(existing.checklist);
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
                    text.isEmpty()?0:Integer.parseInt(text),targets[spinner.getSelectedItemPosition()]);
                RoutineSpec old=find(r.name);
                List<RoutineSpec> all=read();
                if(old!=null&&(existing==null||!old.id.equals(existing.id))){name.setError("That name is already used.");return;}
                if(existing==null&&all.size()>=LIMIT){toast("Save up to 16 routines.");return;}
                if(existing!=null)all.removeIf(x->x.id.equals(existing.id));
                all.add(r);
                if(store(all)){if(existing!=null)RoutineShortcutActivity.update(this,r);dialog.dismiss();showLibrary();}else toast("Couldn’t save this routine.");
            }catch(IllegalArgumentException e){toast("Use a name, at least one step, and 0 to 120 timer minutes.");}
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
    private String checklist(){
        try{
            JSONArray a=new JSONArray(getSharedPreferences("pet",MODE_PRIVATE).getString("checklist","[]"));
            List<String> rows=new ArrayList<>();
            for(int i=0;i<Math.min(25,a.length());i++)rows.add("• "+a.optString(i));
            return rows.isEmpty()?"Your checklist is empty.":String.join("\n",rows);
        }catch(JSONException e){return "Couldn’t read your checklist.";}
    }
    private void preview(RoutineSpec r){
        StringBuilder steps=new StringBuilder();
        if(r.checklist)steps.append("Review checklist:\n").append(checklist()).append("\n\n");
        if(r.minutes>0)steps.append("Start a ").append(r.minutes).append("-minute timer.\n");
        if(r.target!=RoutineSpec.Target.NONE)steps.append("Open ").append(r.target.label).append(".\n");
        if(r.minutes==0&&r.target==RoutineSpec.Target.NONE){
            review=new AlertDialog.Builder(this).setTitle(r.name).setMessage(steps)
                .setPositiveButton("Done",null).setNegativeButton("Cancel",null).show();return;
        }
        review=new AlertDialog.Builder(this).setTitle("Run "+r.name+"?").setMessage(steps)
            .setPositiveButton("Run",(d,w)->run(r)).setNegativeButton("Cancel",null).show();
    }
    private void run(RoutineSpec r){
        if(r.minutes>0&&!TimerBell.set(this,r.timerName(),r.minutes*60,false,false)){
            toast("Couldn’t start the timer. No later steps ran.");return;
        }
        Intent intent;
        switch(r.target){
            case WIFI:intent=new Intent(Settings.ACTION_WIFI_SETTINGS);break;
            case BLUETOOTH:intent=new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);break;
            case DISPLAY:intent=new Intent(Settings.ACTION_DISPLAY_SETTINGS);break;
            case CLOCK:intent=new Intent(AlarmClock.ACTION_SHOW_ALARMS);break;
            case CAMERA:intent=new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);break;
            default:toast("Routine finished.");return;
        }
        try{startActivity(intent);}
        catch(RuntimeException e){toast(r.minutes>0?"Timer started; the app or panel couldn’t open.":"This app or panel couldn’t open.");}
    }
    private void button(String title,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setOnClickListener(v->action.run());page.addView(b,new LinearLayout.LayoutParams(-1,ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    private void label(String title,int size){TextView t=new TextView(this);t.setText(title);t.setTextSize(size);page.addView(t);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
