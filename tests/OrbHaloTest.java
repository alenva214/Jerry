package com.jerry.pet;
final class OrbHaloTest {
    public static void main(String[] args){
        float resting=OrbHalo.radius(65,0,0,.5f,false);
        float speaking=OrbHalo.radius(65,1,1,.5f,false);
        require(resting==65&&speaking>78&&speaking<OrbHalo.SAFE_LIMIT);
        require(OrbHalo.radius(65,1,1,.5f,true)==resting);
        require(OrbHalo.radius(32,1,1,1,false)==32);
        require(OrbHalo.radius(65,Float.NaN,Float.NaN,.5f,false)==resting);
        for(int r=0;r<=100;r++)for(int i=0;i<=100;i++){
            float v=OrbHalo.radius(r,i*.01f,i*.01f,(100-i)*.01f,false);
            require(Float.isFinite(v)&&v<=97&&v>=Math.min(90,r));
        }
        System.out.println("Jarvis spark halo: wider speech motion, protected inner sphere, bounded radius and reduced motion");
    }
    private static void require(boolean condition){if(!condition)throw new AssertionError();}
}
