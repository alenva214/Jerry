package com.jerry.pet;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only explicit user-typed/recognized phone Clock commands are accepted. */
final class NativeClockCommand {
    enum Kind { ALARM, TIMER, SHOW, PICK, INVALID }
    private static final Pattern ALARM=Pattern.compile("^(?:set (?:an? )?)?phone alarm(?: (?:at )?(.*))?$");
    private static final Pattern TIME=Pattern.compile("^(\\d{1,2})(?::(\\d{2}))?(?:\\s*(am|pm))?$");
    private static final Pattern TIMER=Pattern.compile("^(?:set (?:a )?|start (?:a )?)?phone timer(?: for)?(?: (.+))?$");
    final Kind kind;final int hour,minute,seconds;
    private NativeClockCommand(Kind kind,int h,int m,int s){this.kind=kind;hour=h;minute=m;seconds=s;}
    static NativeClockCommand parse(String raw){
        if(raw==null||raw.length()>300)return null;
        String text=raw.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+"," ")
            .replace("a.m.","am").replace("p.m.","pm").replaceFirst("[.?!]+$","").trim();
        if(text.equals("show phone alarms")||text.equals("open phone alarms"))return of(Kind.SHOW);
        Matcher a=ALARM.matcher(text);
        if(a.matches()){
            String requested=a.group(1);
            if(requested==null||requested.trim().isEmpty())return of(Kind.PICK);
            Matcher clock=TIME.matcher(requested);
            if(!clock.matches())return of(Kind.INVALID);
            int h=Integer.parseInt(clock.group(1)),m=clock.group(2)==null?0:Integer.parseInt(clock.group(2));
            String ampm=clock.group(3);
            if(m>59||(ampm==null&&(h>23||clock.group(2)==null))||(ampm!=null&&(h<1||h>12)))return of(Kind.INVALID);
            if(ampm!=null)h=h%12+(ampm.equals("pm")?12:0);
            return new NativeClockCommand(Kind.ALARM,h,m,0);
        }
        // Keep unqualified timers local. Accept only explicit Clock destination suffixes.
        Matcher guided=Pattern.compile("^guide me to (?:set|start) (?:a )?timer for (.+)$").matcher(text);
        if(guided.matches())text="phone timer for "+guided.group(1);
        Matcher routed=Pattern.compile("^(?:(?:set|start) )?(?:a )?timer (?:for )?(.+) (?:in|on) (?:the )?(?:phone )?clock(?: app)?$").matcher(text);
        if(routed.matches())text="phone timer for "+routed.group(1);
        Matcher timer=TIMER.matcher(text);
        if(!timer.matches())return null;
        String duration=timer.group(1);
        if(duration==null||!duration.matches("(?:[0-9]{1,4}|[a-z-]+(?: [a-z-]+){0,3}) (?:second|minute|hour)s?"))
            return of(Kind.INVALID);
        int seconds=VoiceIntent.timerSeconds("timer "+duration);
        return seconds<1?of(Kind.INVALID):new NativeClockCommand(Kind.TIMER,0,0,seconds);
    }
    private static NativeClockCommand of(Kind kind){return new NativeClockCommand(kind,0,0,0);}
}
