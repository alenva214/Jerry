package com.jerry.pet;

import java.util.*;

/** Conservative matching: exact names and explicit aliases first, never guess ties. */
final class AppMatch {
    static final class Entry {
        final String name,pkg;
        Entry(String name,String pkg){this.name=name;this.pkg=pkg;}
    }
    enum Kind { FOUND, AMBIGUOUS, MISSING }
    static final class Result {
        final Kind kind;
        final Entry entry;
        final List<String> names;
        Result(Kind kind,Entry entry,List<String> names){this.kind=kind;this.entry=entry;this.names=names;}
    }
    static Result find(String query,List<Entry> apps){
        String q=VoiceJournal.key(query);
        q=q.replaceFirst("^the ","").replaceFirst(" app$","").trim();
        if(q.isEmpty())return new Result(Kind.MISSING,null,Collections.emptyList());
        String[] aliases=aliases(q);
        int best=0;Map<String,Entry> options=new TreeMap<>();
        for(Entry e:apps){
            String name=VoiceJournal.key(e.name);
            int score=score(q,name,e.pkg,aliases);
            if(score==0||score<best)continue;
            if(score>best){best=score;options.clear();}
            options.putIfAbsent(e.pkg,e);
        }
        if(options.size()==1)return new Result(Kind.FOUND,options.values().iterator().next(),Collections.emptyList());
        if(options.isEmpty())return new Result(Kind.MISSING,null,Collections.emptyList());
        List<String> names=new ArrayList<>();
        for(Entry e:options.values())if(!names.contains(e.name))names.add(e.name);
        return new Result(Kind.AMBIGUOUS,null,names.subList(0,Math.min(3,names.size())));
    }
    private static int score(String q,String name,String pkg,String[] aliases){
        if(name.equals(q))return 100;
        if(flat(name).equals(flat(q)))return 95;
        for(String alias:aliases)if(pkg.equals(alias))return 93;
        if(q.length()<3)return 0;
        if(name.startsWith(q+" "))return 63;
        if((" "+name+" ").contains(" "+q+" "))return 55;
        return 0;
    }
    private static String flat(String n){return n.replace(" ","");}
    private static String[] aliases(String q){
        switch(flat(q)){
            case "youtube":case "yt":return new String[]{"com.google.android.youtube"};
            case "chrome":case "googlechrome":return new String[]{"com.android.chrome"};
            case "whatsapp":case "whatsup":case "watsapp":return new String[]{"com.whatsapp"};
            case "whatsappbusiness":return new String[]{"com.whatsapp.w4b"};
            case "maps":case "googlemaps":return new String[]{"com.google.android.apps.maps"};
            case "playstore":case "googleplay":return new String[]{"com.android.vending"};
            case "gmail":case "googlemail":return new String[]{"com.google.android.gm"};
            case "chatgpt":return new String[]{"com.openai.chatgpt"};
            case "instagram":case "insta":return new String[]{"com.instagram.android"};
            case "spotify":return new String[]{"com.spotify.music"};
            default:return new String[0];
        }
    }
}
