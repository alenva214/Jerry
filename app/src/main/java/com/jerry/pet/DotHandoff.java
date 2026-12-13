package com.jerry.pet;

import java.net.URI;
import java.net.URLDecoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Local composition only. The destination never carries the drafted task. */
final class DotHandoff {
    static final String DOTS_HOME="https://chatgpt.com/dots";
    static final int LIMIT=2000;
    enum Kind { NONE, NEW, APPEND, REPLACE, OPEN }
    static final class Command {
        final Kind kind;
        final String text;
        Command(Kind kind,String text){this.kind=kind;this.text=text;}
    }
    private static final Pattern ID=Pattern.compile("[A-Za-z0-9][A-Za-z0-9_~.-]{7,179}");
    private static final Pattern NEW=Pattern.compile("(?i)^(?:ask (?:my|the) dot(?: to)?|tell (?:my|the) dot(?: to)?|send(?: (?:this|a) task)? to (?:my|the) dot|prepare a task for (?:my|the) dot)(?=[\\s,:.!?]|$)[\\s,:]*(.*)$");
    private static final Pattern APPEND=Pattern.compile("(?i)^add to (?:my|the) dot draft(?=[\\s,:.!?]|$)[\\s,:]*(.*)$");
    private static final Pattern REPLACE=Pattern.compile("(?i)^replace (?:my|the) dot draft with(?=[\\s,:.!?]|$)[\\s,:]*(.*)$");
    private static final Pattern OPEN=Pattern.compile("(?i)^(?:open|review|show) (?:my|the) dot (?:draft|handoff)[.!?]*$");

    static Command parse(String raw){
        String voice=raw.trim().replaceFirst("(?i)^please[\\s,]+","");
        Matcher m=NEW.matcher(voice);
        if(m.matches())return command(Kind.NEW,m.group(1));
        m=APPEND.matcher(voice);
        if(m.matches())return command(Kind.APPEND,m.group(1));
        m=REPLACE.matcher(voice);
        if(m.matches())return command(Kind.REPLACE,m.group(1));
        if(OPEN.matcher(voice).matches())return new Command(Kind.OPEN,"");
        return new Command(Kind.NONE,"");
    }
    private static Command command(Kind kind,String text){
        String body=text.trim();
        return new Command(kind,body.matches("[.!?]*")?"":body);
    }
    static String append(String previous,String more){
        String combined=previous.trim().isEmpty()?more.trim():previous.trim()+"\n"+more.trim();
        return combined.length()<=LIMIT?combined:null;
    }

    static String idFromLink(String value){
        if(value==null||value.length()>3000)return null;
        try{
            URI u=URI.create(value.trim());
            if(!"https".equalsIgnoreCase(u.getScheme())||!"chatgpt.com".equalsIgnoreCase(u.getRawAuthority())
                ||!("/dots".equals(u.getRawPath())||"/dots/".equals(u.getRawPath()))
                ||u.getRawFragment()!=null||u.getRawQuery()==null)return null;
            String id=null;
            for(String pair:u.getRawQuery().split("&",-1)){
                String[] field=pair.split("=",2);
                if(field.length!=2)continue;
                String key=URLDecoder.decode(field[0],"UTF-8");
                if("id".equals(key)){
                    if(id!=null)return null;
                    id=URLDecoder.decode(field[1],"UTF-8");
                }
            }
            return id!=null&&ID.matcher(id).matches()?id:null;
        }catch(Exception ignored){return null;}
    }

    static String destination(String id){
        return id!=null&&ID.matcher(id).matches()?DOTS_HOME+"?id="+id:DOTS_HOME;
    }
}
