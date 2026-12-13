package com.jerry.pet;

import java.math.*;
import java.util.Locale;
import java.util.regex.*;

/** Read-only local computations and explicit actions that open a user-review screen. */
final class AssistantExtras {
    enum Kind { NONE, REPEAT, CLEAR, CALCULATE, CALENDAR, DRAFT, IMAGE }
    static final class Request {
        final Kind kind;
        final String payload;
        Request(Kind kind,String payload){this.kind=kind;this.payload=payload;}
    }
    private static final Request NONE=new Request(Kind.NONE,"");
    private static final Pattern MATH=Pattern.compile("(?i)^(?:(?:calculate|compute|what is|what's) +)?(-?[0-9]{1,9}(?:\\.[0-9]{1,8})?) *(plus|minus|times|multiplied by|divided by|percent of|[%+×*/−-]) *(-?[0-9]{1,9}(?:\\.[0-9]{1,8})?)[.!?]*$");
    private static final Pattern EVENT=Pattern.compile("(?i)^prepare (?:a )?calendar event (?:called|for|named) (.+)$");
    private static final Pattern DRAFT=Pattern.compile("(?i)^prepare (?:a )?(?:message|draft) (?:saying|that says) (.+)$");
    private static final Pattern IMAGE=Pattern.compile("(?i)^(?:describe|explain|summarize|look at) (?:this|the|my) (?:screenshot|image|picture)(?:[,: ]+(.+))?$");
    static Request parse(String raw){
        String cleaned=raw.trim().replaceFirst("(?i)^please[\\s,]+","");
        String n=VoiceIntent.normalize(cleaned);
        if(n.equals("repeat that")||n.equals("say that again")||n.equals("repeat your answer"))return new Request(Kind.REPEAT,"");
        if(n.equals("forget this conversation")||n.equals("clear this conversation"))return new Request(Kind.CLEAR,"");
        Matcher m=MATH.matcher(cleaned);
        if(m.matches())return new Request(Kind.CALCULATE,math(m.group(1),m.group(2),m.group(3)));
        m=EVENT.matcher(cleaned);
        if(m.matches())return new Request(Kind.CALENDAR,VoiceJournal.cap(m.group(1),120));
        m=DRAFT.matcher(cleaned);
        if(m.matches())return new Request(Kind.DRAFT,VoiceJournal.cap(m.group(1),900));
        m=IMAGE.matcher(cleaned.replaceFirst("[.!?]+$",""));
        if(m.matches())return new Request(Kind.IMAGE,m.group(1)==null?"Briefly describe the selected image and summarize visible text.":VoiceJournal.cap(m.group(1),400));
        return NONE;
    }
    private static String math(String x,String op,String y){
        BigDecimal a=new BigDecimal(x),b=new BigDecimal(y),out;
        switch(op.toLowerCase(Locale.ROOT)){
            case "plus":case "+":out=a.add(b);break;
            case "minus":case "−":case "-":out=a.subtract(b);break;
            case "times":case "multiplied by":case "×":case "*":out=a.multiply(b);break;
            case "percent of":case "%":out=a.multiply(b).movePointLeft(2);break;
            default:
                if(b.signum()==0)return "You can’t divide by zero.";
                out=a.divide(b,8,RoundingMode.HALF_UP);break;
        }
        return out.stripTrailingZeros().toPlainString();
    }
}
