package com.jerry.pet;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class VoiceIntent {
    private static final Pattern WAKE = Pattern.compile("(?i)^(?:(?:hey\\s+)?(?:jerry|jery|gerry|jury|cherry))(?=\\b|$)[\\s,!:.-]*");
    private static final Pattern QUIET_WAKE = Pattern.compile("(?i)^hey[\\s,]+jerry(?=\\b|$)");
    private static final Pattern QUIET_SHORT = Pattern.compile("(?i)^jerry(?=\\b|$)");
    private static final Pattern TIMER = Pattern.compile("(?i)\\b(?:timer|countdown)\\b.*?\\b(\\d{1,4}|[a-z-]+(?:\\s+[a-z-]+){0,3})\\s+(second|minute|hour)s?\\b");
    private static final String[] SMALL={"zero","one","two","three","four","five","six","seven","eight","nine","ten","eleven","twelve","thirteen","fourteen","fifteen","sixteen","seventeen","eighteen","nineteen"};
    private static final String[] TENS={"","","twenty","thirty","forty","fifty","sixty","seventy","eighty","ninety"};
    static String command(String raw,boolean afterWake){
        String text=raw.trim();
        if(afterWake)text=WAKE.matcher(text).replaceFirst("");
        return text.trim();
    }
    static boolean whisperWake(String text, boolean shortWake) {
        String phrase=text.trim();
        return QUIET_WAKE.matcher(phrase).find() || (shortWake && QUIET_SHORT.matcher(phrase).find());
    }
    static String normalize(String text){return text.toLowerCase(Locale.US).replaceAll("[^a-z0-9\\s]","").trim().replaceAll("\\s+"," ");}
    static int timerSeconds(String command){
        Matcher m=TIMER.matcher(command);
        if(!m.find())return -1;
        int n=number(m.group(1));
        int unit=m.group(2).toLowerCase(Locale.US).equals("second")?1:m.group(2).toLowerCase(Locale.US).equals("minute")?60:3600;
        return n>0 && n<=86400/unit?n*unit:-1;
    }
    private static int number(String phrase){
        phrase=phrase.toLowerCase(Locale.US).trim();
        try{return Integer.parseInt(phrase);}catch(NumberFormatException ignored){}
        if(phrase.equals("a")||phrase.equals("an"))return 1;
        int sum=0,part=0;
        for(String word:phrase.replace('-',' ').split(" +")){
            if(word.equals("and")||word.equals("for"))continue;
            if(word.equals("hundred")&&part>0){sum+=part*100;part=0;continue;}
            int v=-1;
            for(int i=0;i<SMALL.length;i++)if(SMALL[i].equals(word)){v=i;break;}
            for(int i=2;i<TENS.length;i++)if(TENS[i].equals(word)){v=i*10;break;}
            if(v<0) return -1;
            part+=v;
        }
        return sum+part;
    }
    private VoiceIntent(){}
}
