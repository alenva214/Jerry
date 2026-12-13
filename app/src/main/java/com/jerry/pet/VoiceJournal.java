package com.jerry.pet;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

/** Explicit voice saves only. Matching keeps the newest entry first. */
final class VoiceJournal {
    static final int MAX=65;
    private static final Pattern SAVE=Pattern.compile("(?i)^(?:take a note|save a note|make a note|note|remember that|remember this)\\b[\\s,.:!-]*(.*)$");
    private static final Pattern FIND=Pattern.compile("(?i)^(?:find|search|read|show)\\s+(?:(?:in|through)\\s+)?(?:(?:my|the)\\s+)?notes?\\s+(?:about|for|on|containing)\\s+(.+)$");
    static final class Note {
        final String text;
        final long saved;
        Note(String text,long saved){this.text=text;this.saved=saved;}
    }
    static String saveText(String raw){
        Matcher m=SAVE.matcher(raw.trim().replaceFirst("(?i)^please[\\s,]+",""));
        return m.matches()?m.group(1).trim():null;
    }
    static String query(String raw){
        Matcher m=FIND.matcher(raw.trim().replaceFirst("(?i)^please[\\s,]+",""));
        return m.matches()?m.group(1).trim():null;
    }
    static List<Note> find(List<Note> notes,String query){
        String q=key(query).replaceAll("\\b(?:the|a|an|my)\\b"," ").trim().replaceAll(" +"," ");
        ArrayList<Note> result=new ArrayList<>();
        if(q.isEmpty())return result;
        for(Note note:notes){
            String searchable=" "+key(note.text)+" ";
            boolean match=true;
            for(String word:q.split(" "))if(!searchable.contains(" "+word+" ")){match=false;break;}
            if(match)result.add(note);
        }
        return result;
    }
    static String key(String text){
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT),Normalizer.Form.NFKD)
            .replaceAll("\\p{M}+","").replaceAll("[^\\p{L}\\p{N}]+"," ").trim();
    }
    static String cap(String text,int max){
        if(text.length()<=max)return text;
        int end=Character.isHighSurrogate(text.charAt(max-1))?max-1:max;
        return text.substring(0,end).trim();
    }
}
