package com.jerry.pet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Unit icosphere and allocation-free perspective. Only geometry; safe to test on the JVM. */
final class OrbMesh {
    static final int VERTICES=162,EDGES=480,FACES=320;
    static final float VIEW_RADIUS=56f, NEAREST_MAGNIFICATION=1.15f;
    private static final float[][] POINT;
    static final int[] TRIS=new int[FACES*3];
    static final int[] LINE=new int[EDGES*2];

    static {
        float g=(1+(float)Math.sqrt(5))/2;
        float[][] seed={{-1,g,0},{1,g,0},{-1,-g,0},{1,-g,0},{0,-1,g},{0,1,g},
            {0,-1,-g},{0,1,-g},{g,0,-1},{g,0,1},{-g,0,-1},{-g,0,1}};
        int[] ico={0,11,5,0,5,1,0,1,7,0,7,10,0,10,11,1,5,9,5,11,4,11,10,2,10,7,6,7,1,8,
            3,9,4,3,4,2,3,2,6,3,6,8,3,8,9,4,9,5,2,4,11,6,2,10,8,6,7,9,8,1};
        List<float[]> pool=new ArrayList<>();
        for(float[] v:seed)pool.add(unit(v[0],v[1],v[2]));
        int[] triangles=ico;
        for(int pass=0;pass<2;pass++){
            Map<Integer,Integer> mids=new HashMap<>();
            int[] out=new int[triangles.length*4];int j=0;
            for(int i=0;i<triangles.length;i+=3){
                int a=triangles[i],b=triangles[i+1],c=triangles[i+2];
                int ab=mid(pool,mids,a,b),bc=mid(pool,mids,b,c),ca=mid(pool,mids,c,a);
                out[j++]=a;out[j++]=ab;out[j++]=ca;
                out[j++]=b;out[j++]=bc;out[j++]=ab;
                out[j++]=c;out[j++]=ca;out[j++]=bc;
                out[j++]=ab;out[j++]=bc;out[j++]=ca;
            }
            triangles=out;
        }
        System.arraycopy(triangles,0,TRIS,0,TRIS.length);
        POINT=pool.toArray(new float[0][]);
        Set<Integer> edges=new LinkedHashSet<>();
        for(int i=0;i<TRIS.length;i+=3){
            edges.add(key(TRIS[i],TRIS[i+1]));edges.add(key(TRIS[i+1],TRIS[i+2]));edges.add(key(TRIS[i+2],TRIS[i]));
        }
        int i=0;
        for(int edge:edges){LINE[i++]=edge>>>16;LINE[i++]=edge&65535;}
    }

    static void project(float yaw,float pitch,float roll,float radius,float[] x,float[] y,float[] z){
        float sy=(float)Math.sin(yaw),cy=(float)Math.cos(yaw);
        float sp=(float)Math.sin(pitch),cp=(float)Math.cos(pitch);
        float sr=(float)Math.sin(roll),cr=(float)Math.cos(roll);
        for(int i=0;i<VERTICES;i++){
            float[] v=POINT[i];
            float dx=cy*v[0]+sy*v[2],dz=cy*v[2]-sy*v[0];
            float dy=cp*v[1]-sp*dz,depth=sp*v[1]+cp*dz;
            float projection=radius*(1+(.15f*depth));
            x[i]=(cr*dx-sr*dy)*projection;
            y[i]=(sr*dx+cr*dy)*projection;
            z[i]=depth;
        }
    }

    private static int mid(List<float[]> pool,Map<Integer,Integer> cache,int a,int b){
        int edge=key(a,b);Integer old=cache.get(edge);if(old!=null)return old;
        float[] x=pool.get(a),y=pool.get(b);int i=pool.size();
        pool.add(unit(x[0]+y[0],x[1]+y[1],x[2]+y[2]));cache.put(edge,i);return i;
    }
    private static int key(int a,int b){return (Math.min(a,b)<<16)|Math.max(a,b);}
    private static float[] unit(float x,float y,float z){
        float inv=1f/(float)Math.sqrt(x*x+y*y+z*z);
        return new float[]{x*inv,y*inv,z*inv};
    }
    private OrbMesh(){}
}
