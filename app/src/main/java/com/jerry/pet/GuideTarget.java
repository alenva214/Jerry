package com.jerry.pet;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Strict output contract for a single visible control. Never represents a device command. */
final class GuideTarget {
    private static final Pattern TARGET=Pattern.compile(
        "^TARGET ([0-9]{1,4}) ([0-9]{1,4}) ([0-9]{1,4}) ([0-9]{1,4}) \\| ([^|\\p{Cntrl}]{1,52}) \\| ([^|\\p{Cntrl}]{1,100})$");
    private static final Pattern COMMAND=Pattern.compile(
        "^(?:please\\s+)?(?:guide me to|point to|show me where to tap for|where do i tap for|help me find)(?:\\s+(.+))?$",
        Pattern.CASE_INSENSITIVE);
    final int top,left,bottom,right;
    final String label,step;
    private GuideTarget(int top,int left,int bottom,int right,String label,String step){
        this.top=top;this.left=left;this.bottom=bottom;this.right=right;this.label=label;this.step=step;
    }
    static String request(String input){
        if(input==null)return null;
        String clean=input.trim().replaceAll("\\s+"," ");
        clean=clean.replaceFirst("[?!.]+$","").trim();
        if(clean.toLowerCase(Locale.ROOT).matches("(?:please )?guide me"))return "";
        Matcher m=COMMAND.matcher(clean);
        if(!m.matches())return null;
        String target=m.group(1);
        return target==null?"":ChatHistoryText.take(target.trim(),160);
    }
    static GuideTarget parse(String output){
        if(output==null||output.length()>210)return null;
        Matcher m=TARGET.matcher(output.trim());
        if(!m.matches())return null;
        int t=Integer.parseInt(m.group(1)),l=Integer.parseInt(m.group(2)),b=Integer.parseInt(m.group(3)),r=Integer.parseInt(m.group(4));
        if(b>1000||r>1000||b-t<6||r-l<6||b-t>235||r-l>580)return null;
        String label=m.group(5).trim(),step=m.group(6).trim();
        return label.isEmpty()||step.isEmpty()?null:new GuideTarget(t,l,b,r,label,step);
    }
    int pixelX(int width){return Math.min(width-1,(int)Math.floor(((left+right)*.5*width)/1000));}
    int pixelY(int height){return Math.min(height-1,(int)Math.floor(((top+bottom)*.5*height)/1000));}
    static boolean matchingAspect(int imageWidth,int imageHeight,int width,int height){
        if(imageWidth<1||imageHeight<1||width<1||height<1)return false;
        return Math.abs((long)imageWidth*height-(long)imageHeight*width)<=Math.max(width,height)*1.2;
    }
    static boolean stillFresh(long captured,long now){return now>=captured&&now-captured<=40_000;}
}
