package com.jerry.pet;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.widget.TextView;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small native Markdown subset. Links and HTML are inert; the archived source stays unchanged. */
final class ChatMarkdown {
    private static final Pattern FENCE=Pattern.compile("^ {0,3}```[A-Za-z0-9_+.-]{0,32} *$");
    private static final Pattern HEADING=Pattern.compile("^ {0,3}(#{1,4}) +(.+)$");
    private static final Pattern LIST=Pattern.compile("^( {0,12})(?:[-*+] )(.*)$");
    private static final Pattern INLINE=Pattern.compile("(`[^`\\r\\n]+`|\\*\\*[^*\\r\\n]+\\*\\*|(?<![\\p{L}*])\\*[^*\\r\\n]+\\*(?![\\p{L}*]))");

    static void apply(TextView view,String raw){
        view.setAutoLinkMask(0);view.setLinksClickable(false);
        view.setText(render(raw));
    }

    static CharSequence render(String raw){
        if(raw==null||raw.length()>24000)return raw;
        SpannableStringBuilder out=new SpannableStringBuilder();
        boolean code=false;
        int displayed=0;
        for(String line:raw.split("\\r?\\n",-1)){
            if((!code&&FENCE.matcher(line).matches())||(code&&line.trim().equals("```"))){code=!code;continue;}
            if(displayed++>0)out.append('\n');
            int start=out.length();
            if(code){out.append(line);code(out,start,out.length());continue;}
            Matcher h=HEADING.matcher(line),l=LIST.matcher(line);
            if(h.matches()){
                inline(out,h.group(2));
                span(out,new StyleSpan(Typeface.BOLD),start,out.length());
                span(out,new RelativeSizeSpan(h.group(1).length()==1?1.22f:1.10f),start,out.length());
            }else if(l.matches()){
                out.append(l.group(1)).append("• ");inline(out,l.group(2));
            }else if(line.startsWith("> ")){
                out.append("│ ");inline(out,line.substring(2));
                span(out,new ForegroundColorSpan(0xffc2cade),start,out.length());
            }else inline(out,line);
        }
        return out;
    }

    private static void inline(SpannableStringBuilder out,String line){
        Matcher tokens=INLINE.matcher(line);
        int cursor=0;
        while(tokens.find()){
            if(tokens.start()>cursor&&line.charAt(tokens.start()-1)=='\\')continue;
            out.append(line.substring(cursor,tokens.start()));
            String token=tokens.group();
            int start=out.length(),n=token.startsWith("**")?2:1;
            out.append(token.substring(n,token.length()-n));
            if(token.charAt(0)=='`')code(out,start,out.length());
            else span(out,new StyleSpan(n==2?Typeface.BOLD:Typeface.ITALIC),start,out.length());
            cursor=tokens.end();
        }
        out.append(line.substring(cursor));
    }

    private static void code(SpannableStringBuilder out,int from,int to){
        span(out,new TypefaceSpan("monospace"),from,to);
        span(out,new ForegroundColorSpan(0xff9fe5e5),from,to);
    }

    private static void span(SpannableStringBuilder out,Object style,int from,int to){
        if(to>from)out.setSpan(style,from,to,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private ChatMarkdown(){}
}
