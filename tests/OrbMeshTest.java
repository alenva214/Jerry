package com.jerry.pet;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class OrbMeshTest {
    public static void main(String[] args){
        if(OrbMesh.VERTICES-OrbMesh.EDGES+OrbMesh.FACES!=2)throw new AssertionError("Euler topology");
        Map<Integer,Integer> incidence=new HashMap<>();
        for(int i=0;i<OrbMesh.TRIS.length;i+=3){
            int a=OrbMesh.TRIS[i],b=OrbMesh.TRIS[i+1],c=OrbMesh.TRIS[i+2];
            if(a==b||b==c||a==c)throw new AssertionError("degenerate triangle");
            for(int k:new int[]{key(a,b),key(b,c),key(c,a)})incidence.put(k,1+incidence.getOrDefault(k,0));
        }
        Set<Integer> edges=new HashSet<>();
        for(int i=0;i<OrbMesh.LINE.length;i+=2){
            int e=key(OrbMesh.LINE[i],OrbMesh.LINE[i+1]);
            if(!edges.add(e)||incidence.getOrDefault(e,0)!=2)throw new AssertionError("non-manifold edge");
        }
        if(edges.size()!=OrbMesh.EDGES||incidence.size()!=OrbMesh.EDGES)throw new AssertionError("edge count");
        float[] x=new float[OrbMesh.VERTICES],y=x.clone(),z=x.clone();
        float[] still=x.clone(),again=x.clone();
        OrbMesh.project(-.59f,.37f,.16f,OrbMesh.VIEW_RADIUS,still,y,z);
        OrbMesh.project(-.59f,.37f,.16f,OrbMesh.VIEW_RADIUS,again,y,z);
        if(!java.util.Arrays.equals(still,again))throw new AssertionError("static frame not repeatable");
        boolean moved=false;
        for(int frame=0;frame<75;frame++){
            float r=58.5f+.9f*(float)Math.sin(frame*.41);
            OrbMesh.project(frame*.13f,.37f,frame*.009f,r,x,y,z);
            int front=0,back=0;
            for(int i=0;i<x.length;i++){
                if(!Float.isFinite(x[i])||!Float.isFinite(y[i])||!Float.isFinite(z[i]))throw new AssertionError("invalid projection");
                if(Math.hypot(x[i],y[i])>r*OrbMesh.NEAREST_MAGNIFICATION+.02)throw new AssertionError("out of mesh bounds");
                if(z[i]>.05)front++;
                if(z[i]<-.05)back++;
                if(Math.abs(x[i]-still[i])>.2)moved=true;
            }
            if(front<70||back<70)throw new AssertionError("missing hemisphere");
        }
        if(!moved)throw new AssertionError("sphere doesn't rotate");
        System.out.println("OrbMesh: watertight icosphere, bounded spinning projection, deterministic reduced-motion pose");
    }
    private static int key(int a,int b){return (Math.min(a,b)<<16)|Math.max(a,b);}
}
