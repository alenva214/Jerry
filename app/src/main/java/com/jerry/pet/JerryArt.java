package com.jerry.pet;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import androidx.core.graphics.PathParser;
import static com.jerry.pet.JerryMotion.Pose;

/** Resolution-independent illustration, shared by the overlay and expression gallery. */
final class JerryArt {
    private static final int INK=0xff281b1b,SOFT_INK=0xff502718;
    private static final int CREAM=0xffffd99a,LIT_CREAM=0xffffe5b4,ROSE=0xffed899d;
    private static final int FUR=0xffb97942,SHADE=0xffa76332,TEAL=0xff60b7a6;
    // Flat vintage-cel shapes: oversized ears, swept hair, tiny feet, and a lean tail.
    private static final Path BODY=path("M90,116 C75,123 72,138 73,151 C73,168 86,178 103,177 C122,178 135,165 133,150 C134,133 125,121 113,116 Z");
    private static final Path BIB=path("M98,131 C85,129 80,141 81,153 C83,167 94,176 106,172 C122,169 129,156 123,143 C121,135 110,130 98,131 Z");
    private static final Path HEAD=path("M52,83 C53,65 66,53 82,48 C85,41 80,35 75,31 C84,32 92,37 96,44 C98,39 103,35 110,34 C107,39 108,43 111,47 C128,48 144,58 149,75 C153,83 150,91 151,95 C160,97 164,102 163,109 C162,119 149,124 141,124 C132,136 119,141 103,140 C83,139 66,132 60,119 L52,119 L56,113 L51,110 L55,105 C50,99 49,90 52,83 Z");
    private static final Path MUZZLE=path("M93,109 C105,103 114,104 124,106 C134,98 146,96 155,100 C164,103 163,112 155,118 C150,122 145,123 140,122 C133,135 120,140 105,138 C90,137 81,130 81,122 C81,116 87,111 93,109 Z");
    private static final Path EAR=path("M64,83 C44,86 20,73 17,50 C13,26 27,11 47,10 C69,9 85,26 87,46 C89,65 80,79 64,83 Z");
    private static final Path INNER_EAR=path("M61,72 C44,76 26,64 25,47 C23,28 32,19 48,19 C66,19 77,33 78,49 C78,60 72,69 61,72 Z");
    private static final Path STAR = path("M0,-8 Q2,-2 8,0 Q2,2 0,8 Q-2,2 -8,0 Q-2,-2 0,-8 Z");
    private static final Path HEART = path("M0,7 C-4,3 -9,0 -7,-5 C-5,-8 -1,-7 0,-4 C2,-8 6,-8 8,-4 C10,0 3,5 0,7 Z");

    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path work=new Path();
    private final RectF rect=new RectF();
    private Pose pose=Pose.IDLE;
    private long poseSince=0;
    private float smoothMouth=.05f, smoothTilt, smoothStride, smoothLeft, smoothRight, smoothSpread=1f;
    private LipTrack.Shape mouthShape=LipTrack.Shape.REST;
    private static final LipTrack.Frame SILENT=new LipTrack.Frame(LipTrack.Shape.REST,0);
    private long lastFrame;
    private long turnAt=0;
    private int facing=1;

    void draw(Canvas c,int width,int height,long ms,Pose next,int dir,float mouth) {
        draw(c,width,height,ms,next,dir,mouth,false);
    }

    void draw(Canvas c,int width,int height,long ms,Pose next,int dir,float mouth,boolean reduced) {
        draw(c,width,height,ms,next,dir,next==Pose.TALK
            ?new LipTrack.Frame(LipTrack.Shape.OPEN,mouth>=0?mouth:.55f+sin(ms*.023f)*.32f):SILENT,reduced);
    }
    void draw(Canvas c,int width,int height,long ms,Pose next,int dir,LipTrack.Frame lip,boolean reduced) {
        float dt=lastFrame==0?.016f:Math.min(.06f,Math.max(.001f,(ms-lastFrame)/1000f));
        lastFrame=ms;
        float flow=reduced?0:1;
        if(poseSince==0||pose!=next){pose=next;poseSince=ms;}
        if(facing!=dir){facing=dir;turnAt=ms;}
        float age=(ms-poseSince)/1000f,t=ms/1000f;
        boolean fast=pose==Pose.RUN, sneak=pose==Pose.SNEAK, skidding=pose==Pose.SKID;
        boolean walking=pose==Pose.WALK||fast||sneak;
        boolean asleep=pose==Pose.SLEEP;
        boolean laugh=pose==Pose.LAUGH;
        boolean dragging=pose==Pose.DRAG;
        smoothStride=blend(smoothStride,walking?1:0,dt,11);
        float stride=sin(t*(fast?28:sneak?8:15))*smoothStride*flow;
        float bounce=Math.abs(stride)*(fast?9:sneak?2:5.7f);
        if(pose==Pose.HOP||pose==Pose.CHEER)bounce+=Math.abs(sin(age*6.4f))*(pose==Pose.HOP?23:16);
        if(pose==Pose.PEEK)bounce-=7+sin(age*5)*4;
        if(skidding)bounce-=8*Math.max(0,1-age/.55f);
        if(pose==Pose.HAPPY||pose==Pose.SURPRISE||pose==Pose.WAVE||pose==Pose.LOVE)
            bounce+=Math.max(0,sin(age*11))*11*Math.max(0,1-age/.9f);
        if(laugh)bounce+=Math.abs(sin(age*18))*4;
        bounce*=flow;
        float breath=sin(t*(asleep?2f:3.2f))*1.65f*flow;
        float tilt=asleep?16:pose==Pose.LISTEN?-11:pose==Pose.CURIOUS?-14:
             pose==Pose.CONCERN?8:pose==Pose.SHY?9:pose==Pose.THINK?-6:pose==Pose.SAD?7:
             fast?-14:sneak?-11:skidding?16:pose==Pose.DIZZY?sin(age*18)*15:pose==Pose.NOD?sin(age*12)*12:0;
        smoothTilt=blend(smoothTilt,tilt+sin(t*2.7f)*2.4f*flow,dt,10);
        mouthShape=pose==Pose.TALK?lip.shape:pose==Pose.SURPRISE?LipTrack.Shape.ROUND:LipTrack.Shape.OPEN;
        float desired=pose==Pose.TALK?(mouthShape==LipTrack.Shape.REST||mouthShape==LipTrack.Shape.CLOSED?0:lip.energy):
             laugh?.85f+sin(age*20)*.10f:pose==Pose.SURPRISE?.86f:pose==Pose.CHEER?.7f:0;
        float spread=mouthShape==LipTrack.Shape.ROUND?.62f:mouthShape==LipTrack.Shape.WIDE?1.17f:1;
        smoothMouth=blend(smoothMouth,desired,dt,mouthShape==LipTrack.Shape.CLOSED?36:23);
        smoothSpread=blend(smoothSpread,spread,dt,24);

        c.save();
        float scale=Math.min(width,height)/196f;
        c.translate((width-196*scale)/2,(height-196*scale)/2);
        c.scale(scale,scale);
        // Reserve room for high ears and jump arcs without moving the feet's screen anchor.
        c.scale(.90f,.90f,104,177);
        oval(c,48,175,154,187,0x25402531);
        oval(c,65,178,142,185,0x24402531);
        if(dir<0){c.translate(196,0);c.scale(-1,1);}
        c.translate(0,-bounce+(dragging?-8:0));
        if(fast||sneak)c.rotate((fast?13:8)*flow,104,166);
        if(pose==Pose.STRETCH)c.scale(.94f,1.08f,104,176);
        if(skidding)c.scale(1.13f,.89f,104,176);
        float turn=Math.max(0,1-(ms-turnAt)/160f)*flow;
        c.translate(102,0);c.scale(1-.15f*turn,1);c.translate(-102,0);

        // Animate from the root outward: tail, legs, torso, arms, then the face.
        float wag=(asleep?3:walking?14:8)*sin(t*4.1f)*flow;
        work.rewind();work.moveTo(83,159);work.cubicTo(66,170,36,181,24,168);
        work.cubicTo(16,159,21,144-wag,11,147-wag);
        stroke(c,work,INK,4.8f);stroke(c,work,FUR,2.9f);
        foot(c,83,167,stride*(fast?27:17),dragging,asleep);foot(c,119,166,-stride*(fast?27:17),dragging,asleep);
        c.save();c.scale(1,1+breath*.006f,100,167);
        fill(c,BODY,FUR);stroke(c,BODY,INK,2.1f);
        fill(c,BIB,CREAM);stroke(c,BIB,0xffa46a40,.9f);c.restore();
        boolean wave=pose==Pose.WAVE||pose==Pose.PROUD;
        float lf=dragging?45:walking?stride*(fast?55:31):pose==Pose.SHY?-23:asleep?16:breath*2;
        float rf=wave?-138+sin(age*14)*23*flow:dragging?-53:walking?-stride*(fast?54:31):pose==Pose.THINK?-54:pose==Pose.SHY?-18:pose==Pose.LOVE?-48:breath*2;
        if(pose==Pose.CHEER){lf=122+sin(age*9)*12*flow;rf=-147-sin(age*9)*13*flow;}
        if(pose==Pose.POINT){lf=18;rf=-93;}
        if(pose==Pose.SHRUG){lf=79;rf=-83;}
        if(pose==Pose.STRETCH){lf=137;rf=-136;}
        if(pose==Pose.PEEK){lf=76;rf=-72;}
        if(pose==Pose.ANNOYED){lf=-38;rf=37;}
        if(skidding){lf=90;rf=-96;}
        smoothLeft=blend(smoothLeft,lf,dt,walking?25:12);
        smoothRight=blend(smoothRight,rf,dt,walking?25:12);
        boolean armsFront=pose==Pose.CHEER||pose==Pose.STRETCH||pose==Pose.SHRUG;
        boolean handFront=wave||pose==Pose.POINT;
        if(!armsFront)arm(c,77,130,smoothLeft,false);
        if(!armsFront&&!handFront)arm(c,126,132,smoothRight,true);
        c.save();
        c.rotate(smoothTilt,103,116);
        c.translate(0,breath+(dragging?3:0));
        c.save();c.translate(85,1);c.scale(.80f,.82f,23,32);c.rotate(-11+sin(t*3)*4*flow,58,69);
        ear(c);c.restore();
        c.save();c.rotate(6+sin(t*3.3f+2)*5*flow+(pose==Pose.LISTEN?8:0),68,74);ear(c);c.restore();
        fill(c,HEAD,FUR);stroke(c,HEAD,INK,2.4f);
        fill(c,MUZZLE,LIT_CREAM);stroke(c,MUZZLE,0xff663d25,1.25f);
        if(pose==Pose.SHY||pose==Pose.LOVE){oval(c,66,104,87,114,0x89ed9798);oval(c,151,106,166,114,0x75ed9798);}
        face(c,age,t);
        c.restore();
        if(armsFront)arm(c,77,133,smoothLeft,false);
        if(armsFront||handFront)arm(c,136,134,handFront?Math.max(-130,smoothRight):smoothRight,true);
        c.restore();

        // Small readable status cues do not replace the expression.
        c.save();
        c.translate((width-196*scale)/2,(height-196*scale)/2);
        c.scale(scale,scale);
        // Reserve room for high ears and jump arcs without moving the feet's screen anchor.
        c.scale(.90f,.90f,104,177);
        if(pose==Pose.THINK) for(int i=0;i<3;i++) dot(c,115+i*12,16,2.7f+1.5f*Math.max(0,sin(age*6-i)),0xffffdb9d);
        if(asleep){float lift=(age%1.9f)*6;text(c,"z",132,34-lift,14,0xffb4c9ea);text(c,"Z",149,22-lift,18,0xffdeebff);}
        if(pose==Pose.LOVE||pose==Pose.HAPPY||pose==Pose.PROUD||pose==Pose.WINK){
            c.save();c.translate(152,32-sin(age*3)*5);c.rotate(-12);
            fill(c,pose==Pose.LOVE?HEART:STAR,pose==Pose.LOVE?0xfff29bb0:0xffffd498);c.restore();
        }
        if(pose==Pose.CURIOUS||pose==Pose.SURPRISE)text(c,pose==Pose.CURIOUS?"?":"!",155,35,23,0xffffcd83);
        if(pose==Pose.LISTEN){dot(c,151,43,3.5f,TEAL);dot(c,159,37,2.5f,0xff9ce0c2);}
        if(pose==Pose.CHEER||pose==Pose.HOP||pose==Pose.DIZZY)
            for(int i=0;i<3;i++){c.save();c.translate(47+i*52,34-13*sin(age*7+i));c.rotate((age*105+i*45)*flow);fill(c,STAR,i==1?0xfff8bb64:0xffffe3a4);c.restore();}
        if(skidding||fast){
            float a=Math.max(0,1-age/1.2f);
            for(int i=0;i<3;i++)dot(c,35-i*9,169+i*3,4+i,((int)(84*a)<<24)|0x00eac1a2);
        }
        c.restore();
    }

    private void face(Canvas c,float age,float t) {
        boolean smile=pose==Pose.HAPPY||pose==Pose.WAVE||pose==Pose.PROUD||pose==Pose.LOVE||pose==Pose.CHEER||pose==Pose.HOP||pose==Pose.RUN;
        boolean sad=pose==Pose.SAD||pose==Pose.CONCERN;
        boolean annoyed=pose==Pose.ANNOYED||pose==Pose.SNEAK;
        boolean wide=pose==Pose.SURPRISE||pose==Pose.LISTEN||pose==Pose.DRAG;
        int phase=(int)(t*1000)%4700;
        float blink=phase<145?Math.abs(phase-72)/72f:1;
        if(pose==Pose.SLEEP||pose==Pose.LAUGH||pose==Pose.LOVE)blink=.02f;
        if(pose==Pose.SHY)blink=Math.min(blink,.64f);
        if(annoyed)blink=Math.min(blink,.65f);
        float gx=pose==Pose.SHY?-4:pose==Pose.THINK?1:pose==Pose.CURIOUS?-2:sin(t*1.8f)*2;
        float gy=pose==Pose.THINK?-4:pose==Pose.SAD?4:pose==Pose.LISTEN?-1:0;
        eye(c,90,85,14,wide?23:20,gx+2,gy,pose==Pose.WINK?.03f:blink,smile,sad);
        eye(c,124,83,13,wide?22:19,gx+2,gy,blink,smile,sad);
        brow(c,78,62,annoyed?-5:sad?-5:pose==Pose.CURIOUS?-7:wide?-4:2,pose==Pose.THINK);
        brow(c,115,60,annoyed?6:sad?4:wide?-5:1,pose==Pose.CURIOUS);
        work.rewind();work.moveTo(138,96);work.cubicTo(145,93,155,95,156,101);
        work.cubicTo(155,108,148,111,143,108);work.cubicTo(137,105,135,99,138,96);work.close();fill(c,work,INK);
        oval(c,143,96,150,99,0xffd4a88b);
        if(smoothMouth>.115f){
            float open=3+smoothMouth*18,w=(mouthShape==LipTrack.Shape.ROUND?13:17)*smoothSpread;
            if(mouthShape==LipTrack.Shape.TEETH)open=Math.min(open,11);
            work.rewind();work.moveTo(119-w,114);
            work.quadTo(124,119-smoothMouth*8,124+w,113);
            work.cubicTo(127+w,119,126+w*.65f,115+open,123,117+open);
            work.cubicTo(112,118+open,107-w*.85f,117+open*.3f,119-w,114);work.close();
            fill(c,work,INK);
            if(mouthShape!=LipTrack.Shape.ROUND||pose==Pose.TALK){
                oval(c,119-w*.56f,113+open*.67f,125+w*.46f,114+open*.94f,ROSE);
                if(mouthShape==LipTrack.Shape.TEETH||mouthShape==LipTrack.Shape.WIDE||smile)
                    oval(c,111,113,134,116.5f,0xfffff8e8);
                if(mouthShape==LipTrack.Shape.TONGUE)oval(c,118,116+open*.25f,130,115+open*.82f,ROSE);
            }
        } else {
            work.rewind();work.moveTo(104,119);
            if(sad||annoyed)work.quadTo(117,111,132,119);
            else if(pose==Pose.THINK||pose==Pose.CURIOUS||mouthShape==LipTrack.Shape.CLOSED)work.quadTo(119,122,134,117);
            else work.cubicTo(113,128,128,130,140,114);
            stroke(c,work,INK,1.8f);
            if(smile||pose==Pose.IDLE){
                work.rewind();work.moveTo(103,120);work.quadTo(101,117,106,116);stroke(c,work,INK,1.35f);
            }
        }
        for(int i=0;i<3;i++){
            dot(c,140+i*3,113+(i%2)*3,1.0f,0xff98614c);
            dot(c,91+i*3,116+(i%2)*3,.9f,0xff98614c);
        }
        work.rewind();work.moveTo(148,113);work.quadTo(155,110,162,111);
        work.moveTo(147,117);work.quadTo(154,117,160,120);stroke(c,work,0xff784f4a,1.15f);
    }

    private void ear(Canvas c){fill(c,EAR,FUR);stroke(c,EAR,INK,2.25f);fill(c,INNER_EAR,ROSE);stroke(c,INNER_EAR,0xffba5f68,1.0f);}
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
        oval(c,x-4.8f+gx,y-7+gy,x+6.8f+gx,y+11+gy,INK);
        dot(c,x-1+gx,y-4+gy,2.45f,0xfffffff1);
        c.restore();
        if(sad)drawLine(c,x-7,y-ry+4,x-2,y-ry+1,0xffd49665,1f);
    }
    private void brow(Canvas c,float x,float y,float slant,boolean up){
        work.rewind();work.moveTo(x,y+slant);work.quadTo(x+8,y-5-(up?3:0),x+16,y-slant*.4f);stroke(c,work,SOFT_INK,2.65f);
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

