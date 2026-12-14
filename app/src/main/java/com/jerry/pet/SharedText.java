package com.jerry.pet;

import java.util.LinkedHashSet;
import java.util.Set;

/** Plain text is data; never auto-link, interpret as a route, or run it as a command. */
final class SharedText {
    static final int MAX=3200;
    static String review(CharSequence raw){
        if(raw==null||raw.length()>MAX)return null;
        String value=raw.toString();
        if(value.trim().isEmpty())return null;
        if(value.codePoints().anyMatch(c->Character.isISOControl(c)&&c!='\n'&&c!='\r'&&c!='\t'
                ||c>=0x202a&&c<=0x202e||c>=0x2066&&c<=0x2069))return null;
        return value;
    }
    static String checklist(String text){
        if(review(text)==null)return "";
        Set<String> ordered=new LinkedHashSet<>();
        for(String line:text.split("\\R")){
            String item=line.trim().replaceFirst("^(?:[-*•]\\s+|\\d{1,2}[.)]\\s+|\\[[ xX]\\]\\s+)","").trim();
            if(!item.isEmpty()&&item.length()<=160)ordered.add(item);
            if(ordered.size()==20)break;
        }
        StringBuilder result=new StringBuilder();
        for(String item:ordered){if(result.length()>0)result.append('\n');result.append("[ ] ").append(item);}
        return result.toString();
    }
    static boolean address(String raw){
        return raw!=null&&raw.length()>=3&&raw.length()<=180
            &&raw.codePoints().anyMatch(Character::isLetterOrDigit)
            &&raw.codePoints().allMatch(c->Character.isLetterOrDigit(c)||" .,#'/-()".indexOf(c)>=0)
            &&!raw.contains("//");
    }
    private SharedText(){}
}
