package com.jerry.pet;

import java.util.regex.Pattern;
import java.util.regex.Matcher;

/** Explicit pixel coordinates only; no target labels or sequences. */
final class TapPoint {
    private static final Pattern FORM=Pattern.compile("(?i)^\\s*(?:tap|click)\\s+(?:(?:at\\s+)?x\\s*[:=]?\\s*(\\d{1,5})\\s*,?\\s*y\\s*[:=]?\\s*(\\d{1,5})|at\\s+(\\d{1,5})(?:\\s*,\\s*|\\s+)(\\d{1,5}))\\s*[.!?]?\\s*$");
    final int x,y;
    private TapPoint(int x,int y){this.x=x;this.y=y;}
    static TapPoint parse(String text){
        if(text==null||text.length()>90||text.indexOf('\n')>=0||text.indexOf('\r')>=0)return null;
        Matcher m=FORM.matcher(text);
        if(!m.matches())return null;
        return new TapPoint(Integer.parseInt(m.group(1)==null?m.group(3):m.group(1)),Integer.parseInt(m.group(2)==null?m.group(4):m.group(2)));
    }
    boolean inside(int left,int top,int right,int bottom){return x>=left&&x<right&&y>=top&&y<bottom;}
}
