package com.jerry.pet;

/** Perspective geometry for real tilted orbital rails, independent of Android drawing APIs. */
final class OrbDepth {
    static final float FOCAL=235f;
    static final class Camera {
        float sx,cx,sy,cy,sz,cz;
        void orient(float tilt,float yaw,float roll){
            sx=sin(tilt);cx=cos(tilt);sy=sin(yaw);cy=cos(yaw);sz=sin(roll);cz=cos(roll);
        }
        void project(float x,float y,float lift,float[] out,int i){
            float yp=y*cx-lift*sx, zp=y*sx+lift*cx;
            float xq=x*cy+zp*sy, zq=zp*cy-x*sy;
            float scale=FOCAL/(FOCAL-zq);
            out[i]=(xq*cz-yp*sz)*scale;
            out[i+1]=(xq*sz+yp*cz)*scale;
            out[i+2]=zq;
        }
    }
    static float sin(float a){return (float)Math.sin(a);}
    static float cos(float a){return (float)Math.cos(a);}
    private OrbDepth(){}
}
