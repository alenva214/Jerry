package com.jerry.pet;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.Random;
import static com.jerry.pet.JerryMotion.Pose;

/** Energy sphere: luminous nucleus, a projected triangular shell, ember halo and segmented orbits. */
final class JarvisCore {
    private static final int WHITE=0xffffffdd, GOLD=0xffffd75b, AMBER=0xffffa72d,
        ORANGE=0xfff36b10, RED=0xffd53d05, DARK=0xff482006;
    private static final float TWO_PI=6.2831853f;
    private static final int TICKS=88, SPARKS=365, TIERS=7;
    private static final float[] UX=new float[TICKS],UY=new float[TICKS];
    private static final float[] PX=new float[SPARKS],PY=new float[SPARKS],PULSE=new float[SPARKS];
    private static final int[] PARTICLE_TIER=new int[SPARKS];
    private static final int[] PARTICLE_COLOR={0xfff27513,0xffff9c1b,0xffffd251,WHITE};
    private static final float[] PARTICLE_DOT={.7f,1.05f,1.55f,2.15f};
    private static final int[] PARTICLE_ALPHA={70,119,156,229};
    private static final int[] MESH_COLORS={RED,ORANGE,AMBER,AMBER,GOLD,GOLD,WHITE};
    private static final int[] MESH_ALPHAS={63,91,114,135,156,190,203};
    private static final float[] MESH_WIDTH={.58f,.68f,.74f,.86f,.91f,1f,1.05f};
    private static final RadialGradient ATMOSPHERE=radial(0,0,100,
        new int[]{0x388b2200,0x405b1601,0x5d9a2900,0x31a23500,0x0c6b2300,0x00d44b06},
        new float[]{0,.38f,.55f,.68f,.88f,1});
    private static final RadialGradient SHELL=radial(0,0,58,
        new int[]{0x00611b00,0x21802701,0x409a3100,0x56bd4702,0x00e05403},
        new float[]{0,.40f,.79f,.91f,1});
    private static final RadialGradient PLASMA=radial(-1,1,48,
        new int[]{0xcbfffab0,0xaaffc041,0x67f2740c,0x26ee4f04,0x00f35a03},
        new float[]{0,.19f,.40f,.71f,1});
    private static final RadialGradient NUCLEUS=radial(-1,-1.3f,22,
        new int[]{0xfffffff1,0xfffffcb3,0xffffda51,0xc8ff9a10,0x3bfc6905,0x00ef5403},
        new float[]{0,.18f,.39f,.57f,.80f,1});
    private static final LinearGradient BEAM=new LinearGradient(0,0,98,0,
        new int[]{0x00fff0a0,0xc3ffe47d,0x97ffb347,0x58ff721c,0x00ff6100},
        new float[]{0,.20f,.46f,.78f,1},Shader.TileMode.CLAMP);

    static {
        for(int i=0;i<TICKS;i++){float phase=i*TWO_PI/TICKS;UX[i]=cos(phase);UY[i]=sin(phase);}
        Random seed=new Random(0x4a4152564953L);
        for(int i=0;i<SPARKS;i++){
            float phase=seed.nextFloat()*TWO_PI;
            float r;
            if(i<176)r=56+seed.nextFloat()*17;             // density strongest on the globe's edge
            else if(i<329)r=69+seed.nextFloat()*27;
            else r=11+seed.nextFloat()*39;
            float tilt=cos(phase*3)*2.3f+sin(phase*7)*2.9f;
            PX[i]=cos(phase)*(r+tilt);PY[i]=sin(phase)*(r+tilt);
            PULSE[i]=seed.nextFloat();
            float rare=seed.nextFloat();
            PARTICLE_TIER[i]=rare>.974f?3:rare>.75f?2:rare>.37f?1:0;
        }
    }

    enum Mode {
        IDLE(0xffff9e29,.63f,10,.15f), LISTEN(0xffffdb6b,1.05f,18,.35f),
        WORK(0xffffac3f,1.04f,31,.25f), SPEAK(0xffffdd71,.81f,17,.34f),
        REACT(0xffffbf4f,.82f,15,.26f), ALERT(0xffff7646,.80f,9,.23f),
        REST(0xffdc7d28,.33f,3,.02f), SUCCESS(0xffffe986,.98f,18,.45f),
        GREET(0xffffb942,.91f,17,.35f), ATTENTION(0xffffd26a,1f,22,.49f),
        AMUSED(0xffff9f33,.91f,19,.37f), FOCUS(0xffffc869,.79f,12,.28f);

        final int ring; final float speed,rotor,power;
        Mode(int ring,float speed,float rotor,float power){this.ring=ring;this.speed=speed;this.rotor=rotor;this.power=power;}
    }

    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path(),facetVeils=new Path();
    private final RectF bounds=new RectF();
    private final Path[] tubes=new Path[TIERS];
    private final float[] x=new float[OrbMesh.VERTICES],y=new float[OrbMesh.VERTICES],z=new float[OrbMesh.VERTICES];
    private final float[][] points=new float[4][SPARKS*2];
    private final int[] pointCount=new int[4];
    private float yaw,rotation;
    private final SpeechPulse voicePulse=new SpeechPulse();
    private final OrbVoiceMotion voiceMotion=new OrbVoiceMotion();
    private final OrbDepth.Camera orbitCamera=new OrbDepth.Camera();
    private final float[] orbitQuad=new float[6];
    private final Path[] orbitFilaments=new Path[5], orbitRibbon=new Path[5];
    private static final int ORBIT_STEPS=88;
    private static final float[] ORB_COS=new float[ORBIT_STEPS+1],ORB_SIN=new float[ORBIT_STEPS+1];
    static{
        for(int i=0;i<=ORBIT_STEPS;i++){
            float phi=i*TWO_PI/ORBIT_STEPS;ORB_COS[i]=cos(phi);ORB_SIN[i]=sin(phi);
        }
    }
    private long lastTime;

    JarvisCore(){
        for(int i=0;i<tubes.length;i++)tubes[i]=new Path();
        for(int i=0;i<orbitFilaments.length;i++){orbitFilaments[i]=new Path();orbitRibbon[i]=new Path();}
    }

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

    void setSpeechMotionStrength(int percent){voiceMotion.setStrength(percent);}

    void draw(Canvas c,int width,int height,long ms,Pose pose,int direction,float voice){
        draw(c,width,height,ms,pose,direction,voice,false);
    }
    void draw(Canvas c,int width,int height,long ms,Pose pose,int direction,LipTrack.Frame frame,boolean reduced){
        draw(c,width,height,ms,pose,direction,frame==null?0f:frame.energy,frame==null?0f:frame.pitchHz,reduced);
    }
    void draw(Canvas c,int width,int height,long ms,Pose pose,int direction,float voice,boolean reduced){
        draw(c,width,height,ms,pose,direction,voice,0,reduced);
    }
    void drawEnergy(Canvas c,int width,int height,long ms,Pose pose,int direction,LipTrack.Frame frame,boolean reduced){
        draw(c,width,height,ms,pose,direction,frame==null?0:frame.energy,frame==null?0:frame.pitchHz,reduced,true,frame!=null&&frame.measured);
    }
    /** Short core glow; it never adds another orbit or changes hit-testing. */
    void drawIgnition(Canvas c,int width,int height,float flare,float sweep){
        int saved=c.save();
        c.translate(width*.5f,height*.5f);
        float unit=Math.min(width,height)/200f;
        c.scale(unit,unit);
        gradient(c,98,ENERGY_LIGHT,flare*.38f);
        gradient(c,19,SUN,Math.min(1f,flare*1.16f));
        for(int i=0;i<10;i++){
            float angle=.32f+i*TWO_PI/10f,dx=cos(angle),dy=sin(angle);
            float end=16+sweep*(61+(i%3)*6);
            float start=Math.max(7f,end-9f-flare*17f);
            stroke(shade(AMBER,170,flare),i%2==0?1.1f:.62f);
            c.drawLine(dx*start,dy*start,dx*end,dy*end,paint);
            fill(shade(WHITE,170,flare));
            c.drawCircle(dx*end,dy*end,i%2==0?1.35f:.82f,paint);
        }
        c.restoreToCount(saved);
    }
    private void draw(Canvas c,int width,int height,long ms,Pose pose,int direction,float voice,float pitchHz,boolean reduced){
        draw(c,width,height,ms,pose,direction,voice,pitchHz,reduced,false,false);
    }
    private void draw(Canvas c,int width,int height,long ms,Pose pose,int direction,float voice,float pitchHz,boolean reduced,boolean energy,boolean measured){
        if(width<1||height<1)return;
        Mode mode=modeFor(pose);
        float dt=lastTime==0?0:Math.min(.06f,Math.max(0,(ms-lastTime)*.001f));
        lastTime=ms;
        voiceMotion.step(dt,mode==Mode.SPEAK?voice:0,mode==Mode.SPEAK?pitchHz:0,measured,reduced);
        // Integrate spin rather than multiplying time by state speed, so state changes don't jump.
        if(!reduced){yaw=(yaw+dt*mode.speed)%TWO_PI;rotation=(rotation+dt*(mode.rotor+(energy?voiceMotion.accents()*70f:0)))%360f;}
        float angle=reduced?0:rotation;
        float phase=reduced?0:(ms%120000L)*.001f;
        float breathing=reduced?0:sin(phase*2.4f);
        float signal=mode==Mode.SPEAK?(reduced?.34f:clamp((Float.isFinite(voice)?voice:0)*voiceMotion.strength()*1.55f)):0;
        float power=mode.power+.38f*signal;
        float ambient=mode==Mode.REST?.62f:1f;
        float globe=OrbMesh.VIEW_RADIUS*(1+.019f*breathing+.039f*signal);
        // Resize the drawing, never the overlay window or its touch target.
        float swell=energy?voiceMotion.size():voicePulse.step(dt,mode==Mode.SPEAK?voice*voiceMotion.strength():0,pitchHz,reduced||voiceMotion.strength()==0);
        float scale=Math.min(width,height)/200f*(energy?1f:swell);
        int saved=c.save();
        c.translate(width*.5f,height*.5f);
        c.scale(scale,scale);

        if(energy){energyOrb(c,angle,phase,voiceMotion.energy(),voiceMotion.accents(),voiceMotion.tilt(),ambient,reduced);c.restoreToCount(saved);return;}
        // Every shader terminates in zero alpha; no opaque plate behind the graphic.
        gradient(c,100,ATMOSPHERE,ambient);
        rays(c,angle*.30f,power,ambient);
        ring(c,89,shade(ORANGE,38,ambient),.62f);
        ring(c,81,shade(ORANGE,70,ambient),.85f);
        ring(c,66,shade(AMBER,42,ambient),.65f);
        for(int i=0;i<4;i++){
            arc(c,90,angle*.31f+22+i*90,11+i*2,shade(AMBER,136-i*16,ambient),1.05f);
            arc(c,83,-angle*.43f+52+i*90,28+i*3,shade(GOLD,100-i*11,ambient),.90f);
        }
        ticks(c,angle*.51f,ambient);
        particleField(c,angle*.19f,breathing,ambient);
        lens(c,globe,ambient);
        mesh(c,reduced?-.59f:yaw-.59f,.37f+.055f*breathing,reduced?.16f:.16f+sin(phase*.72f)*.08f,globe,ambient);
        hearth(c,phase,power,ambient,reduced);
        orbits(c,angle,mode,signal,ambient);
        if(mode==Mode.LISTEN||mode==Mode.SPEAK||mode==Mode.ATTENTION){
            float a=mode==Mode.LISTEN?6:24;
            float lift=mode==Mode.SPEAK?signal*1.1f:0;
            for(int i=0;i<2;i++)arc(c,92+lift,a+i*180,27+12*signal,shade(mode.ring,190,ambient),1.45f);
        }
        c.restoreToCount(saved);
    }

    private static final RadialGradient ENERGY_LIGHT=radial(0,0,98,
        new int[]{0xffffdfa0,0xfff9c17c,0xcde7882c,0x83a84717,0x328a2b09,0x25ee6924,0x00d44608},
        new float[]{0,.055f,.114f,.190f,.38f,.70f,1});
    private static final RadialGradient SUN=radial(0,0,19,
        new int[]{0xfffffff1,0xffffe9ba,0xffffbd70,0x9ef98630,0x00ff8c09},
        new float[]{0,.25f,.43f,.64f,1});
    private static final LinearGradient HEAT_RAY=new LinearGradient(0,0,100,0,
        new int[]{0xfffffb91,0xffff9a18,0xcbff7511,0x2cf85200,0x00ff6a04},
        new float[]{0,.15f,.36f,.83f,1},Shader.TileMode.CLAMP);
    private static final float[] LASERS={-169,-152,-136,-112,-93,-79,-64,-48,-30,-13,5,18,37,54,77,101,126,142,157};
    private static final float[] REACH={84,71,97,89,96,66,95,77,93,98,79,88,93,98,69,99,89,76,99};
    private static final int DUST=850, DUST_TIERS=6;
    private final float[][] dustPoints=new float[DUST_TIERS][DUST*2];
    private final int[] dustCount=new int[DUST_TIERS];
    private static final int[] DUST_INK={0xffff7621,0xffff941d,0xffffb749,0xffffdc79,0xffffba50,0xfffff0b0};
    private static final int[] DUST_ALPHA={78,130,178,226,66,251};
    private static final float[] DUST_WIDTH={.45f,.66f,.92f,1.18f,2.65f,1.24f};
    private static final float[] DUST_A=new float[DUST],DUST_R=new float[DUST],DUST_F=new float[DUST];
    static{
        Random random=new Random(0x454e455247594cL);
        for(int i=0;i<DUST;i++){
            float a=random.nextFloat()*TWO_PI,p=random.nextFloat();
            DUST_A[i]=a;DUST_F[i]=random.nextFloat();
            float clump=sin(a*3+.8f)*5f+cos(a*7-1.1f)*3f;
            DUST_R[i]=i<670?60+22*p+clump:35+53*p;
        }
    }
    private void energyOrb(Canvas c,float angle,float phase,float signal,float accents,float tilt,float ambient,boolean reduced){
        gradient(c,98,ENERGY_LIGHT,ambient*(.91f+.09f*signal));
        ring(c,79,shade(AMBER,130,ambient),.54f);
        ring(c,86,shade(ORANGE,140,ambient),.66f);
        arc(c,91,204+angle*.23f,280,shade(GOLD,138,ambient),.52f);
        orbitDepth(c,angle,phase,ambient,reduced,false,accents,tilt);
        for(int i=0;i<LASERS.length;i++){
            float w=(i%4==0?1.35f:i%3==0?.89f:.56f);
            int layer=c.save();c.rotate(LASERS[i]+(reduced?0:angle*.08f));
            stroke(shade(ORANGE,67,ambient),1.65f*w);
            c.drawLine(10,0,REACH[i]*.95f,0,paint);
            stroke(shade(GOLD,140+(i%3==0?72:0),ambient),.48f+.26f*w);
            c.drawLine(10,0,REACH[i]*.95f,0,paint);
            fill(WHITE);paint.setShader(HEAT_RAY);paint.setAlpha(Math.round((i%3==0?188:108)*ambient));
            path.rewind();path.moveTo(9,-w);path.lineTo(REACH[i],-.14f);path.lineTo(REACH[i],.15f);path.lineTo(9,w);path.close();
            c.drawPath(path,paint);paint.setShader(null);
            if(i%3==0){
                stroke(shade(ORANGE,160,ambient),.43f);
                c.drawLine(15,1.15f,REACH[i]*.76f,.68f,paint);
            }
            c.restoreToCount(layer);
        }
        // Amber globe: two finer projected meshes, not an opaque face or placeholder symbol.
        for(int layer=0;layer<2;layer++){
            OrbMesh.project((reduced?-.59f:yaw-.59f)+layer*.77f,.38f+layer*.47f,.12f-layer*.29f,(layer==0?56:54)*(1+.042f*signal),x,y,z);
            for(Path line:tubes)line.rewind();
            for(int i=0;i<OrbMesh.LINE.length;i+=2){
                int a=OrbMesh.LINE[i],b=OrbMesh.LINE[i+1];
                int tier=Math.max(0,Math.min(TIERS-1,(int)((z[a]+z[b]+2)*1.75f)));
                if(layer==1&&(i%6==0||tier<2))continue;
                tubes[tier].moveTo(x[a],y[a]);tubes[tier].lineTo(x[b],y[b]);
            }
            for(int i=0;i<TIERS;i++){
                stroke(shade(i>4?AMBER:i>2?ORANGE:RED,layer==0?112+i*13:60+i*9,ambient),layer==0?.68f:.49f);
                c.drawPath(tubes[i],paint);
            }
        }
        for(int i=0;i<DUST_TIERS;i++)dustCount[i]=0;
        for(int i=0;i<DUST;i++){
            float a=DUST_A[i]+angle*.00155f,f=DUST_F[i];
            float r=OrbHalo.radius(DUST_R[i],signal,accents,f,reduced);
            float dx=cos(a)*r,dy=sin(a)*r;
            int tier=Math.min(3,(int)(unitTwinkle(f,phase,reduced)*4));
            putDust(tier,dx,dy);
            if(f>.956f){putDust(4,dx,dy);putDust(5,dx,dy);}
        }
        for(int tier=0;tier<DUST_TIERS;tier++){
            stroke(shade(DUST_INK[tier],DUST_ALPHA[tier],ambient),DUST_WIDTH[tier]);
            c.drawPoints(dustPoints[tier],0,dustCount[tier],paint);
        }
        // Draw nearby rail faces last; they cross in front of the globe, not under the wireframe.
        orbitDepth(c,angle,phase,ambient,reduced,true,accents,tilt);
        int nucleus=c.save();
        float flare=1+.15f*signal+.11f*accents+(reduced?0:.035f*sin(phase*3));
        c.scale(flare,flare);
        gradient(c,19,SUN,ambient*(.85f+.15f*accents));
        fill(shade(0xffffff78,255,ambient));c.drawCircle(0,0,9.15f+1.15f*accents,paint);
        c.restoreToCount(nucleus);
    }

    private static float unitTwinkle(float f,float phase,boolean reduced){
        return clamp(f+(reduced?0:.12f*sin(phase*3.1f+f*81)));
    }
    private void putDust(int tier,float x,float y){
        int j=dustCount[tier];
        dustPoints[tier][j]=x;dustPoints[tier][j+1]=y;dustCount[tier]=j+2;
    }
    private void orbitDepth(Canvas c,float angle,float phase,float ambient,boolean reduced,boolean near,float accents,float tilt){
        float time=reduced?0:phase;
        // One continuous ring. Its orbit plane leans in two axes, rather than rotating a flat sprite.
        orbitRail(c,78.5f,5.75f+1.0f*accents,.49f+.24f*cos(time*TWO_PI/10f)+tilt,
            .48f*sin(time*TWO_PI/12f+.55f),.22f*sin(time*TWO_PI/15f+.9f)-.5f*tilt,
            angle*.017453293f-.31f,ambient,near);
    }
    private void orbitRail(Canvas c,float radius,float width,float tilt,float yRot,float roll,float spin,
                           float ambient,boolean near){
        orbitCamera.orient(tilt,yRot,roll);
        for(int i=0;i<orbitFilaments.length;i++){orbitFilaments[i].rewind();orbitRibbon[i].rewind();}
        float sc=cos(spin),ss=sin(spin);
        int previousLane=-1,previousRibbon=-1;
        for(int i=0;i<ORBIT_STEPS;i++){
            int j=i+1;
            float x0=ORB_COS[i]*sc-ORB_SIN[i]*ss, y0=ORB_SIN[i]*sc+ORB_COS[i]*ss;
            float x1=ORB_COS[j]*sc-ORB_SIN[j]*ss, y1=ORB_SIN[j]*sc+ORB_COS[j]*ss;
            orbitCamera.project(x0*radius,y0*radius,0,orbitQuad,0);
            orbitCamera.project(x1*radius,y1*radius,0,orbitQuad,3);
            float z=(orbitQuad[2]+orbitQuad[5])*.5f;
            if((z>=0)!=near){previousLane=-1;previousRibbon=-1;continue;}
            int layer=Math.min(4,(int)(clamp((z+52f)/104f)*5));
            Path wire=orbitFilaments[layer];
            if(previousLane!=layer)wire.moveTo(orbitQuad[0],orbitQuad[1]);
            wire.lineTo(orbitQuad[3],orbitQuad[4]);previousLane=layer;
            // The bright arc travels along the same filament, never creating a second track.
            boolean lit=(i>=86||i<=25)||(i>=31&&i<=37);
            if(lit){
                Path ribbon=orbitRibbon[layer];
                if(previousRibbon!=layer)ribbon.moveTo(orbitQuad[0],orbitQuad[1]);
                ribbon.lineTo(orbitQuad[3],orbitQuad[4]);previousRibbon=layer;
            }else previousRibbon=-1;
        }
        for(int i=0;i<orbitFilaments.length;i++){
            float size=width*(.82f+i*.105f);
            int wire=near?90+i*23:39+i*13, light=near?149+i*21:55+i*15;
            stroke(shade(AMBER,wire,ambient),.53f+i*.075f);c.drawPath(orbitFilaments[i],paint);
            stroke(shade(ORANGE,near?22+i*6:12+i*3,ambient),size*(near?2.85f:1.94f));c.drawPath(orbitRibbon[i],paint);
            stroke(shade(ORANGE,near?49+i*11:22+i*9,ambient),size*2.05f);c.drawPath(orbitRibbon[i],paint);
            stroke(shade(0xffffb460,light,ambient),size);c.drawPath(orbitRibbon[i],paint);
            stroke(shade(0xffffdda3,near?75+i*23:28+i*14,ambient),Math.max(.45f,size*.32f));c.drawPath(orbitRibbon[i],paint);
        }
    }

    private void rays(Canvas c,float orientation,float power,float strength){
        int saved=c.save();
        c.rotate(-4+orientation);
        float[] degrees=RAY_ANGLES;
        for(int i=0;i<degrees.length;i++){
            int spoke=c.save();
            c.rotate(degrees[i]);
            fill(WHITE);paint.setShader(BEAM);paint.setAlpha(Math.round((i<4?156:95)*strength*(.75f+power)));
            float dx=i<4?98:83, spread=i<4?2.1f+power:1.25f;
            path.rewind();path.moveTo(2,-spread);path.lineTo(dx,-.18f);path.lineTo(dx,.18f);path.lineTo(2,spread);path.close();
            c.drawPath(path,paint);paint.setShader(null);
            c.restoreToCount(spoke);
        }
        c.restoreToCount(saved);
    }
    private static final float[] RAY_ANGLES={0,89,181,269,31,119,153,219,246,312,337};

    private void ticks(Canvas c,float rotation,float strength){
        int saved=c.save();c.rotate(rotation);
        for(int tier=0;tier<2;tier++){
            path.rewind();
            for(int i=0;i<TICKS;i++){
                if((i%11==0)!=(tier==1))continue;
                float r=(tier==1?81:83),max=tier==1?87:85;
                path.moveTo(UX[i]*r,UY[i]*r);path.lineTo(UX[i]*max,UY[i]*max);
            }
            stroke(shade(tier==1?GOLD:ORANGE,tier==1?159:100,strength),tier==1?1.1f:.7f);
            c.drawPath(path,paint);
        }
        c.restoreToCount(saved);
    }

    private void particleField(Canvas c,float degrees,float breath,float strength){
        for(int i=0;i<4;i++)pointCount[i]=0;
        float rad=degrees*.017453293f, ca=cos(rad),sa=sin(rad);
        for(int i=0;i<SPARKS;i++){
            int tier=PARTICLE_TIER[i],j=pointCount[tier];
            float f=1+(PULSE[i]-.48f)*.042f*breath;
            points[tier][j]=(ca*PX[i]-sa*PY[i])*f;
            points[tier][j+1]=(sa*PX[i]+ca*PY[i])*f;
            pointCount[tier]=j+2;
        }
        for(int i=0;i<4;i++){
            stroke(shade(PARTICLE_COLOR[i],PARTICLE_ALPHA[i],strength),PARTICLE_DOT[i]);
            c.drawPoints(points[i],0,pointCount[i],paint);
        }
    }
    private void lens(Canvas c,float globe,float strength){
        int s=c.save();c.scale(globe/58,globe/58);
        gradient(c,58,SHELL,strength);
        ring(c,56.4f,shade(ORANGE,112,strength),1.45f);
        ring(c,55.6f,shade(AMBER,78,strength),.58f);
        c.restoreToCount(s);
    }
    private void mesh(Canvas c,float yaw,float pitch,float roll,float size,float strength){
        OrbMesh.project(yaw,pitch,roll,size,x,y,z);
        for(Path stripe:tubes)stripe.rewind();
        facetVeils.rewind();
        for(int i=0;i<OrbMesh.TRIS.length;i+=3){
            if(i%21!=0)continue;
            int a=OrbMesh.TRIS[i],b=OrbMesh.TRIS[i+1],d=OrbMesh.TRIS[i+2];
            if(z[a]+z[b]+z[d]<.95f)continue;
            facetVeils.moveTo(x[a],y[a]);facetVeils.lineTo(x[b],y[b]);facetVeils.lineTo(x[d],y[d]);facetVeils.close();
        }
        fill(shade(ORANGE,40,strength));c.drawPath(facetVeils,paint);
        for(int i=0;i<OrbMesh.LINE.length;i+=2){
            int a=OrbMesh.LINE[i],b=OrbMesh.LINE[i+1];
            float depth=(z[a]+z[b])*.5f;
            int tier=Math.min(TIERS-1,Math.max(0,(int)((depth+1)*3.5f)));
            Path line=tubes[tier];line.moveTo(x[a],y[a]);line.lineTo(x[b],y[b]);
        }
        for(int i=0;i<TIERS;i++){
            stroke(shade(MESH_COLORS[i],MESH_ALPHAS[i],strength),MESH_WIDTH[i]);c.drawPath(tubes[i],paint);
        }
        for(int i=3;i<OrbMesh.VERTICES;i+=5){
            if(z[i]<-.15f)continue;
            float r=i%10==3?1.25f:.78f;
            fill(shade(i%10==3?GOLD:AMBER,128+(int)(92*clamp(z[i])),strength));
            c.drawCircle(x[i],y[i],r,paint);
        }
    }
    private void hearth(Canvas c,float phase,float power,float strength,boolean reduced){
        gradient(c,48,PLASMA,strength);
        float pulse=reduced?0:sin(phase*3.7f)*.035f;
        int s=c.save();
        c.scale(.89f+power*.21f+pulse,.89f+power*.21f+pulse);
        gradient(c,22,NUCLEUS,Math.min(1,strength+.15f));
        float flares=reduced?0:sin(phase*1.9f)*.9f;
        path.rewind();path.moveTo(-34,.5f);path.lineTo(-9,-1.2f-flares);path.lineTo(35,.35f);
        path.lineTo(9,1.7f+flares);path.close();
        fill(shade(WHITE,182,strength));c.drawPath(path,paint);
        path.rewind();path.moveTo(-1.5f,-24);path.lineTo(.3f,-5);path.lineTo(1.4f,25);path.lineTo(-.4f,4.5f);path.close();
        fill(shade(GOLD,160,strength));c.drawPath(path,paint);
        // Orange filaments breaking away from the hot nucleus.
        for(int i=0;i<7;i++){
            float a=i*TWO_PI/7+phase*.047f;
            float r=14+i%3*2.7f;
            stroke(shade(i%3==0?WHITE:i%3==1?GOLD:ORANGE,138,strength),.65f);
            path.rewind();path.moveTo(cos(a)*7,sin(a)*7);
            path.lineTo(cos(a+.09f)*r,sin(a+.09f)*r);
            path.lineTo(cos(a-.13f)*(r+7),sin(a-.13f)*(r+7));
            c.drawPath(path,paint);
            fill(shade(GOLD,196,strength));c.drawCircle(cos(a-.13f)*(r+7),sin(a-.13f)*(r+7),.83f,paint);
        }
        fill(shade(WHITE,254,strength));c.drawCircle(0,0,2.7f+power*1.3f,paint);
        c.restoreToCount(s);
    }
    private void orbits(Canvas c,float angle,Mode mode,float signal,float strength){
        float mainAngle=angle-47;
        arc(c,73,mainAngle,110,shade(DARK,210,strength),7.1f);
        arc(c,73,mainAngle+5,38,shade(mode.ring,252,strength),4.2f);
        arc(c,73,mainAngle+48,18,shade(AMBER,255,strength),4.2f);
        arc(c,73,mainAngle+72,34,shade(ORANGE,231,strength),4.2f);
        arc(c,75.4f,mainAngle+8,30,shade(WHITE,141,strength),.8f);
        arc(c,75.4f,mainAngle+49,15,shade(GOLD,173,strength),.8f);
        arc(c,74,mainAngle+164,30,shade(ORANGE,161,strength),2.75f);
        arc(c,73,mainAngle+203,27+9*signal,shade(mode.ring,186,strength),2.55f);
        arc(c,73,mainAngle+235,14,shade(AMBER,176,strength),1.8f);
        arc(c,68,-angle*.70f+107,30,shade(GOLD,177,strength),1.4f);
        arc(c,68,-angle*.70f+288,17,shade(AMBER,148,strength),1.25f);
        arc(c,94,-angle*.24f+201,61,shade(ORANGE,75,strength),.55f);
        arc(c,94,-angle*.24f+18,23,shade(AMBER,105,strength),.72f);
    }

    private void arc(Canvas c,float r,float start,float span,int color,float width){
        stroke(color,width);bounds.set(-r,-r,r,r);c.drawArc(bounds,start,span,false,paint);
    }
    private void ring(Canvas c,float radius,int color,float width){stroke(color,width);c.drawCircle(0,0,radius,paint);}
    private void gradient(Canvas c,float radius,Shader shader,float opacity){
        fill(WHITE);paint.setShader(shader);paint.setAlpha(Math.round(255*clamp(opacity)));
        c.drawCircle(0,0,radius,paint);paint.setShader(null);
    }
    private static RadialGradient radial(float x,float y,float r,int[] colors,float[] stops){
        return new RadialGradient(x,y,r,colors,stops,Shader.TileMode.CLAMP);
    }
    private void fill(int color){paint.setColor(color);paint.setStyle(Paint.Style.FILL);}
    private void stroke(int color,float width){
        paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(width);
        paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
    }
    private static int shade(int color,int alpha,float strength){
        return (color&0x00ffffff)|(Math.round(alpha*clamp(strength))<<24);
    }
    private static float clamp(float x){return Math.max(0,Math.min(1,x));}
    private static float sin(float t){return (float)Math.sin(t);}
    private static float cos(float t){return (float)Math.cos(t);}
}
