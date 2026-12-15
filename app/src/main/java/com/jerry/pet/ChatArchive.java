package com.jerry.pet;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.*;

/** Private, local message history. Never stores microphone PCM, images, or API keys. */
final class ChatArchive extends SQLiteOpenHelper {
    private static final EnumMap<CompanionLook,ChatArchive> STORES=new EnumMap<>(CompanionLook.class);
    private static synchronized ChatArchive store(Context c){
        CompanionLook look=ProfileScope.of(c);
        ChatArchive store=STORES.get(look);
        if(store==null){store=new ChatArchive(c.getApplicationContext(),look);STORES.put(look,store);}
        return store;
    }
    private ChatArchive(Context c,CompanionLook look){super(c,look.storageName("assistant-chats.db"),null,3);}
    @Override public void onConfigure(SQLiteDatabase db){db.setForeignKeyConstraintsEnabled(true);}
    @Override public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE chats (id TEXT PRIMARY KEY, title TEXT NOT NULL, overlay INTEGER NOT NULL, "+
            "created INTEGER NOT NULL, updated INTEGER NOT NULL, ended INTEGER NOT NULL DEFAULT 0, auto_title INTEGER NOT NULL DEFAULT 1)");
        db.execSQL("CREATE TABLE messages (sequence INTEGER PRIMARY KEY AUTOINCREMENT, chat_id TEXT NOT NULL "+
            "REFERENCES chats(id) ON DELETE CASCADE, user INTEGER NOT NULL, body TEXT NOT NULL, turn TEXT, activity_flags INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE INDEX messages_chat ON messages(chat_id, sequence)");
        db.execSQL("CREATE INDEX chats_recent ON chats(updated, created)");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){
        if(newVersion!=3||oldVersion<1||oldVersion>2)throw new IllegalStateException("Unsupported chat database migration");
        if(oldVersion==1)db.execSQL("ALTER TABLE messages ADD COLUMN turn TEXT");
        db.execSQL("ALTER TABLE messages ADD COLUMN activity_flags INTEGER NOT NULL DEFAULT 0");
    }
    static final class ThreadInfo {
        final String id,title;
        final long updated;
        final boolean overlay;
        ThreadInfo(String id,String title,long updated,boolean overlay){
            this.id=id;this.title=title;this.updated=updated;this.overlay=overlay;
        }
    }
    static final class Message {
        final boolean user;final String text,turn;final long sequence;final int activityFlags;
        Message(boolean user,String text,long sequence,String turn,int flags){
            this.user=user;this.text=text;this.sequence=sequence;this.turn=turn;this.activityFlags=AgentActivitySummary.flags(flags);
        }
    }
    static String create(Context c,boolean overlay){
        String id=UUID.randomUUID().toString();
        long at=System.currentTimeMillis();
        ContentValues v=new ContentValues();
        v.put("id",id);v.put("title",overlay?"Floating assistant session":"New chat");
        v.put("overlay",overlay?1:0);v.put("created",at);v.put("updated",at);
        store(c).getWritableDatabase().insertOrThrow("chats",null,v);
        return id;
    }
    static void end(Context c,String id){
        if(id==null)return;
        ContentValues v=new ContentValues();v.put("ended",System.currentTimeMillis());
        store(c).getWritableDatabase().update("chats",v,"id=? AND overlay=1 AND ended=0",new String[]{id});
    }
    static List<ThreadInfo> list(Context c){return search(c,"");}
    static List<ThreadInfo> search(Context c,String query){
        ArrayList<ThreadInfo> result=new ArrayList<>();
        String term=ChatHistoryText.title(query);
        String match=term.isEmpty()?null:"instr(lower(title),lower(?))>0 OR EXISTS ("+
            "SELECT 1 FROM messages WHERE chat_id=chats.id AND instr(lower(body),lower(?))>0)";
        String visible="(overlay=0 OR ended=0 OR EXISTS (SELECT 1 FROM messages WHERE chat_id=chats.id))";
        match=match==null?visible:visible+" AND ("+match+")";
        String[] args=term.isEmpty()?null:new String[]{term,term};
        try(Cursor r=store(c).getReadableDatabase().query("chats",new String[]{"id","title","updated","overlay"},
                match,args,null,null,"updated DESC,created DESC")){
            while(r.moveToNext())result.add(new ThreadInfo(r.getString(0),r.getString(1),r.getLong(2),r.getInt(3)!=0));
        }
        return result;
    }
    static List<Message> read(Context c,String id){
        ArrayList<Message> result=new ArrayList<>();
        if(id==null)return result;
        try(Cursor r=store(c).getReadableDatabase().query("messages",new String[]{"user","body","sequence","turn","activity_flags"},
                "chat_id=?",new String[]{id},null,null,"sequence ASC")){
            while(r.moveToNext())result.add(new Message(r.getInt(0)!=0,r.getString(1),r.getLong(2),r.getString(3),r.getInt(4)));
        }
        return result;
    }
    static void append(Context c,String id,boolean user,String value){append(c,id,user,value,null);}
    static void append(Context c,String id,boolean user,String value,String turn){
        append(c,id,user,value,turn,0);
    }
    static void append(Context c,String id,boolean user,String value,String turn,int activityFlags){
        String clean=ChatHistoryText.message(value);
        if(id==null||clean.isEmpty())return;
        SQLiteDatabase db=store(c).getWritableDatabase();
        db.beginTransaction();
        try{
            boolean auto;
            try(Cursor row=db.query("chats",new String[]{"auto_title"},"id=?",new String[]{id},null,null,null)){
                if(!row.moveToFirst())return; // Deleted threads are never recreated by an in-flight response.
                auto=row.getInt(0)!=0;
            }
            ContentValues message=new ContentValues();
            message.put("chat_id",id);message.put("user",user?1:0);message.put("body",clean);
            if(turn!=null)message.put("turn",turn);
            if(!user)message.put("activity_flags",AgentActivitySummary.flags(activityFlags));
            db.insertOrThrow("messages",null,message);
            ContentValues chat=new ContentValues();chat.put("updated",System.currentTimeMillis());
            if(user&&auto){chat.put("title",ChatHistoryText.title(clean));chat.put("auto_title",0);}
            db.update("chats",chat,"id=?",new String[]{id});
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
    }
    static void rename(Context c,String id,String title){
        String clean=ChatHistoryText.title(title);
        if(id==null||clean.isEmpty())return;
        ContentValues v=new ContentValues();v.put("title",clean);v.put("auto_title",0);
        store(c).getWritableDatabase().update("chats",v,"id=?",new String[]{id});
    }
    static void delete(Context c,String id){
        if(id!=null){
            store(c).getWritableDatabase().delete("chats","id=?",new String[]{id});
            LocalChatMedia.deleteAll(c,id);
        }
    }
    static void clearMessages(Context c,String id){
        if(id!=null){
            store(c).getWritableDatabase().delete("messages","chat_id=?",new String[]{id});
            LocalChatMedia.deleteAll(c,id);
        }
    }
    static ThreadInfo find(Context c,String id){
        if(id==null)return null;
        try(Cursor r=store(c).getReadableDatabase().query("chats",new String[]{"id","title","updated","overlay"},
                "id=?",new String[]{id},null,null,null)){
            return r.moveToFirst()?new ThreadInfo(r.getString(0),r.getString(1),r.getLong(2),r.getInt(3)!=0):null;
        }
    }
    static long revision(Context c,String id){
        if(id==null)return -1;
        try(Cursor r=store(c).getReadableDatabase().rawQuery(
                "SELECT COALESCE(MAX(messages.sequence),0) FROM chats LEFT JOIN messages ON chats.id=messages.chat_id WHERE chats.id=? GROUP BY chats.id",new String[]{id})){
            return r.moveToFirst()?r.getLong(0):-1;
        }
    }
    static String context(Context c,String id){
        if(id==null)return "";
        ArrayList<String> recents=new ArrayList<>();
        try(Cursor r=store(c).getReadableDatabase().query("messages",new String[]{"user","body"},
                "chat_id=?",new String[]{id},null,null,"sequence DESC","14")){
            while(r.moveToNext())recents.add((r.getInt(0)!=0?"User: ":"Assistant: ")+r.getString(1));
        }
        return ChatHistoryText.context(recents);
    }
}
