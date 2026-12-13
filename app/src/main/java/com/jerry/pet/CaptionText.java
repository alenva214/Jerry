package com.jerry.pet;

import java.util.ArrayList;
import java.util.List;

/** Page boundaries retain the source offsets reported by Android text-to-speech. */
final class CaptionText {
    static final class Page {
        final int start,end;
        final String text;
        Page(int start,int end,String text){this.start=start;this.end=end;this.text=text;}
    }
    static List<Page> split(String source,int limit) {
        if(limit<8)throw new IllegalArgumentException("Page too small");
        ArrayList<Page> result=new ArrayList<>();
        int n=source.length();
        for(int from=0;from<n;){
            if(Character.isWhitespace(source.charAt(from))){from++;continue;}
            int to=Math.min(n,from+limit);
            if(to<n){
                int best=-1, gap=-1;
                for(int i=to-1;i>from+limit/2;i--){
                    char c=source.charAt(i);
                    if(gap<0&&Character.isWhitespace(c))gap=i;
                    if((c=='.'||c=='!'||c=='?'||c==';')&&Character.isWhitespace(source.charAt(i+1))){best=i+1;break;}
                }
                if(best<0)best=gap;
                if(best>from)to=best;
                if(Character.isHighSurrogate(source.charAt(to-1))&&Character.isLowSurrogate(source.charAt(to)))to--;
            }
            result.add(new Page(from,to,source.substring(from,to).trim()));
            from=to;
        }
        return result;
    }
    static int index(List<Page> pages,int charOffset){
        if(pages.isEmpty())return -1;
        for(int i=pages.size()-1;i>=0;i--)if(charOffset>=pages.get(i).start)return i;
        return 0;
    }
}
