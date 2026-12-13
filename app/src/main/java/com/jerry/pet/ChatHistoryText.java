package com.jerry.pet;

import java.util.ArrayList;
import java.util.List;

/** Text storage and prompt bounds, independent of Android I/O. */
final class ChatHistoryText {
    static final int MAX_MESSAGE=8000, MAX_TITLE=64, MAX_CONTEXT=2400;
    static String message(String value){
        if(value==null)return "";
        return take(value.trim(),MAX_MESSAGE);
    }
    static String title(String value){
        if(value==null)return "";
        String line=value.trim().replaceAll("[\\s\\p{Z}]+"," ");
        return take(line,MAX_TITLE).trim();
    }
    static String take(String s,int max){
        if(s.length()<=max)return s;
        int end=max;if(Character.isHighSurrogate(s.charAt(end-1)))end--;
        return s.substring(0,end);
    }
    static String context(List<String> mostRecentFirst){
        ArrayList<String> selected=new ArrayList<>();
        int room=MAX_CONTEXT;
        for(String line:mostRecentFirst){
            if(room<80)break;
            String bounded=take(line,Math.min(room-1,600));
            selected.add(bounded);room-=bounded.length()+1;
        }
        StringBuilder out=new StringBuilder();
        for(int i=selected.size()-1;i>=0;i--)out.append(selected.get(i)).append('\n');
        return out.toString().trim();
    }
    private ChatHistoryText(){}
}
