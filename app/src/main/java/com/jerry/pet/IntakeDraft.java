package com.jerry.pet;

/** Review inbound data as literal, bounded text. No URL inspection or command extraction. */
final class IntakeDraft {
    static final int MAX=3200;
    static boolean valid(String s){
        if(s==null||s.length()>MAX||s.trim().isEmpty())return false;
        return s.codePoints().noneMatch(c->(Character.isISOControl(c)&&c!='\r'&&c!='\n'&&c!='\t')
            ||(c>=0x202a&&c<=0x202e)||(c>=0x2066&&c<=0x2069));
    }
    private IntakeDraft(){}
}
