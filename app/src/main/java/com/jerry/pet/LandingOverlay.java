package com.jerry.pet;

import android.content.Context;
import android.graphics.*;
import android.view.*;

/** Explicit one-tap picker; present only while the owner is selecting a destination. */
final class LandingOverlay extends View {
    interface Events { void picked(int x,int y); void cancelled(); }
    private final Events events;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar=new RectF(),cancel=new RectF();
    private final int topPadding,slop;
    private float downX,downY;
    private boolean touching,invalid;
    LandingOverlay(Context c,int top,Events e){
        super(c);topPadding=top;events=e;slop=ViewConfiguration.get(c).getScaledTouchSlop();
        setContentDescription("Tap a spot for Jerry, or cancel at the top right.");
        setClickable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    private float dp(float n){return n*getResources().getDisplayMetrics().density;}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        c.drawColor(0x170e100f);
        int[] xy=new int[2];getLocationOnScreen(xy);
        float y=Math.max(dp(12),topPadding-xy[1]+dp(12)),w=getWidth();
        bar.set(dp(12),y,w-dp(12),y+dp(48));
        cancel.set(w-dp(95),y,w-dp(12),y+dp(48));
        ink.setColor(0xf5262230);ink.setStyle(Paint.Style.FILL);c.drawRoundRect(bar,dp(20),dp(20),ink);
        ink.setColor(0xff433950);c.drawRoundRect(cancel,dp(20),dp(20),ink);
        ink.setColor(0xffffe0a5);ink.setTextSize(dp(14));ink.setTypeface(Typeface.DEFAULT_BOLD);
        c.drawText("Tap where Jerry should land",dp(24),y+dp(29),ink);
        ink.setColor(0xfff7edf8);ink.setTextSize(dp(13));
        c.drawText("Cancel",w-dp(76),y+dp(29),ink);
        if(touching&&!invalid&&downY>bar.bottom){
            ink.setColor(0xfffee2a9);ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(dp(2));
            c.drawCircle(downX,downY,dp(11),ink);
            c.drawLine(downX-dp(16),downY,downX+dp(16),downY,ink);
            c.drawLine(downX,downY-dp(16),downX,downY+dp(16),ink);
        }
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                downX=e.getX();downY=e.getY();touching=true;invalid=false;invalidate();return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                invalid=true;invalidate();return true;
            case MotionEvent.ACTION_MOVE:
                if(Math.hypot(e.getX()-downX,e.getY()-downY)>slop)invalid=true;
                invalidate();return true;
            case MotionEvent.ACTION_CANCEL:
                events.cancelled();return true;
            case MotionEvent.ACTION_UP:
                touching=false;
                if(invalid||cancel.contains(e.getX(),e.getY())){events.cancelled();return true;}
                if(bar.contains(e.getX(),e.getY())){invalidate();return true;}
                performClick();events.picked(Math.round(e.getRawX()),Math.round(e.getRawY()));return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){super.performClick();return true;}
}
