package com.jerry.pet;

import java.text.Normalizer;
import java.util.Locale;

/** Strict grammar and telephone allowlist. No phone codes, extensions, or pauses. */
final class ContactCommand {
    enum Kind { NONE, INVALID, NAME, NUMBER }
    static final ContactCommand NONE=new ContactCommand(Kind.NONE,"");
    static final ContactCommand INVALID=new ContactCommand(Kind.INVALID,"");
    final Kind kind;
    final String target;
    private ContactCommand(Kind k,String t){kind=k;target=t;}

    static ContactCommand parse(String raw){
        if(raw==null||raw.length()>200||raw.indexOf('\r')>=0||raw.indexOf('\n')>=0)return NONE;
        String source=raw.trim().replaceFirst("(?i)^please[ ,]+","");
        if(source.equalsIgnoreCase("call"))return INVALID;
        if(!source.matches("(?is)^call\\s+.+$"))return NONE;
        String target=source.substring(4).trim().replaceFirst("[.!?]+$","").trim();
        String key=nameKey(target);
        if(key.matches("^(?:me|it|off|out|back|up)(?:\\s+.*)?$"))return NONE;
        String number=phoneNumber(target);
        if(number!=null)return new ContactCommand(Kind.NUMBER,number);
        if(target.isEmpty()||target.length()>75||target.matches(".*[*#;,:/+@].*")
            ||Character.isDigit(target.codePointAt(0))||key.startsWith("plus ")
            ||key.matches("^(?:zero|oh|one|two|three|four|five|six|seven|eight|nine)(?:\\s+.*)?$"))return INVALID;
        if(!target.matches("[\\p{L}\\p{M}\\p{N} .’'\\-]+")||
            target.codePoints().noneMatch(Character::isLetter))return INVALID;
        return new ContactCommand(Kind.NAME,target);
    }

    static String nameKey(String value){
        if(value==null)return "";
        return Normalizer.normalize(value,Normalizer.Form.NFC).trim().replace('’','\'')
            .replaceAll("[\\s\\p{Z}]+"," ").toLowerCase(Locale.ROOT);
    }

    /** Only an ordinary 3–15 digit number, optionally starting with +. */
    static String phoneNumber(String value){
        if(value==null||value.length()>145)return null;
        String cleaned=value.trim();
        if(cleaned.matches("\\+?[0-9(). \\-]+")){
            return validated(cleaned.replaceAll("[(). \\-]",""));
        }
        String[] words=cleaned.toLowerCase(Locale.ROOT).split("\\s+");
        StringBuilder digits=new StringBuilder();
        for(int i=0;i<words.length;i++){
            String w=words[i];
            if(i==0&&(w.equals("plus")||w.equals("+"))){digits.append('+');continue;}
            String d;
            switch(w){
                case "zero":case "oh":d="0";break;
                case "one":d="1";break;
                case "two":d="2";break;
                case "three":d="3";break;
                case "four":d="4";break;
                case "five":d="5";break;
                case "six":d="6";break;
                case "seven":d="7";break;
                case "eight":d="8";break;
                case "nine":d="9";break;
                default:if(!w.matches("[0-9]+"))return null;d=w;
            }
            digits.append(d);
        }
        return validated(digits.toString());
    }
    private static String validated(String number){
        return number.matches("(?:[0-9]{3,15}|\\+[1-9][0-9]{6,14})")?number:null;
    }
    private ContactCommand(){kind=Kind.NONE;target="";}
}
