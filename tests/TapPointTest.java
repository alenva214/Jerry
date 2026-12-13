package com.jerry.pet;
public final class TapPointTest {
    public static void main(String[] args){
        for(String text:new String[]{"Tap x 540 y 960","CLICK x=540, y=960.","tap at 540, 960","tap at 540 960"}){
            TapPoint p=TapPoint.parse(text);
            if(p==null||p.x!=540||p.y!=960||!p.inside(0,0,1080,1920)||p.inside(0,0,540,960))throw new AssertionError(text);
        }
        for(String s:new String[]{"tap -1, 20","tap at -1, 20","tap x 5.5 y 7","tap at 540 960 42","tap OK","tap top right","tap x 1 y 2 then tap x 3 y 4","tap x 123456 y 10","tap x 4\ny 5"}){
            if(TapPoint.parse(s)!=null)throw new AssertionError(s);
        }
        System.out.println("Exact-point commands: explicit integers, no chained actions, inclusive/exclusive viewport passed");
    }
}
