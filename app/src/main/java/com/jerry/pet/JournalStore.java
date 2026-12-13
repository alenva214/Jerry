package com.jerry.pet;

import android.content.*;
import java.util.*;
import org.json.*;

final class JournalStore {
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("pet",0);}
    static List<VoiceJournal.Note> read(Context c){
        SharedPreferences p=prefs(c);
        ArrayList<VoiceJournal.Note> out=new ArrayList<>();
        String stored=p.getString("voice_journal",null);
        if(stored==null){
            String legacy=p.getString("last_voice_note","");
            if(!legacy.trim().isEmpty())out.add(new VoiceJournal.Note(legacy,0));
            return out;
        }
        try{
            JSONArray rows=new JSONArray(stored);
            for(int i=0;i<Math.min(VoiceJournal.MAX,rows.length());i++){
                JSONObject row=rows.optJSONObject(i);
                if(row!=null&&!row.optString("body").isEmpty())
                    out.add(new VoiceJournal.Note(row.optString("body"),row.optLong("at")));
            }
        }catch(JSONException ignored){}
        return out;
    }
    static boolean add(Context c,String note){
        List<VoiceJournal.Note> notes=read(c);
        if(notes.size()>=VoiceJournal.MAX)return false;
        notes.add(0,new VoiceJournal.Note(VoiceJournal.cap(note,1700),System.currentTimeMillis()));
        return write(c,notes);
    }
    static boolean remove(Context c,VoiceJournal.Note target){
        List<VoiceJournal.Note> notes=read(c);
        for(int i=0;i<notes.size();i++){
            VoiceJournal.Note n=notes.get(i);
            if(n.saved==target.saved&&n.text.equals(target.text)){notes.remove(i);return write(c,notes);}
        }
        return false;
    }
    private static boolean write(Context c,List<VoiceJournal.Note> notes){
        JSONArray rows=new JSONArray();
        try{
            for(VoiceJournal.Note n:notes)rows.put(new JSONObject().put("body",n.text).put("at",n.saved));
            return prefs(c).edit().putString("voice_journal",rows.toString()).remove("last_voice_note").commit();
        }catch(JSONException ignored){return false;}
    }
}
