package com.jerry.pet;

import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.view.View;

/** Cream speech cloud with a pointer toward Jerry, independent of pet opacity. */
final class SpeechCloud extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint content=new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF body=new RectF();
    private final Path tail=new Path();
    private final float density;
    private StaticLayout layout;
    private String title="",text="";
    private float anchor;
    private boolean tailBelow=true;

    SpeechCloud(Context context) {
        super(context);
        density=getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        content.setColor(0xff292239);
        content.setTextSize(Math.min(1.3f,getResources().getConfiguration().fontScale)*15*density);
        content.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
    }

    private int dp(float value){return Math.round(value*density);}

    int show(String title,String text,int width,int heightLimit){
        this.title=title;this.text=text;
        int maxLines=Math.max(1,Math.min(6,(heightLimit-dp(67))/Math.max(1,dp(22))));
        int usable=Math.max(1,width-dp(38));
        layout=StaticLayout.Builder.obtain(text,0,text.length(),content,usable)
            .setIncludePad(false).setMaxLines(maxLines).setEllipsize(TextUtils.TruncateAt.END)
            .setLineSpacing(dp(2),1).build();
        invalidate();
        return Math.min(heightLimit,layout.getHeight()+dp(65));
    }

    void point(boolean below,float x) {
        if(tailBelow!=below||Math.abs(anchor-x)>1f){tailBelow=below;anchor=x;invalidate();}
    }

    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(layout==null)return;
        float w=getWidth(),h=getHeight(), top=tailBelow?dp(7):dp(16), bottom=h-(tailBelow?dp(16):dp(7));
        float left=dp(6),right=w-dp(6), radius=dp(22);
        body.set(left,top,right,bottom);
        p.setShader(null);p.setStyle(Paint.Style.FILL);
        p.setColor(0x393c2b4e);
        c.drawRoundRect(left,top+dp(3),right,bottom+dp(4),radius,radius,p);
        float point=Math.max(dp(29),Math.min(w-dp(29),anchor));
        float base=tailBelow?bottom-dp(4):top+dp(4);
        float tip=tailBelow?bottom+dp(11):top-dp(11);
        tail.reset();tail.moveTo(point-dp(14),base);tail.quadTo(point-dp(5),base,point,tip);
        tail.quadTo(point+dp(7),base,point+dp(14),base);tail.close();
        p.setColor(tailBelow?0xffeee6ff:0xfffff8ed);c.drawPath(tail,p);
        p.setShader(new LinearGradient(0,top,0,bottom,0xfffff8ed,0xffeee6ff,Shader.TileMode.CLAMP));
        c.drawRoundRect(body,radius,radius,p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(0xffd9c8ec);c.drawRoundRect(body,radius,radius,p);
        p.setStyle(Paint.Style.FILL);p.setColor(0xff397970);
        c.drawCircle(dp(21),top+dp(17),dp(3.5f),p);
        p.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));
        p.setTextSize(dp(10));
        p.setColor(0xff594968);c.drawText(title,dp(31),top+dp(21),p);
        c.save();c.translate(dp(19),top+dp(30));layout.draw(c);c.restore();
    }
}
