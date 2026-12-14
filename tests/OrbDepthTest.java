package com.jerry.pet;
final class OrbDepthTest {
 public static void main(String[] args){
    OrbDepth.Camera c=new OrbDepth.Camera();
    float[] p=new float[6];c.orient(0,0,0);
    c.project(45,22,24,p,0);c.project(45,22,-24,p,3);
    if(!(p[0]>45&&p[3]<45&&p[2]>p[5]))throw new AssertionError("no perspective");
    for(int frame=0;frame<240;frame++){
        float t=frame*.05f;
        for(int track=0;track<3;track++){
            c.orient(.93f*OrbDepth.cos(t+track),.6f*OrbDepth.sin(t+track),.2f*OrbDepth.cos(t));
            int near=0,far=0;
            for(int i=0;i<88;i++){
                float a=i*6.2831853f/88f;
                c.project(86f*OrbDepth.cos(a),86f*OrbDepth.sin(a),2.2f,p,0);
                if(p[2]>0)near++;else far++;
                if(!Float.isFinite(p[0])||!Float.isFinite(p[1])||Math.hypot(p[0],p[1])>97)
                    throw new AssertionError("projection outside preview");
            }
            if(near==0||far==0)throw new AssertionError("orbit behind/in front separation");
        }
    }
    System.out.println("OrbDepth: real perspective scale, projected near/far rails, bounded over 240 frames");
 }
}
