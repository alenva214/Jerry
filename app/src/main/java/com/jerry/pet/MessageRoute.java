package com.jerry.pet;

import java.util.*;
import java.util.regex.*;

/** Classifies only the current message. This controller has no transport or action APIs. */
final class MessageRoute {
    enum Kind { LOCAL, WORKFLOW_REVIEW, CLOUD_REPLY }
    static final class Decision {
        final Kind kind;
        final List<String> workflowSteps;
        final String cloudText;
        private Decision(Kind k,List<String> steps,String cloudText){
            kind=k;workflowSteps=Collections.unmodifiableList(new ArrayList<>(steps));this.cloudText=cloudText;
        }
    }
    private static final Decision LOCAL=new Decision(Kind.LOCAL,Collections.emptyList(),null);
    private static final Pattern EXPLICIT=Pattern.compile("(?i)^(?:ask (?:openrouter|the cloud)|use (?:openrouter|the cloud))(?:\\s*:\\s*|\\s+(?:to\\s+)?)(.+)$");
    private static final Pattern SPLIT=Pattern.compile("\\s*,\\s*(?=(?:show|open|set|start|change|call|send|tap|click)\\b)|\\s*,?\\s+and then\\s+|\\s*,\\s*then\\s+|\\s+then\\s+|\\s*,?\\s+and\\s+",Pattern.CASE_INSENSITIVE);
    private static final Pattern TIMER=Pattern.compile("(?:(?:start|set) (?:a |an )?)?timer(?: for)? ([0-9]{1,3})(?:\\s*(?:minutes?|mins?))?");
    private static final Pattern DURATION=Pattern.compile("(?:start|set) (?:a |an )?([0-9]{1,3})[ -]minutes? timer");
    private static final Pattern VOLUME=Pattern.compile("(?:(?:set|change) )?(?:the )?(?:media )?volume(?: to)? ([0-9]{1,3})(?: ?(?:%|percent))?");
    private static final Pattern PANEL=Pattern.compile("open (?:the )?(wifi|wi-fi|bluetooth|display) settings");
    private static final Pattern PRIVATE=Pattern.compile("(?i)(?:https?://|\\b[\\w.+-]+@[\\w.-]+\\.[a-z]{2,}\\b|\\b(?:[0-9][ ()-]?){8,}[0-9]\\b|\\b(?:password|passcode|secret key|api key|access token|otp|one.time code|private key|social security|bank account|credit card|screenshot|clipboard|attachments?|saved (?:facts|chats|memory)|conversation history|contacts?)\\b)");
    private static final Pattern OS=Pattern.compile("(?i)^(?:please )?(?:send|call|click|tap|open|start|turn|install|pay|buy|delete|upload|post|book|run|download|message|connect|share|show|save|remember|forget|set|change|launch|search|pull|export)\\b");
    private static boolean clean(String s){
        return !s.isEmpty()&&!s.codePoints().anyMatch(c->Character.isISOControl(c)||Character.getType(c)==Character.FORMAT)
            &&s.indexOf('"')<0&&s.indexOf('“')<0&&s.indexOf('”')<0&&s.indexOf('‘')<0
            &&s.indexOf((char)96)<0&&!s.startsWith("'")&&!s.endsWith("'");
    }
    static boolean unavailableProvider(String raw){
        return raw!=null&&raw.trim().matches("(?is)^(?:ask|use) (?:groq|gemini)\\b.*");
    }
    static boolean explicit(String raw){return raw!=null&&raw.length()<=1500&&EXPLICIT.matcher(raw.trim()).matches();}
    static boolean cloudConsultable(String raw){
        if(raw==null||raw.length()>1500)return false;
        String text=raw.trim();
        return text.length()>=5&&clean(text)&&!PRIVATE.matcher(text).find()&&!OS.matcher(text.replaceFirst("(?i)^(?:(?:can|could|would|will) you|i want you to) +(?:please +)?","")).find()
            &&!explicit(text)&&!unavailableProvider(text)&&OpenRouterCloud.safeText(text);
    }
    static String reviewedCloudPayload(String request,boolean automatic){
        if(MessageRoute.explicit(request)){
            MessageRoute.Decision choice=MessageRoute.decide(request,true);
            return choice.kind==MessageRoute.Kind.CLOUD_REPLY&&MessageRoute.cloudConsultable(choice.cloudText)
                ?choice.cloudText:null;
        }
        return automatic&&MessageRoute.cloudConsultable(request)?request:null;
    }
    static boolean looksMixed(String raw){
        if(raw==null||raw.length()>1000)return false;
        String[] phrases=SPLIT.split(raw.trim(),-1);
        if(phrases.length<2||!OS.matcher(phrases[0]).find())return false;
        for(int i=1;i<phrases.length;i++)if(OS.matcher(phrases[i].trim()).find())return true;
        return false;
    }
    static Decision decide(String raw,boolean cloudOptIn){
        if(raw==null||raw.length()>1500)return LOCAL;
        String input=raw.trim();
        if(!clean(input))return LOCAL;
        String lower=input.toLowerCase(Locale.ROOT);
        if(input.length()<=300){
            String candidate=lower.replaceFirst("^please\\s+","").replaceFirst("[.!]$","");
            String[] phrases=SPLIT.split(candidate,-1);
            if(phrases.length>=2&&phrases.length<=4){
                List<String> entries=new ArrayList<>();
                for(String phrase:phrases){
                    String normalized=canonical(phrase.trim());
                    if(normalized==null){entries.clear();break;}
                    entries.add(normalized);
                }
                if(!entries.isEmpty())try{
                    BoundedWorkflow.draft(entries);
                    return new Decision(Kind.WORKFLOW_REVIEW,entries,null);
                }catch(IllegalArgumentException ignored){return LOCAL;}
            }
        }
        if(!cloudOptIn||PRIVATE.matcher(input).find())return LOCAL;
        Matcher explicit=EXPLICIT.matcher(input);
        if(explicit.matches()){
            String body=explicit.group(1).trim();
            if(clean(body)&&body.length()>=5&&!OS.matcher(body).find()&&!body.startsWith(":"))
                return new Decision(Kind.CLOUD_REPLY,Collections.emptyList(),body);
            return LOCAL;
        }
        return LOCAL;
    }
    private static final String[] SMALL={"zero","one","two","three","four","five","six","seven","eight","nine",
        "ten","eleven","twelve","thirteen","fourteen","fifteen","sixteen","seventeen","eighteen","nineteen"};
    private static final String[] TENS={"twenty","thirty","forty","fifty","sixty","seventy","eighty","ninety"};
    private static String normalizeSpokenAmount(String clause){
        if(!clause.contains("timer")&&!clause.contains("volume"))return clause;
        String result=clause;
        for(int i=0;i<TENS.length;i++){
            for(int unit=1;unit<10;unit++)result=result.replaceAll("\\b"+TENS[i]+"[- ]"+SMALL[unit]+"\\b",String.valueOf((i+2)*10+unit));
            result=result.replaceAll("\\b"+TENS[i]+"\\b",String.valueOf((i+2)*10));
        }
        for(int i=0;i<SMALL.length;i++)result=result.replaceAll("\\b"+SMALL[i]+"\\b",String.valueOf(i));
        return result;
    }
    private static String canonical(String s){
        s=normalizeSpokenAmount(s);
        if(s.matches("(?:(?:show|open) (?:the |my )?)?checklist"))return "checklist";
        Matcher m=TIMER.matcher(s);
        if(m.matches())return "timer "+m.group(1);
        m=DURATION.matcher(s);
        if(m.matches())return "timer "+m.group(1);
        m=VOLUME.matcher(s);
        if(m.matches())return "volume "+m.group(1);
        m=PANEL.matcher(s);
        if(m.matches())return "open "+m.group(1).replace("-","")+" settings";
        return null;
    }
}
