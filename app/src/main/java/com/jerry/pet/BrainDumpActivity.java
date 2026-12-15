package com.jerry.pet;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.WindowManager;
import android.widget.*;
import java.util.*;
import org.json.*;

/** Review and save selected tasks. A saved line is never executed as a command. */
public final class BrainDumpActivity extends Activity implements ProfileScope.Owner {
    private static final String NAME="reviewed_task_queue", KEY="tasks";
    private CompanionLook look;
    private LinearLayout root,queue;
    private TextView status;
    private final List<Item> items=new ArrayList<>();
    @Override public CompanionLook profile(){return look;}
    static Intent launch(Context c){return new Intent(c,BrainDumpActivity.class).putExtra(ProfileScope.EXTRA,ProfileScope.of(c).value);}
    private static final class Item{
        final String id,text;
        final boolean done;
        Item(String id,String text,boolean done){this.id=id;this.text=text;this.done=done;}
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);look=ProfileScope.from(this,getIntent());getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);
        root.setPadding(24,24,24,28);scroll.addView(root);setContentView(scroll);
        label(root,"Task queue",24);
        label(root,"Type, paste, or dictate with your keyboard. Separate tasks with new lines, semicolons, or ‘then’. Review what to keep; nothing runs automatically.",14);
        EditText input=new EditText(this);input.setMinLines(3);input.setHint("One task per line");
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(BrainDump.LIMIT)});
        input.setSaveEnabled(false);root.addView(input);
        button(root,"Review tasks",()->review(input));
        status=label(root,"",14);
        queue=new LinearLayout(this);queue.setOrientation(1);root.addView(queue);
        load();render();
    }
    private SharedPreferences prefs(){return ProfileScope.prefs(this,NAME);}
    private void load(){
        try{JSONArray list=new JSONArray(prefs().getString(KEY,"[]"));
            for(int i=0;i<Math.min(60,list.length());i++){
                JSONObject j=list.optJSONObject(i);if(j==null)continue;
                String text=j.optString("text"),id=j.optString("id");
                if(!text.isEmpty()&&text.length()<=240&&id.matches("[0-9a-f-]{36}"))items.add(new Item(id,text,j.optBoolean("done")));
            }}catch(Exception ignored){}
    }
    private boolean save(List<Item> next){
        try{
            JSONArray list=new JSONArray();
            for(Item item:next)list.put(new JSONObject().put("id",item.id).put("text",item.text).put("done",item.done));
            if(!prefs().edit().putString(KEY,list.toString()).commit())return false;
            items.clear();items.addAll(next);render();return true;
        }catch(Exception invalid){return false;}
    }
    private void review(EditText input){
        List<String> tasks;
        try{tasks=BrainDump.split(input.getText().toString());}
        catch(IllegalArgumentException e){input.setError(e.getMessage());return;}
        boolean[] selected=new boolean[tasks.size()];Arrays.fill(selected,true);
        new AlertDialog.Builder(this).setTitle("Review tasks to save")
            .setMultiChoiceItems(tasks.toArray(new String[0]),selected,(dialog,which,checked)->selected[which]=checked)
            .setNegativeButton("Cancel",null).setPositiveButton("Save selected",(dialog,w)->{
                ArrayList<Item> next=new ArrayList<>(items);
                Set<String> existing=new HashSet<>();
                for(Item item:items)if(!item.done)existing.add(item.text.toLowerCase(Locale.ROOT));
                for(int i=0;i<selected.length;i++)if(selected[i]&&existing.add(tasks.get(i).toLowerCase(Locale.ROOT)))
                    next.add(new Item(UUID.randomUUID().toString(),tasks.get(i),false));
                if(next.size()>60){status.setText("The queue holds up to 60 tasks. Remove finished entries first.");return;}
                if(next.size()==items.size()){status.setText("No new tasks selected.");return;}
                int count=next.size()-items.size();
                if(save(next)){status.setText(count+(count==1?" task saved.":" tasks saved."));input.setText("");}
                else status.setText("The tasks couldn’t be saved.");
            }).show();
    }
    private void render(){
        queue.removeAllViews();
        int undone=0;for(Item item:items)if(!item.done)undone++;
        label(queue,undone+" open · "+(items.size()-undone)+" done",18);
        for(Item item:items){
            Button row=button(queue,(item.done?"Done: ":"Open: ")+item.text,()->edit(item));
            row.setGravity(android.view.Gravity.START|android.view.Gravity.CENTER_VERTICAL);
            row.setMaxLines(4);
        }
    }
    private void edit(Item target){
        new AlertDialog.Builder(this).setTitle(target.text)
            .setItems(new String[]{target.done?"Mark open":"Mark done","Remove task"},(d,w)->{
                if(w==1){
                    new AlertDialog.Builder(this).setTitle("Remove this task?")
                        .setNegativeButton("Keep",null).setPositiveButton("Remove",(x,y)->change(target,true)).show();
                }else change(target,false);
            }).setNegativeButton("Close",null).show();
    }
    private void change(Item target,boolean delete){
        List<Item> next=new ArrayList<>();
        for(Item item:items){
            if(!item.id.equals(target.id))next.add(item);
            else if(!delete)next.add(new Item(item.id,item.text,!item.done));
        }
        if(!save(next))status.setText("Couldn’t change this task.");
    }
    private static TextView label(LinearLayout where,String text,int size){
        TextView t=new TextView(where.getContext());t.setTextSize(size);t.setText(text);where.addView(t);return t;
    }
    private static Button button(LinearLayout where,String text,Runnable f){
        Button b=new Button(where.getContext());b.setAllCaps(false);b.setText(text);b.setOnClickListener(v->f.run());where.addView(b);return b;
    }
}
