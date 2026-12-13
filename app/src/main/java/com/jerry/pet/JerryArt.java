package com.jerry.pet;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import androidx.core.graphics.PathParser;
import static com.jerry.pet.JerryMotion.Pose;

/** Resolution-independent illustration, shared by the overlay and expression gallery. */
final class JerryArt {
    private static final int INK = 0xff492839, SOFT_INK = 0xff733f43;
    private static final int CREAM = 0xffffdcac, LIT_CREAM = 0xffffeccb, ROSE = 0xffee8f99;
    private static final int FUR = 0xffbd6c43, SHADE = 0xff88483e, TEAL = 0xff60b7a6;
    private static final Path BODY = path("M79,109 C68,119 66,138 69,150 C71,166 88,177 105,176 C124,174 135,162 135,147 C136,129 127,118 116,111 Z");
    private static final Path BIB = path("M99,133 C86,129 77,142 81,153 C84,167 99,174 111,167 C129,164 128,148 118,138 C112,133 106,131 99,133 Z");
    private static final Path HEAD = path("M64,65 C70,54 82,47 97,46 C93,41 85,37 83,30 C92,33 99,34 104,43 C107,37 113,33 120,33 C116,38 133,47 146,61 C158,73 159,89 154,99 C164,107 166,118 157,125 C149,133 133,134 120,133 C111,140 96,140 83,134 C67,137 54,132 48,122 C42,114 51,108 53,101 C50,88 54,75 64,65 Z");
    private static final Path MUZZLE = path("M97,101 C108,96 117,102 123,105 C131,96 149,98 156,106 C165,116 149,130 133,130 C126,130 122,133 113,135 C98,138 80,132 77,122 C74,115 83,105 97,101 Z");
    private static final Path NECKERCHIEF = path("M78,128 C91,139 112,141 130,130 L132,137 C118,150 94,148 78,135 Z");
    private static final Path SCARF_END = path("M108,141 C115,140 125,137 131,135 C130,145 122,153 115,158 C111,155 108,148 108,141 Z");
    private static final Path EAR = path("M68,81 C45,86 23,72 23,49 C23,29 39,18 57,21 C79,22 89,39 85,56 C83,67 78,76 68,81 Z");
    private static final Path INNER_EAR = path("M61,73 C43,75 30,64 31,50 C30,36 42,27 55,29 C71,29 79,42 76,54 C74,64 68,70 61,73 Z");
    private static final Shader HEAD_LIT = new RadialGradient(91,66,89,new int[]{0xfff8bc77,0xffcc7b49,0xff8d483d},new float[]{0,.56f,1},Shader.TileMode.CLAMP);
    private static final Shader BODY_LIT = new LinearGradient(75,116,131,174,0xffe59c62,SHADE,Shader.TileMode.CLAMP);
    private static final Shader EAR_LIT = new RadialGradient(46,37,49,0xfff0aa68,0xffa55948,Shader.TileMode.CLAMP);
    private static final Shader PEACH = new RadialGradient(47,40,38,0xffffc6af,0xffc66280,Shader.TileMode.CLAMP);
    private static final Shader TAN = new LinearGradient(98,102,107,140,LIT_CREAM,0xffe8a16e,Shader.TileMode.CLAMP);
    private static final Shader SCARF = new LinearGradient(81,128,129,155,0xff9bdebe,0xff377b79,Shader.TileMode.CLAMP);
    private static final Path STAR = path("M0,-8 Q2,-2 8,0 Q2,2 0,8 Q-2,2 -8,0 Q-2,-2 0,-8 Z");
    private static final Path HEART = path("M0,7 C-4,3 -9,0 -7,-5 C-5,-8 -1,-7 0,-4 C2,-8 6,-8 8,-4 C10,0 3,5 0,7 Z");

    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path work=new Path();
    private final RectF rect=new RectF();
    private Pose pose=Pose.IDLE;
    private long poseSince=0;
    private float smoothMouth=.05f, smoothTilt, smoothStride, smoothLeft, smoothRight;
    private long lastFrame;
    private long turnAt=0;
    private int facing=1;

    void draw(Canvas c,int width,int height,long ms,Pose next,int dir,float mouth) {
        draw(c,width,height,ms,next,dir,mouth,false);
    }

    void draw(Canvas c,int width,int height,long ms,Pose next,int dir,float mouth,boolean reduced) {
        float dt=lastFrame==0?.016f:Math.min(.06f,Math.max(.001f,(ms-lastFrame)/1000f));
        lastFrame=ms;
        float flow=reduced?0:1;
        if(poseSince==0||pose!=next){pose=next;poseSince=ms;}
        if(facing!=dir){facing=dir;turnAt=ms;}
        float age=(ms-poseSince)/1000f,t=ms/1000f;
        boolean walking=pose==Pose.WALK;
        boolean asleep=pose==Pose.SLEEP;
        boolean laugh=pose==Pose.LAUGH;
        boolean dragging=pose==Pose.DRAG;
        smoothStride=blend(smoothStride,walking?1:0,dt,11);
        float stride=sin(t*15)*smoothStride*flow;
        float bounce=Math.abs(stride)*5.7f;
        if(pose==Pose.HAPPY||pose==Pose.SURPRISE||pose==Pose.WAVE||pose==Pose.LOVE)
            bounce+=Math.max(0,sin(age*11))*11*Math.max(0,1-age/.9f);
        if(laugh)bounce+=Math.abs(sin(age*18))*4;
        bounce*=flow;
        float breath=sin(t*(asleep?2f:3.2f))*1.65f*flow;
        float tilt=asleep?16:pose==Pose.LISTEN?-11:pose==Pose.CURIOUS?-14:
             pose==Pose.CONCERN?8:pose==Pose.SHY?9:pose==Pose.THINK?-6:pose==Pose.SAD?7:0;
        smoothTilt=blend(smoothTilt,tilt+sin(t*2.7f)*2.4f*flow,dt,10);
        float desired=pose==Pose.TALK?(mouth>=0?mouth:.45f+sin(age*21)*.34f):
             laugh?.85f+sin(age*20)*.10f:pose==Pose.SURPRISE?.86f:0;
        smoothMouth=blend(smoothMouth,desired,dt,22);

        c.save();
        float scale=Math.min(width,height)/196f;
        c.translate((width-196*scale)/2,(height-196*scale)/2);
        c.scale(scale,scale);
        oval(c,48,175,154,187,0x25402531);
        oval(c,65,178,142,185,0x24402531);
        if(dir<0){c.translate(196,0);c.scale(-1,1);}
        c.translate(0,-bounce+(dragging?-8:0));
        float turn=Math.max(0,1-(ms-turnAt)/160f)*flow;
        c.translate(102,0);c.scale(1-.15f*turn,1);c.translate(-102,0);

        // Animate from the root outward: tail, legs, torso, arms, then the face.
        float wag=(asleep?3:walking?14:8)*sin(t*4.1f)*flow;
        work.rewind();work.moveTo(78,154);work.cubicTo(51,171,21,171,19,151);
        work.cubicTo(16,143,25,133-wag,34,138-wag);
        stroke(c,work,INK,8.5f);stroke(c,work,0xffb46c61,5.9f);
        work.rewind();work.moveTo(75,153);work.cubicTo(51,167,24,167,22,152);
        stroke(c,work,0xffe79b82,1.45f);

        foot(c,82,167,stride*14,dragging,asleep);foot(c,119,166,-stride*14,dragging,asleep);
        c.save();c.scale(1,1+breath*.005f,100,167);
        painted(c,BODY,BODY_LIT,INK,2.1f);
        fill(c,BIB,CREAM);stroke(c,BIB,0xffd1855e,1.1f);c.restore();
        boolean wave=pose==Pose.WAVE||pose==Pose.PROUD;
        float lf=dragging?45:walking?stride*27:pose==Pose.SHY?-23:asleep?16:breath*2;
        float rf=wave?-137+sin(age*14)*24*flow:dragging?-53:walking?-stride*26:pose==Pose.THINK?-54:pose==Pose.SHY?-18:pose==Pose.LOVE?-48:breath*2;
        smoothLeft=blend(smoothLeft,lf,dt,walking?25:12);
        smoothRight=blend(smoothRight,rf,dt,walking?25:12);
        arm(c,77,130,smoothLeft,false);arm(c,126,132,smoothRight,true);
        painted(c,SCARF_END,SCARF,0xff366667,1.35f);
        painted(c,NECKERCHIEF,SCARF,0xff386966,1.2f);
        oval(c,120,137,126,142,0xff246568);oval(c,121,137,124,139,0xffdff3bc);
        for(int stitch=0;stitch<6;stitch++){
            float x=84+stitch*4.8f,y=136+sin(stitch*.43f)*5;
            drawLine(c,x,y,x+2.05f,y+.55f,0xaed4f2cb,.65f);
        }
        oval(c,113.5f,144.5f,117.6f,148.6f,0xffd9a35c);
        oval(c,114.5f,144.8f,116.4f,146.25f,0xffffe5a1);

        c.save();
        c.rotate(smoothTilt,103,116);
        c.translate(0,breath+(dragging?3:0));
        c.save();c.translate(82,-4);c.scale(.87f,.91f,23,32);c.rotate(-11+sin(t*3)*4*flow,58,69);
        ear(c);c.restore();
        c.save();c.rotate(6+sin(t*3.3f+2)*5*flow+(pose==Pose.LISTEN?8:0),68,74);ear(c);c.restore();
        painted(c,HEAD,HEAD_LIT,INK,2.35f);
        // Rims, cheek tufts, and hair retain a drawn line instead of a plastic outline.
        drawLine(c,62,75,70,67,0xffffc48d,1.3f);
        work.rewind();work.moveTo(83,51);work.quadTo(94,49,99,46);
        work.moveTo(101,45);work.quadTo(108,42,111,41);stroke(c,work,0xff7c4542,1.2f);
        work.rewind();work.moveTo(63,103);work.lineTo(58,108);work.quadTo(63,110,67,109);
        work.moveTo(62,114);work.quadTo(66,117,69,117);stroke(c,work,0xffefab79,1.3f);
        painted(c,MUZZLE,TAN,0xffa8634e,1.1f);
        oval(c,76,106,94,114,0x71ef8f87);
        oval(c,139,106,153,113,0x64ef8d87);
        if(pose==Pose.SHY||pose==Pose.LOVE){oval(c,65,102,88,115,0x9df48b92);oval(c,143,103,161,112,0x9df48b92);}
        face(c,age,t);
        c.restore();
        c.restore();

        // Small readable status cues do not replace the expression.
        c.save();
        c.translate((width-196*scale)/2,(height-196*scale)/2);
        c.scale(scale,scale);
        if(pose==Pose.THINK) for(int i=0;i<3;i++) dot(c,115+i*12,16,2.7f+1.5f*Math.max(0,sin(age*6-i)),0xffffdb9d);
        if(asleep){float lift=(age%1.9f)*6;text(c,"z",132,34-lift,14,0xffb4c9ea);text(c,"Z",149,22-lift,18,0xffdeebff);}
        if(pose==Pose.LOVE||pose==Pose.HAPPY||pose==Pose.PROUD||pose==Pose.WINK){
            c.save();c.translate(152,32-sin(age*3)*5);c.rotate(-12);
            fill(c,pose==Pose.LOVE?HEART:STAR,pose==Pose.LOVE?0xfff29bb0:0xffffd498);c.restore();
        }
        if(pose==Pose.CURIOUS||pose==Pose.SURPRISE)text(c,pose==Pose.CURIOUS?"?":"!",155,35,23,0xffffcd83);
        if(pose==Pose.LISTEN){dot(c,151,43,3.5f,TEAL);dot(c,159,37,2.5f,0xff9ce0c2);}
        c.restore();
    }

    private void face(Canvas c,float age,float t) {
        boolean smile=pose==Pose.HAPPY||pose==Pose.WAVE||pose==Pose.PROUD||pose==Pose.LOVE;
        boolean sad=pose==Pose.SAD||pose==Pose.CONCERN;
        boolean wide=pose==Pose.SURPRISE||pose==Pose.LISTEN||pose==Pose.DRAG;
        int phase=(int)(t*1000)%4700;
        float blink=phase<145?Math.abs(phase-72)/72f:1;
        if(pose==Pose.SLEEP||pose==Pose.LAUGH||pose==Pose.LOVE)blink=.02f;
        if(pose==Pose.SHY)blink=Math.min(blink,.64f);
        float gx=pose==Pose.SHY?-4:pose==Pose.THINK?1:pose==Pose.CURIOUS?-2:sin(t*1.8f)*2;
        float gy=pose==Pose.THINK?-4:pose==Pose.SAD?4:pose==Pose.LISTEN?-1:0;
        eye(c,89,85,14,wide?22:19,gx,gy,pose==Pose.WINK?.03f:blink,smile,sad);
        eye(c,131,83,12,wide?21:18,gx,gy,blink,smile,sad);
        brow(c,77,62,sad?-5:pose==Pose.CURIOUS?-7:wide?-4:2,pose==Pose.THINK);
        brow(c,121,60,sad?4:wide?-5:1,pose==Pose.CURIOUS);
        oval(c,126,98,146,111,INK);oval(c,128,98,143,107,0xff5b3645);
        oval(c,130,99,137,102,0xffd98791);
        if(smoothMouth>.20f){
            float open=4+smoothMouth*12, w=pose==Pose.SURPRISE?9:pose==Pose.TALK&&smoothMouth>.68f?12:17;
            oval(c,123-w,113,123+w,113+open,INK);
            if(pose!=Pose.SURPRISE){oval(c,122-w*.66f,112+open*.67f,125+w*.5f,112+open*.9f,ROSE);
             if(smoothMouth>.51f)oval(c,120,113,128,116,0xfffff3dd);}
        } else {
            work.rewind();work.moveTo(106,118);
            if(sad)work.quadTo(118,111,131,119);
            else if(pose==Pose.THINK||pose==Pose.CURIOUS)work.quadTo(117,121,129,116);
            else work.quadTo(119,smile?131:125,133,116);
            stroke(c,work,INK,1.8f);
        }
        for(int i=0;i<3;i++){
            dot(c,140+i*3,113+(i%2)*3,1.0f,0xff98614c);
            dot(c,91+i*3,116+(i%2)*3,.9f,0xff98614c);
        }
        work.rewind();work.moveTo(148,111);work.quadTo(161,106,170,108);
        work.moveTo(147,116);work.quadTo(158,114,167,118);stroke(c,work,0xff784f4a,1.25f);
    }

    private void ear(Canvas c){painted(c,EAR,EAR_LIT,INK,2f);painted(c,INNER_EAR,PEACH,0xffb16877,1.2f);
        work.rewind();work.moveTo(36,46);work.quadTo(37,34,49,33);stroke(c,work,0x80fff1d7,2.1f);}
    private void foot(Canvas c,float x,float y,float angle,boolean lift,boolean rest){
        c.save();c.translate(x,y+(lift?3:0));c.rotate(angle+(rest?9:0));
        oval(c,-17,-8,19,11,INK);oval(c,-16,-8,18,9,0xffd59361);
        oval(c,-8,-4,17,8,0xffffc58d);drawLine(c,8,4,9,7,0xffaa6250,1.3f);drawLine(c,13,3,14,6,0xffaa6250,1.2f);c.restore();
    }
    private void arm(Canvas c,float x,float y,float a,boolean right){
        c.save();c.translate(x,y);c.rotate(a);
        work.rewind();work.moveTo(-4,-5);work.cubicTo(-13,-3,-13,13,-9,22);
        work.cubicTo(-6,32,8,29,9,22);work.quadTo(10,14,5,7);work.quadTo(6,-5,-4,-5);work.close();
        fill(c,work,right?FUR:0xffd48b57);stroke(c,work,INK,1.6f);oval(c,-9,18,8,28,0xffffcc9a);
        drawLine(c,1,23,2,26,0xffac6550,1.2f);drawLine(c,-3,24,-3,26,0xffac6550,1.2f);c.restore();
    }
    private void eye(Canvas c,float x,float y,float rx,float ry,float gx,float gy,float open,boolean happy,boolean sad){
        if(open<.16f){
            work.rewind();work.moveTo(x-rx+2,y+3);work.quadTo(x,y+(happy?-8:7),x+rx-2,y+3);stroke(c,work,INK,2.35f);return;
        }
        c.save();c.scale(1,Math.max(.16f,open),x,y);
        oval(c,x-rx-1,y-ry-1,x+rx+1,y+ry+1,INK);
        oval(c,x-rx+.4f,y-ry+.1f,x+rx-.4f,y+ry-.3f,0xfffff6de);
        oval(c,x-7+gx,y-9+gy,x+8+gx,y+13+gy,0xff9c5b3d);
        oval(c,x-4.8f+gx,y-7+gy,x+6.2f+gx,y+11+gy,0xff432b2a);
        dot(c,x-1+gx,y-4+gy,2.8f,0xfffffff1);dot(c,x+3.8f+gx,y+5+gy,1.15f,0xfffae4b6);
        c.restore();
        if(sad)drawLine(c,x-7,y-ry+4,x-2,y-ry+1,0xffd49665,1f);
    }
    private void brow(Canvas c,float x,float y,float slant,boolean up){
        work.rewind();work.moveTo(x,y+slant);work.quadTo(x+8,y-5-(up?3:0),x+16,y-slant*.4f);stroke(c,work,SOFT_INK,2.65f);
    }
    private void painted(Canvas c,Path path,Shader shader,int color,float width){
        setPaint(Color.WHITE);p.setShader(shader);c.drawPath(path,p);p.setShader(null);stroke(c,path,color,width);
    }
    private static Path path(String data){return PathParser.createPathFromPathData(data);}
    private static float blend(float previous,float target,float dt,float hz){
        return previous+(target-previous)*(float)(1-Math.exp(-dt*hz));
    }
    private static float sin(float t){return (float)Math.sin(t);}
    private void setPaint(int color){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);}
    private void fill(Canvas c,Path path,int color){setPaint(color);c.drawPath(path,p);}
    private void stroke(Canvas c,Path path,int color,float width){
        setPaint(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);c.drawPath(path,p);
    }
    private void oval(Canvas c,float x,float y,float r,float b,int color){rect.set(x,y,r,b);setPaint(color);c.drawOval(rect,p);}
    private void dot(Canvas c,float x,float y,float r,int color){setPaint(color);c.drawCircle(x,y,r,p);}
    private void drawLine(Canvas c,float x,float y,float r,float b,int color,float w){setPaint(color);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,r,b,p);}
    private void text(Canvas c,String text,float x,float y,int size,int color){setPaint(color);p.setTextSize(size);p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);c.drawText(text,x,y,p);}
}

