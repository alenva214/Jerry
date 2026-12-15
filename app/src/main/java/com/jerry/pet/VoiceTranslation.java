package com.jerry.pet;

import java.util.Locale;

/** One explicit recording per selected speaker. No storage, audio capture, or dispatch. */
final class VoiceTranslation {
    enum Language {
        MALAYALAM("Malayalam","ml-IN"), ENGLISH("English","en-IN"), HINDI("Hindi","hi-IN"),
        TAMIL("Tamil","ta-IN"), SPANISH("Spanish","es"), FRENCH("French","fr"), GERMAN("German","de"),
        ARABIC("Arabic","ar"), JAPANESE("Japanese","ja"), KOREAN("Korean","ko"),
        CHINESE("Chinese","zh-CN"), PORTUGUESE("Portuguese","pt");
        final String label,tag;
        Language(String label,String tag){this.label=label;this.tag=tag;}
        Locale locale(){return Locale.forLanguageTag(tag);}
        @Override public String toString(){return label;}
    }
    static final class Turn {
        final Language source,target;
        private Turn(Language source,Language target){this.source=source;this.target=target;}
        String request(String transcript){
            String text=clean(transcript);
            return text==null?null:"Translate to "+target.label+": "+text;
        }
    }
    private Language first,second;
    private Turn current;
    synchronized void start(Language a,Language b){
        if(a==null||b==null||a==b)throw new IllegalArgumentException("Choose two different languages.");
        first=a;second=b;current=null;
    }
    synchronized boolean active(){return first!=null;}
    synchronized Turn begin(boolean firstSpeaker){
        if(!active()||current!=null)return null;
        current=firstSpeaker?new Turn(first,second):new Turn(second,first);
        return current;
    }
    synchronized boolean pending(Turn turn){return turn!=null&&current==turn;}
    synchronized boolean finish(Turn turn){
        if(!pending(turn))return false;
        current=null;
        return true;
    }
    synchronized void stop(){current=null;first=null;second=null;}
    static String clean(String text){
        if(text==null||text.length()>1000)return null;
        String value=text.trim();
        if(value.isEmpty()||value.codePoints().anyMatch(c->Character.isISOControl(c)&&c!='\n'&&c!='\t'))return null;
        return value;
    }
}
