package com.jerry.pet;

import android.graphics.*;
import com.jerry.pet.JerryMotion.Pose;

/** Original desk-robot art. The same drawing drives Home, the gallery and the overlay. */
final class EmoArt {
    private static final int CYAN=0xff8ff4ff, VIOLET=0xffa88aff, WHITE=0xffecf5ff;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private final Path path=new Path();
    private static final LinearGradient SHELL=new LinearGradient(0,29,0,137,
        new int[]{0xfffcfaff,0xffe8e7f4,0xffa6aac8},null,Shader.TileMode.CLAMP);
    private static final LinearGradient PEARL_SIDE=new LinearGradient(-7,-5,9,18,
        new int[]{0xfffcfbff,0xffe8e7f4,0xffa0a5bf},new float[]{0,.48f,1},Shader.TileMode.CLAMP);
    private static final LinearGradient CHEST=new LinearGradient(66,102,132,138,
        new int[]{0xffb7b8cf,0xfff0f0fb,0xffabb0cb},new float[]{0,.51f,1},Shader.TileMode.CLAMP);
    private static final LinearGradient SHOE=new LinearGradient(0,143,0,173,0xfff9f7ff,0xffb9c0da,Shader.TileMode.CLAMP);
    private static final LinearGradient SCREEN=new LinearGradient(0,38,0,108,0xff121c2e,0xff080f19,Shader.TileMode.CLAMP);

    void drawEnergy(Canvas c,int w,int h,long ms,Pose pose,int direction,LipTrack.Frame lip,boolean reduced){
        if(w<1||h<1)return;
        boolean moving=pose==Pose.WALK||pose==Pose.RUN||pose==Pose.SNEAK;
        boolean sleep=pose==Pose.SLEEP, talking=pose==Pose.TALK;
        float t=reduced?0:(ms%30_000)*.001f, walk=t*(pose==Pose.RUN?19f:13f);
        float stride=moving&&!reduced?sin(walk):0;
        float lift=moving&&!reduced?Math.abs(sin(walk)) : 0;
        float talk=talking?(lip==null?.35f+.35f*Math.abs(sin(t*10)):clamp(lip.energy)):0;
        float breath=reduced?0:sin(t*2.8f);
        int mark=c.save();
        float unit=Math.min(w,h)/200f;
        c.translate((w-200*unit)/2f,(h-200*unit)/2f);
        c.scale(unit,unit);
        fill(0x47101628);c.drawOval(27,169,173,187,paint);
        fill(0x5e6951b7);c.drawOval(42,172,158,179,paint);
        foot(c,65+stride*7,153-Math.max(0,stride)*10,-stride*8);
        foot(c,133-stride*7,153+Math.min(0,stride)*10,stride*8);
        int core=c.save();
        c.translate(stride*2,-lift*4+breath*.8f);
        round(c,65,104,135,137,15,CHEST);
        outline(c,65,104,135,137,15,0xff9a9fb9,1f);
        arm(c,68,120,-1,pose,t,stride,reduced);
        arm(c,132,120,1,pose,t,stride,reduced);
        float tilt=(moving?stride*3.5f:pose==Pose.CURIOUS?4f:pose==Pose.DRAG?direction*5f:0);
        if(sleep)tilt=3;
        c.rotate(reduced?0:tilt,100,104);
        stroke(0xffa9acc8,7);path.rewind();path.moveTo(20,73);path.cubicTo(18,-11,182,-11,180,73);c.drawPath(path,paint);
        stroke(0xfff8f7ff,3.6f);c.drawPath(path,paint);
        rounded(c,14,55,34,98,9,0xffb7b7d4);
        rounded(c,166,55,186,98,9,0xffb7b7d4);
        rounded(c,17,59,30,91,6,0xfff0ebfa);
        rounded(c,170,59,183,91,6,0xfff0ebfa);
        rounded(c,19,66,23,86,2,0xffb3f5ff);
        rounded(c,177,66,181,86,2,0xffb3f5ff);
        round(c,27,26,173,123,32,SHELL);
        outline(c,27,26,173,123,32,0xffe9eaff,1.15f);
        outline(c,30,28,170,121,30,0xfff9f7ff,2f);
        rounded(c,35,37,165,119,28,0xff9a9fb9);
        rounded(c,35,34,165,116,28,0xffc2c5dc);
        round(c,39,39,161,111,25,SCREEN);
        outline(c,39,39,161,111,25,0xff617596,1.15f);
        rounded(c,59,44,142,46,1,0xff27364e);
        if(pose==Pose.LISTEN)rounded(c,86,44,114,47,2,CYAN);
        float glance=pose==Pose.THINK?7:pose==Pose.CURIOUS?direction*4:stride*3;
        boolean blink=!reduced&&ms%4180>4020;
        eye(c,72+glance,74,pose,blink,sleep,false);
        eye(c,128+glance,74,pose,blink,sleep,true);
        if(pose==Pose.HAPPY||pose==Pose.LAUGH||pose==Pose.WAVE||pose==Pose.LOVE||talking){
            rounded(c,48,88,59,92,2,0xffaf74d1);
            rounded(c,141,88,152,92,2,0xffaf74d1);
        }
        if(pose==Pose.WINK||pose==Pose.LAUGH||(talking&&lip!=null&&lip.shape==LipTrack.Shape.TONGUE)){
            float chuckle=reduced?0:pose==Pose.LAUGH?Math.abs(sin(t*13))*2:0;
            rounded(c,91,92,110,103+chuckle,6,0xff19283d);
            outline(c,91,92,110,103+chuckle,6,CYAN,1.55f);
            rounded(c,98,97,107,106+chuckle,4.6f,0xfff588b8);
            rounded(c,100,98,105,100+chuckle,1,0xffffc2dd);
        }else if(talking){
            float depth=3+10*talk;
            rounded(c,92,95-depth*.2f,108,98+depth*.55f,5,CYAN);
        }else if(sleep)rounded(c,95,97,105,99,1,0xff668fc4);
        else if(pose==Pose.THINK){
            for(int i=0;i<3;i++){fill(i==(int)(t*3)%3?CYAN:0xff3f698e);c.drawCircle(93+i*7,97,1.7f,paint);}
        }else {
            stroke(0xff9ce6ff,1.8f);path.rewind();path.moveTo(94,94);path.quadTo(100,100,106,94);c.drawPath(path,paint);
        }
        c.restoreToCount(core);
        if(pose==Pose.WAVE&&!reduced){
            stroke(VIOLET,2f);c.drawArc(171,39,188,57,212,75,false,paint);
            c.drawArc(173,31,195,56,215,68,false,paint);
        }
        c.restoreToCount(mark);
    }

    private void arm(Canvas c,float x,float y,int side,Pose pose,float t,float stride,boolean reduced){
        float reach=12,height=17,twist=0;
        if(pose==Pose.WAVE&&side>0){reach=44;height=-25;twist=reduced?-19:-19+sin(t*11)*28;}
        else if(pose==Pose.CHEER||pose==Pose.HOP){reach=37;height=-12;twist=reduced?0:sin(t*8)*11;}
        else if(pose==Pose.SHY||pose==Pose.LOVE){reach=-11;height=10;twist=side*-19;}
        else if(pose==Pose.POINT&&side>0){reach=36;height=2;twist=-71;}
        else if(pose==Pose.SHRUG){reach=22;height=-1;twist=-26;}
        else if(pose==Pose.THINK&&side>0){reach=12;height=-12;twist=-17;}
        else if(pose==Pose.STRETCH){reach=36;height=5;twist=-63;}
        else if(pose==Pose.DRAG){reach=16;height=11;twist=-24;}
        else if(pose==Pose.WALK||pose==Pose.RUN||pose==Pose.SNEAK){reach=12+side*stride*3;height=13-side*stride*5;twist=side*stride*13;}
        int layer=c.save();c.translate(x,y);c.scale(side,1);
        float hx=reach,hy=height;
        stroke(0xff838caa,10);c.drawLine(0,0,hx,hy,paint);
        stroke(0xffdfe0ee,6.2f);c.drawLine(0,-1,hx,hy-1,paint);
        c.translate(hx,hy);c.rotate(twist);
        round(c,-7,-8,7,9,5.8f,PEARL_SIDE);
        outline(c,-7,-8,7,9,5.8f,0xff969db6,1);
        rounded(c,-3,-6,4,-4,1,0xfffefcff);
        rounded(c,-3,4,3,5.6f,.8f,0xff86cfde);
        c.restoreToCount(layer);
    }

    private void foot(Canvas c,float x,float y,float tilt){
        int layer=c.save();c.rotate(tilt,x,y+3);
        rounded(c,x-15,y-41,x+15,y+10,12,0xffa9aec9);
        rounded(c,x-11,y-41,x+10,y+9,10,0xffececf8);
        rounded(c,x-25,y-3,x+25,y+20,11,0xff8ca6c1);
        round(c,x-24,y-6,x+24,y+15,10,SHOE);
        rounded(c,x-18,y-4,x+18,y-2,1,0xfffdfaff);
        rounded(c,x-21,y+14,x+21,y+18,2,0xff9de9f3);
        rounded(c,x-2,y-9,x+2,y-2,2,0xff8ee9f3);
        c.restoreToCount(layer);
    }

    private void eye(Canvas c,float x,float y,Pose pose,boolean blink,boolean sleep,boolean right){
        if(sleep||blink||pose==Pose.WINK&&right){
            rounded(c,x-13,y+3,x+13,y+6,2,sleep?0xff7194c5:CYAN);return;
        }
        if(pose==Pose.HAPPY||pose==Pose.WAVE||pose==Pose.LAUGH||pose==Pose.CHEER||pose==Pose.LOVE){
            stroke(CYAN,4f);path.rewind();path.moveTo(x-12,y+4);path.quadTo(x,y-13,x+12,y+4);c.drawPath(path,paint);return;
        }
        if(pose==Pose.SAD||pose==Pose.CONCERN||pose==Pose.ANNOYED){
            int layer=c.save();c.rotate(right?-13:13,x,y);rounded(c,x-11,y-6,x+11,y+9,6,CYAN);c.restoreToCount(layer);return;
        }
        float height=pose==Pose.SURPRISE?14:pose==Pose.CURIOUS&&right?7:10;
        rounded(c,x-15,y-height-2,x+15,y+height+2,8,0xff18395c);
        rounded(c,x-12,y-height,x+12,y+height,6,CYAN);
        rounded(c,x-9,y-height+2,x-3,y-height+4,1,WHITE);
    }

    private void rounded(Canvas c,float l,float t,float r,float b,float radius,int color){
        fill(color);c.drawRoundRect(l,t,r,b,radius,radius,paint);
    }
    private void round(Canvas c,float l,float t,float r,float b,float radius,Shader shader){
        fill(Color.WHITE);paint.setShader(shader);c.drawRoundRect(l,t,r,b,radius,radius,paint);paint.setShader(null);
    }
    private void outline(Canvas c,float l,float t,float r,float b,float radius,int color,float width){
        stroke(color,width);box.set(l,t,r,b);c.drawRoundRect(box,radius,radius,paint);
    }
    private void fill(int color){paint.setStyle(Paint.Style.FILL);paint.setColor(color);}
    private void stroke(int color,float w){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(w);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(color);}
    private static float clamp(float x){return Float.isFinite(x)?Math.max(0,Math.min(1,x)):0;}
    private static float sin(float x){return (float)Math.sin(x);}
}
