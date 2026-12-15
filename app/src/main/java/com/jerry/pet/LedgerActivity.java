package com.jerry.pet;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/** Private screens: explicit add and separately confirmed deletion only. */
abstract class LedgerActivity extends Activity {
    private LocalLedger store;
    private String profile;
    private LinearLayout entries;
    private EditText content,amount;
    private TextView status,summary;
    abstract LocalLedger.Table table();
    private boolean expenses(){return table()==LocalLedger.Table.EXPENSE;}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        profile=LocalLedger.profile(getIntent());
        if(profile==null){Toast.makeText(this,"Choose a profile first.",Toast.LENGTH_SHORT).show();finish();return;}
        store=new LocalLedger(this);
        ScrollView scroll=new ScrollView(this);LinearLayout set=new LinearLayout(this);
        set.setOrientation(1);set.setPadding(dp(18),dp(16),dp(18),dp(20));scroll.addView(set);setContentView(scroll);
        TextView heading=new TextView(this);heading.setTextSize(26);heading.setText(expenses()?"Expense log":"Share inbox");set.addView(heading);
        summary=new TextView(this);summary.setTextSize(16);summary.setPadding(0,dp(8),0,dp(12));set.addView(summary);
        if(expenses()){
            amount=new EditText(this);amount.setHint("Amount (INR, e.g. 99.50)");amount.setSingleLine();
            amount.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
            amount.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});amount.setId(0x01006901);
            amount.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);set.addView(amount);
        }
        content=new EditText(this);content.setHint(expenses()?"What was the expense for?":"Paste the text you want to keep");
        if(expenses())content.setSingleLine();else content.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        content.setMaxLines(expenses()?1:8);content.setId(0x01006902);content.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        content.setFilters(new InputFilter[]{new InputFilter.LengthFilter(expenses()?100:IntakeDraft.MAX)});set.addView(content);
        Button save=new Button(this);save.setText(expenses()?"Add expense":"Review draft");save.setOnClickListener(v->add());set.addView(save);
        status=new TextView(this);status.setPadding(0,0,0,dp(10));set.addView(status);
        entries=new LinearLayout(this);entries.setOrientation(1);set.addView(entries);
        if(state==null&&!expenses()){
            String suggested=getIntent().getStringExtra(LocalLedger.TEXT);
            if(IntakeDraft.valid(suggested))content.setText(suggested);
        }
        refresh();
    }
    private void add(){
        String text=content.getText().toString();
        if(!IntakeDraft.valid(text)){status.setText("Enter valid plain text first.");return;}
        if(expenses()){
            long paise=ExpenseAmount.parse(amount.getText().toString());
            if(paise<1){status.setText("Enter a positive INR amount with up to two decimal places.");return;}
            save(text,paise);
        }else{
            TextView literal=new TextView(this);literal.setText(text);literal.setAutoLinkMask(0);
            literal.setLinksClickable(false);literal.setTextIsSelectable(true);literal.setPadding(dp(18),0,dp(18),dp(12));
            ScrollView preview=new ScrollView(this);preview.addView(literal);
            new AlertDialog.Builder(this).setTitle("Review inbox draft").setMessage("This stays on this phone. No links open and no actions run.")
                .setView(preview).setNegativeButton("Cancel",null).setPositiveButton("Save draft",(d,w)->save(text,0)).show();
        }
    }
    private void save(String text,long paise){
        try{
            if(!store.add(table(),profile,text,paise)){status.setText("Couldn’t add it. Each profile holds up to 200 items here.");return;}
            content.setText("");if(amount!=null)amount.setText("");refresh();status.setText(expenses()?"Expense saved on this phone.":"Draft saved on this phone.");
        }catch(RuntimeException e){status.setText("Couldn’t save on this phone.");}
    }
    private void refresh(){
        entries.removeAllViews();
        try{
            List<LocalLedger.Row> rows=store.list(table(),profile);
            if(expenses()){
                long total=0;for(LocalLedger.Row row:rows)total=Math.addExact(total,row.paise);
                summary.setText("Total logged: "+ExpenseAmount.format(total)+"  ·  "+rows.size()+" items");
            }else summary.setText(rows.size()+" saved drafts  ·  This profile only");
            DateFormat date=DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT);
            for(LocalLedger.Row row:rows){
                TextView entry=new TextView(this);entry.setTextSize(16);entry.setTextIsSelectable(true);
                entry.setAutoLinkMask(0);entry.setLinksClickable(false);entry.setPadding(0,dp(9),0,dp(5));
                entry.setText((expenses()?ExpenseAmount.format(row.paise)+"  ·  ":"")+date.format(new Date(row.when))+"\n"+row.text);
                entries.addView(entry);
                Button remove=new Button(this);remove.setText(expenses()?"Delete expense…":"Delete draft…");
                remove.setOnClickListener(v->askDelete(row));entries.addView(remove);
            }
        }catch(RuntimeException e){status.setText("Couldn’t open this profile’s items.");}
    }
    private void askDelete(LocalLedger.Row row){
        new AlertDialog.Builder(this).setTitle(expenses()?"Delete this expense?":"Delete this draft?")
            .setMessage("Removes only this item from this phone.")
            .setNegativeButton("Keep",null).setPositiveButton("Delete",(d,w)->{
                try{boolean ok=store.delete(table(),profile,row.id);refresh();status.setText(ok?"Deleted.":"Couldn’t delete that item.");}
                catch(RuntimeException e){status.setText("Couldn’t delete that item.");}
            }).show();
    }
    @Override protected void onDestroy(){if(store!=null)store.close();super.onDestroy();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
