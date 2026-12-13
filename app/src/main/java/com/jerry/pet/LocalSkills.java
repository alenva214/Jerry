package com.jerry.pet;

import java.util.*;
import java.util.regex.*;

/** Deterministic offline skills. Natural replies remain optional and separate. */
final class LocalSkills {
    enum Kind { NONE, DATE, BATTERY, FOCUS, ADD_ITEM, SHOW_LIST, CHECK_OFF }
    static final class Choice {
        final Kind kind;
        final String item;
        final int seconds;
        Choice(Kind kind,String item,int seconds){this.kind=kind;this.item=item;this.seconds=seconds;}
    }
    private static final Pattern ADD=Pattern.compile("(?i)^add\\s+(.+?)\\s+to\\s+(?:(?:my|the)\\s+)?(?:check\\s*list|shopping\\s+list)\\b");
    private static final Pattern DONE=Pattern.compile("(?i)^(?:check\\s+off|tick\\s+off|mark\\s+off)\\s+(.+?)\\s*[.!?]*$");
    private static final Choice NONE=new Choice(Kind.NONE,"",0);

    static Choice pick(String raw){
        String n=VoiceIntent.normalize(raw);
        if(n.equals("date")||n.equals("whats the date")||n.equals("what is the date")||n.equals("what date is it")||n.equals("what day is it")||n.equals("todays date")||n.equals("tell me the date"))return new Choice(Kind.DATE,"",0);
        if(n.equals("battery")||n.equals("battery level")||n.equals("whats my battery level")||n.equals("what is my battery level")||n.equals("how much battery is left")||n.equals("how much battery do i have"))return new Choice(Kind.BATTERY,"",0);
        if(n.equals("focus timer")||n.startsWith("start a focus timer")||n.startsWith("start focus timer")||n.equals("start a focus session")||n.equals("start focus session")||n.equals("pomodoro"))
            return new Choice(Kind.FOCUS,"",n.contains(" for ")?VoiceIntent.timerSeconds(n):1500);
        Matcher add=ADD.matcher(raw.trim());
        if(add.find())return new Choice(Kind.ADD_ITEM,clean(add.group(1)),0);
        if(n.equals("checklist")||n.equals("show my checklist")||n.equals("read my checklist")||n.equals("what is on my checklist")||n.equals("whats on my checklist")||n.equals("read my shopping list"))
            return new Choice(Kind.SHOW_LIST,"",0);
        Matcher done=DONE.matcher(raw.trim());
        if(done.find())return new Choice(Kind.CHECK_OFF,clean(done.group(1)),0);
        return NONE;
    }
    static String clean(String text){
        String item=text.replaceAll("\\s+"," ").trim();
        if(item.length()<=80)return item;
        int end=Character.isHighSurrogate(item.charAt(79))?79:80;
        return item.substring(0,end).trim();
    }
    static int itemIndex(List<String> values,String item){
        String candidate=VoiceIntent.normalize(item);
        if(candidate.isEmpty())return -1;
        for(int i=0;i<values.size();i++)if(VoiceIntent.normalize(values.get(i)).equals(candidate))return i;
        return -1;
    }
}
