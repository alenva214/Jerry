package com.jerry.pet;

import java.util.*;
import java.util.regex.*;

/** Named timers share an elapsed-time clock and never overwrite a live entry. */
final class TimerBook {
    static final int MAX=12;
    enum Kind { NONE, START, REMIND, STATUS, CANCEL, LIST }
    static final class Entry {
        final String title;
        final long due;
        final boolean focus, reminder;
        Entry(String title,long due,boolean focus,boolean reminder){this.title=title;this.due=due;this.focus=focus;this.reminder=reminder;}
    }
    static final class Action {
        final Kind kind;
        final String name;
        final int seconds;
        Action(Kind kind,String name,int seconds){this.kind=kind;this.name=name;this.seconds=seconds;}
    }
    private static final Action NONE=new Action(Kind.NONE,"",0);
    private static final Pattern REMIND=Pattern.compile("(?i)^remind me in (.+?) to (.+)$");
    private static final Pattern PREFIX=Pattern.compile("(?i)^(?:set|start) (?:a |an |the )?(?:(.+?) )?(?:timer|countdown) for (.+)$");
    private static final Pattern NAME=Pattern.compile("(?i)^(.+?) (?:named|called) (.+)$");
    private static final Pattern CANCEL=Pattern.compile("(?i)^cancel (?:the |my )?(.+?) (?:timer|reminder)$");
    private static final Pattern CANCEL_PREFIX=Pattern.compile("(?i)^cancel (?:the |my )?(?:timer|reminder)(?: (?:named|called|for))? (.+)$");
    private static final Pattern STATUS=Pattern.compile("(?i)^(?:how much time is left (?:on|for)|time left (?:on|for)|how long (?:is left on|until)|check) (?:the |my )?(.+?)(?: (?:timer|reminder))?$");

    static Action parse(String raw){
        String clean=raw.trim().replaceFirst("(?i)^please[\\s,]+","").replaceFirst("[.!?]+$","").trim();
        String lower=VoiceJournal.key(clean);
        if(lower.equals("list my timers")||lower.equals("list timers")||lower.equals("show my timers")||lower.equals("what timers are running")||lower.equals("list reminders"))return new Action(Kind.LIST,"",0);
        if(lower.equals("cancel timer")||lower.equals("cancel the timer")||lower.equals("cancel my timer"))return new Action(Kind.CANCEL,"",0);
        if(lower.equals("how much time is left")||lower.equals("time left")||lower.equals("check timer"))return new Action(Kind.STATUS,"",0);
        Matcher m=REMIND.matcher(clean);
        if(m.matches())return new Action(Kind.REMIND,title(m.group(2)),duration(m.group(1)));
        m=PREFIX.matcher(clean);
        if(m.matches()){
            String time=m.group(2), name=m.group(1)==null?"":m.group(1);
            Matcher named=NAME.matcher(time);
            if(named.matches()){time=named.group(1);name=named.group(2);}
            if(VoiceJournal.key(name).equals("focus"))return NONE; // LocalSkills handles focus modes.
            return new Action(Kind.START,title(name),duration(time));
        }
        m=CANCEL.matcher(clean);
        if(m.matches())return new Action(Kind.CANCEL,title(m.group(1)),0);
        m=CANCEL_PREFIX.matcher(clean);
        if(m.matches())return new Action(Kind.CANCEL,title(m.group(1)),0);
        m=STATUS.matcher(clean);
        if(m.matches()&&(!lower.startsWith("check ")||lower.endsWith(" timer")||lower.endsWith(" reminder")))
            return new Action(Kind.STATUS,title(m.group(1)),0);
        return NONE;
    }
    private static int duration(String time){
        if(!time.trim().matches("(?i)[\\da-z][\\da-z \\-]* (?:seconds?|minutes?|hours?)"))return -1;
        return VoiceIntent.timerSeconds("timer for "+time.trim());
    }
    static String title(String name){return VoiceJournal.cap(name.replaceAll("\\s+"," ").trim(),85);}
    static String key(String s){return VoiceJournal.key(s);}
    static Entry lookup(List<Entry> entries,String name){
        String key=key(name);
        if(key.isEmpty())return entries.size()==1?entries.get(0):null;
        for(Entry e:entries)if(key(e.title).equals(key))return e;
        return null;
    }
    static List<Entry> due(List<Entry> entries,long now){
        ArrayList<Entry> out=new ArrayList<>();
        for(Entry e:entries)if(e.due<=now)out.add(e);
        out.sort(Comparator.comparingLong(x->x.due));
        return out;
    }
    static List<Entry> activeCountdowns(List<Entry> entries,long now){
        ArrayList<Entry> out=new ArrayList<>();
        for(Entry e:entries)if(!e.reminder&&e.due>now)out.add(e);
        out.sort(Comparator.comparingLong(x->x.due));
        return out;
    }
    static long next(List<Entry> entries){
        long next=Long.MAX_VALUE;
        for(Entry e:entries)next=Math.min(next,e.due);
        return next;
    }
    static String remaining(long millis){
        long secs=Math.max(0,(millis+999)/1000);
        long h=secs/3600,m=secs/60%60,s=secs%60;
        ArrayList<String> parts=new ArrayList<>();
        if(h>0)parts.add(h+(h==1?" hour":" hours"));
        if(m>0)parts.add(m+(m==1?" minute":" minutes"));
        if(s>0||parts.isEmpty())parts.add(s+(s==1?" second":" seconds"));
        return String.join(", ",parts);
    }
}
