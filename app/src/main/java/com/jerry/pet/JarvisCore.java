package com.jerry.pet;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import static com.jerry.pet.JerryMotion.Pose;

/** Original graphical HUD icon. No character or copied logo; overlay and settings share the renderer. */
final class JarvisCore {
    enum Mode {
        IDLE(0xff9cf4e8,0xffffca81,0xff174b57),
        LISTEN(0xff8bffe5,0xffd8fab1,0xff196465),
        WORK(0xffffcc87,0xff8df1e6,0xff5b452d),
        SPEAK(0xffbcfff0,0xffffd296,0xff235765),
        REACT(0xffc2fff4,0xffffca79,0xff22535f),
        ALERT(0xffffb37c,0xffa6fff3,0xff69443b),
        REST(0xff7bafaf,0xffbead8a,0xff152e39),
        SUCCESS(0xff96f5bc,0xffc9f9e3,0xff224a41),
        GREET(0xffa6ffe8,0xffffd691,0xff1e4a58),
        ATTENTION(0xffffd29a,0xfffff0c5,0xff63492e),
        AMUSED(0xffc3b8ff,0xff9df7ec,0xff413858),
        FOCUS(0xffa2ddff,0xffb6ffe7,0xff253755);

        final int rim,secondary,deep;
        final Shader outer,face;
        Mode(int rim,int secondary,int deep){
            this.rim=rim;this.secondary=secondary;this.deep=deep;
            outer=new RadialGradient(0,0,96,new int[]{
                alpha(deep,178),alpha(deep,122),alpha(OUTER_AMBER,52),alpha(OUTER_AMBER,0)
            },new float[]{0f,.59f,.79f,1f},Shader.TileMode.CLAMP);
            face=new RadialGradient(-13,-19,73,new int[]{deep,0xff101d2b,0xff080f1a},
                new float[]{0f,.57f,1f},Shader.TileMode.CLAMP);
        }
    }

    private static final int TICKS=48;
    private static final float[] UNIT_X=new float[TICKS],UNIT_Y=new float[TICKS];
    static {
        for(int i=0;i<TICKS;i++){double t=i*Math.PI*2/TICKS;UNIT_X[i]=(float)Math.cos(t);UNIT_Y[i]=(float)Math.sin(t);}
    }
    private static final int IVORY=0xffe9fffb;
    private static final int OUTER_AMBER=0xffffb166, OUTER_ORANGE=0xffff934f, OUTER_PALE=0xffffe1ad;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds=new RectF();
    private final Path path=new Path();

    static Mode modeFor(Pose pose){
        if(pose==null)return Mode.IDLE;
        switch(pose){
            case IDLE:return Mode.IDLE;
            case SLEEP:return Mode.REST;
            case LISTEN:return Mode.LISTEN;
            case THINK:return Mode.WORK;
            case TALK:return Mode.SPEAK;
            case CONCERN:case SAD:case ANNOYED:return Mode.ALERT;
            case HAPPY:case PROUD:case CHEER:case NOD:return Mode.SUCCESS;
            case WAVE:return Mode.GREET;
            case SURPRISE:case HOP:return Mode.ATTENTION;
            case LAUGH:case WINK:return Mode.AMUSED;
            case CURIOUS:case POINT:case PEEK:return Mode.FOCUS;
            default:return Mode.REACT;
        }
    }

    void draw(Canvas c,int width,int height,long ms,Pose pose,int direction,float voice){
        draw(c,width,height,ms,pose,direction,voice,false);
    }
    void draw(Canvas c,int width,int height,long ms,Pose pose,int direction,LipTrack.Frame frame,boolean reduced){
        draw(c,width,height,ms,pose,direction,frame==null?0f:frame.energy,reduced);
    }
    void draw(Canvas c,int width,int height,long ms,Pose pose,int direction,float voice,boolean reduced){
        if(width<1||height<1)return;
        Mode mode=modeFor(pose);
        float time=(ms%720000L)*.001f;
        float t=reduced?0f:time;
        float phase=wave(t*(mode==Mode.WORK?2.3f:1.7f));
        float little=reduced?0:phase;
        float signal=mode==Mode.SPEAK?(reduced?.47f:Math.max(0,Math.min(1f,voice))):0;
        float spin=reduced?0f:t*(mode==Mode.WORK?40:mode==Mode.LISTEN?28:12);
        float size=Math.min(width,height)/200f;
        c.save();
        c.translate(width*.5f,height*.5f);
        c.scale(size,size);
        float drift=reduced?0:mode==Mode.REACT?(direction<0?-1.3f:1.3f)*wave(t*2.5f):0;
        c.translate(drift,0);

        // Outer glow and a dark, raised bezel retain legibility over light and busy apps.
        gradient(c,96,mode.outer);
        gradient(c,70,mode.face);
        ring(c,69,alpha(IVORY,95),1.1f);
        ring(c,67,0xff081520,2.6f);
        ring(c,61,alpha(mode.rim,65),.95f);
        float outerStrength=mode==Mode.REST?.58f:1f;
        ring(c,79,halo(OUTER_AMBER,38,outerStrength),.8f);

        // Four compass brackets do not rotate. A separate animated ring carries the status.
        for(int i=0;i<4;i++){
            arc(c,88,42+i*90,6,halo(OUTER_AMBER,155,outerStrength),2.8f);
            int index=i*12;
            fill(halo(OUTER_AMBER,86,outerStrength));
            c.drawCircle(UNIT_X[index]*87,UNIT_Y[index]*87,1.45f,paint);
        }
        c.save();c.rotate(spin*.43f);
        for(int i=0;i<TICKS;i++){
            boolean mark=i%6==0;
            stroke(halo(mark?OUTER_PALE:OUTER_AMBER,mark?176:59,outerStrength),mark?1.5f:.9f);
            float r=mark?71:74;
            c.drawLine(UNIT_X[i]*r,UNIT_Y[i]*r,UNIT_X[i]*77,UNIT_Y[i]*77,paint);
        }
        c.restore();
        float rotorSpeed=mode==Mode.REST?spin*.35f:spin;
        arc(c,65,-59+rotorSpeed,88,halo(OUTER_AMBER,232,outerStrength),mode==Mode.LISTEN?3.9f:3.0f);
        arc(c,65,123+rotorSpeed,62,halo(OUTER_ORANGE,213,outerStrength),2.5f);
        arc(c,65,42+rotorSpeed,24,halo(OUTER_PALE,105,outerStrength),1.8f);
        arc(c,56,-13-rotorSpeed*.72f,43,alpha(mode.rim,135),2);
        arc(c,56,164-rotorSpeed*.72f,35,alpha(mode.rim,147),2);

        // Circuit landmarks and inner lens. Per-mode shapes distinguish states even without color.
        ring(c,47,alpha(mode.rim,53),1.1f);
        fill(alpha(mode.deep,232));c.drawCircle(0,0,40,paint);
        ring(c,40,alpha(mode.rim,113),1.35f);
        arc(c,37,-137,69,alpha(IVORY,86),1.5f);
        arc(c,37,35,78,alpha(mode.rim,73),1.5f);
        mark(c,-30,0,0,mode);mark(c,30,0,180,mode);
        if(mode==Mode.SUCCESS){
            arc(c,26,-130,259,alpha(mode.rim,175),1.85f);
            stroke(IVORY,3.9f);
            path.reset();path.moveTo(-13,1);path.lineTo(-4,10);path.lineTo(15,-9);c.drawPath(path,paint);
            spark(c,18,-20,4.2f+2*little,mode.secondary);
            spark(c,-19,19,2.3f+little,mode.secondary);
        }else if(mode==Mode.GREET){
            glyph(c,mode,9.5f,-8+little*7,true);
            for(int i=0;i<3;i++){
                float r=14+i*6;
                float a=little*(i+1)*3;
                arc(c,r,-109-a,57,alpha(mode.rim,238-i*49),2.55f-i*.30f);
                arc(c,r,72+a,57,alpha(mode.secondary,225-i*46),2.55f-i*.30f);
            }
            fill(mode.rim);c.drawCircle(-19,-9,1.3f,paint);c.drawCircle(19,9,1.3f,paint);
        }else if(mode==Mode.ATTENTION){
            ring(c,17,alpha(mode.rim,187),1.65f);
            ring(c,9,alpha(mode.secondary,205),1.75f);
            fill(IVORY);c.drawCircle(0,0,3.4f,paint);
            for(int i=0;i<8;i++){
                float a=i*45f+22.5f, length=(i%2==0?7:4)+little*2;
                c.save();c.rotate(a);
                stroke(i%2==0?mode.rim:mode.secondary,2.4f);c.drawLine(0,-22,0,-22-length,paint);
                c.restore();
            }
        }else if(mode==Mode.AMUSED){
            for(int i=-3;i<=3;i++){
                float m=Math.abs(i),h=3+m*.8f+(reduced?0:wave(t*4+i*.9f)*4);
                float y=(3-m)*(3.25f+little);
                fill(i==0?IVORY:alpha(mode.rim,198));
                c.drawRoundRect(i*6-1.7f,y-h,i*6+1.7f,y+h,1.6f,1.6f,paint);
            }
            spark(c,-20,-11,3.2f,mode.secondary);spark(c,20,-11,3.2f,mode.secondary);
        }else if(mode==Mode.FOCUS){
            ring(c,22,alpha(mode.rim,100),1.35f);
            ring(c,12,alpha(mode.rim,198),1.6f);
            float scan=reduced?0f:(little-.5f)*21f;
            stroke(mode.secondary,1.45f);c.drawLine(-20,scan,20,scan,paint);
            for(int i=0;i<4;i++){c.save();c.rotate(i*90f);
                stroke(mode.rim,2);c.drawLine(0,23,0,28,paint);c.restore();}
            fill(IVORY);c.drawCircle(0,scan,2.1f,paint);
        }else if(mode==Mode.REST){
            // The lower arcs form a closed lens. Ambient motion stays deliberately subtle.
            arc(c,17,20,141,mode.rim,2.35f);
            arc(c,22,34,112,alpha(mode.rim,97),1.35f);
            fill(alpha(mode.secondary,185));c.drawCircle(0,-6,2.1f+little*.3f,paint);
            fill(alpha(mode.secondary,118));c.drawCircle(-7,-6,1.1f,paint);c.drawCircle(7,-6,1.1f,paint);
        }else if(mode==Mode.SPEAK){
            for(int i=-3;i<=3;i++){
                float envelope=1f-Math.abs(i)*.17f;
                float inflection=reduced?1f:.72f+.28f*wave(t*12+i*.77f);
                float h=3f+envelope*(6+19*signal*inflection);
                fill(i==0?IVORY:alpha(mode.rim,182+Math.round(envelope*67)));
                c.drawRoundRect(i*7-1.65f,-h,i*7+1.65f,h,1.6f,1.6f,paint);
            }
        }else if(mode==Mode.WORK){
            float orbit=reduced?0:t*31f;
            arc(c,23,-79-orbit,108,mode.secondary,2.6f);
            arc(c,23,96-orbit,67,mode.rim,3.2f);
            arc(c,17,-20+orbit,130,alpha(mode.rim,94),1.5f);
            glyph(c,mode,7,0,false);
        }else if(mode==Mode.LISTEN){
            // Mirrored arcs widen gently, no animation when Reduce Motion is on.
            float spread=reduced?0:phase*3.8f;
            glyph(c,mode,8,0,true);
            arc(c,17+spread,315,90,mode.rim,2.8f);
            arc(c,17+spread,135,90,mode.rim,2.8f);
            arc(c,26+spread,321,78,alpha(mode.rim,148),2f);
            arc(c,26+spread,141,78,alpha(mode.rim,148),2f);
        }else if(mode==Mode.ALERT){
            arc(c,24,-75,116,alpha(mode.rim,197),2.5f);
            arc(c,24,65,128,alpha(mode.rim,197),2.5f);
            arc(c,24,217,45,alpha(mode.secondary,124),1.5f);
            stroke(mode.rim,3.2f);c.drawLine(0,-11,0,4,paint);
            fill(mode.rim);c.drawCircle(0,11,2.4f,paint);
        }else{
            boolean responding=mode==Mode.REACT;
            float swell=reduced?0:phase*(responding?2.4f:1.25f);
            glyph(c,mode,(mode==Mode.REST?12:16)+swell,responding?9:0,mode!=Mode.REST);
            if(responding){
                arc(c,30,15+rotorSpeed,64,mode.secondary,1.7f);
                arc(c,30,196+rotorSpeed,66,mode.secondary,1.7f);
            }
        }

        fill(alpha(mode.rim,155));
        for(int i=-1;i<=1;i++)c.drawCircle(i*5,51,i==0?1.5f:1f,paint);
        c.restore();
    }

    private void spark(Canvas c,float x,float y,float r,int color){
        path.reset();
        path.moveTo(x,y-r);path.lineTo(x+r*.27f,y-r*.27f);path.lineTo(x+r,y);
        path.lineTo(x+r*.27f,y+r*.27f);path.lineTo(x,y+r);path.lineTo(x-r*.27f,y+r*.27f);
        path.lineTo(x-r,y);path.lineTo(x-r*.27f,y-r*.27f);path.close();
        fill(color);c.drawPath(path,paint);
    }
    private void glyph(Canvas c,Mode mode,float r,float a,boolean highlight){
        c.save();c.rotate(a);
        path.reset();
        path.moveTo(0,-r);path.lineTo(r*.83f,-r*.23f);path.lineTo(r*.62f,r*.55f);
        path.lineTo(0,r);path.lineTo(-r*.83f,r*.23f);path.lineTo(-r*.62f,-r*.55f);path.close();
        fill(alpha(mode.rim,56));c.drawPath(path,paint);
        stroke(mode.rim,r>9?2.1f:1.5f);c.drawPath(path,paint);
        if(highlight){
            stroke(mode.secondary,1.9f);
            c.drawLine(-r*.35f,r*.38f,r*.42f,-r*.40f,paint);
        }
        c.restore();
    }
    private void mark(Canvas c,float x,float y,float degrees,Mode mode){
        c.save();c.translate(x,y);c.rotate(degrees);
        stroke(alpha(mode.rim,120),1.25f);
        c.drawLine(-2,-4,2,0,paint);c.drawLine(2,0,-2,4,paint);
        c.restore();
    }
    private void arc(Canvas c,float radius,float start,float span,int color,float width){
        stroke(color,width);bounds.set(-radius,-radius,radius,radius);c.drawArc(bounds,start,span,false,paint);
    }
    private void ring(Canvas c,float radius,int color,float width){
        stroke(color,width);c.drawCircle(0,0,radius,paint);
    }
    private void gradient(Canvas c,float radius,Shader shader){
        fill(0xffffffff);paint.setShader(shader);c.drawCircle(0,0,radius,paint);paint.setShader(null);
    }
    private void fill(int color){paint.setColor(color);paint.setStyle(Paint.Style.FILL);}
    private void stroke(int color,float width){
        paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(width);
        paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
    }
    private static float wave(float t){return .5f+.5f*(float)Math.sin(t);}
    private static int halo(int color,int a,float strength){return alpha(color,Math.round(a*strength));}
    private static int alpha(int color,int a){return (color&0x00ffffff)|(a<<24);}
}
