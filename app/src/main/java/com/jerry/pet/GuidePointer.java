package com.jerry.pet;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

/** Visual only: a moving amber chevron leads to a fixed bullseye. */
final class GuidePointer extends View {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow=new Path();
    private final boolean reduced;
    private final int direction;
    private final long started=SystemClock.uptimeMillis();
    GuidePointer(Context c,boolean reduced,boolean pointFromBelow){
        super(c);this.reduced=reduced;direction=pointFromBelow?1:-1;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onDraw(Canvas canvas){
        float now=(SystemClock.uptimeMillis()-started)*.001f;
        float size=Math.min(getWidth(),getHeight())/100f,x=getWidth()*.5f,y=getHeight()*.5f;
        float pulse=reduced?0:(float)(Math.sin(now*5)*2.0);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(5*size);ink.setColor(0xff221208);canvas.drawCircle(x,y,(12+pulse)*size,ink);
        ink.setStrokeWidth(2.5f*size);ink.setColor(0xffffb856);canvas.drawCircle(x,y,(12+pulse)*size,ink);
        ink.setStyle(Paint.Style.FILL);ink.setColor(0xffffe6b6);canvas.drawCircle(x,y,2.1f*size,ink);
        float slide=reduced?0:((float)Math.sin(now*5)+1)*4;
        float tip=y+direction*(17+slide)*size;
        arrow.rewind();arrow.moveTo(x,tip);
        arrow.lineTo(x-9*size,tip+direction*10*size);
        arrow.lineTo(x+9*size,tip+direction*10*size);arrow.close();
        ink.setStrokeWidth(3*size);ink.setColor(0xff221208);ink.setStyle(Paint.Style.STROKE);canvas.drawPath(arrow,ink);
        ink.setStyle(Paint.Style.FILL);ink.setColor(0xffffbb65);canvas.drawPath(arrow,ink);
        if(!reduced&&isShown())postInvalidateOnAnimation();
    }
}
