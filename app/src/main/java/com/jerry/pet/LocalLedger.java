package com.jerry.pet;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

/** Device-only SQLite database, with every data access scoped to one explicit profile. */
final class LocalLedger extends SQLiteOpenHelper {
    static final String PROFILE="jarvis.ledger.profile";
    static final String TEXT="jarvis.ledger.review";
    private static final int MAX_ROWS=200;
    enum Table {
        EXPENSE("expense"),INBOX("inbox");
        final String sql;
        Table(String sql){this.sql=sql;}
    }
    static final class Row {
        final long id,when,paise;
        final String text;
        Row(long id,long when,long paise,String text){this.id=id;this.when=when;this.paise=paise;this.text=text;}
    }
    LocalLedger(Context c){super(c.getApplicationContext(),"jarvis_ledger.db",null,1);}
    static Intent launch(Context c,Class<?> activity,String profile){
        return new Intent(c,activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(PROFILE,profile);
    }
    static String profile(Intent i){
        String raw=i==null?null:i.getStringExtra(PROFILE);
        return raw!=null&&!raw.trim().isEmpty()&&raw.length()<=160?raw:null;
    }
    @Override public void onCreate(SQLiteDatabase db){
        for(Table t:Table.values()){
            db.execSQL("CREATE TABLE "+t.sql+" (id INTEGER PRIMARY KEY, profile TEXT NOT NULL, created INTEGER NOT NULL, paise INTEGER NOT NULL, text TEXT NOT NULL)");
            db.execSQL("CREATE INDEX "+t.sql+"_profile ON "+t.sql+"(profile,created,id)");
        }
    }
    @Override public void onUpgrade(SQLiteDatabase db,int before,int after){throw new IllegalStateException("Unsupported ledger database upgrade");}
    boolean add(Table t,String profile,String text,long paise){
        if(profile==null||!IntakeDraft.valid(text)||(t==Table.EXPENSE&&(paise<=0||paise>999999999L||text.length()>100))
            ||(t==Table.INBOX&&paise!=0))return false;
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
        try{
            if(DatabaseUtils.queryNumEntries(db,t.sql,"profile=?",new String[]{profile})>=MAX_ROWS)return false;
            ContentValues row=new ContentValues();
            row.put("profile",profile);row.put("created",System.currentTimeMillis());row.put("paise",paise);row.put("text",text);
            if(db.insert(t.sql,null,row)<0)return false;
            db.setTransactionSuccessful();return true;
        }finally{db.endTransaction();}
    }
    List<Row> list(Table t,String profile){
        ArrayList<Row> rows=new ArrayList<>();if(profile==null)return rows;
        try(Cursor c=getReadableDatabase().query(t.sql,new String[]{"id","created","paise","text"},
                "profile=?",new String[]{profile},null,null,"created DESC, id DESC",Integer.toString(MAX_ROWS))){
            while(c.moveToNext())rows.add(new Row(c.getLong(0),c.getLong(1),c.getLong(2),c.getString(3)));
        }
        return rows;
    }
    boolean delete(Table t,String profile,long id){
        return profile!=null&&getWritableDatabase().delete(t.sql,"profile=? AND id=?",new String[]{profile,Long.toString(id)})==1;
    }
}
