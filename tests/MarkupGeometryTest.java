package com.jerry.pet;

public final class MarkupGeometryTest {
    public static void main(String[] args){
        MarkupGeometry portrait=MarkupGeometry.fit(240,240,600,1200);
        check(portrait.x==60&&portrait.y==0&&portrait.width==120&&portrait.height==240,"portrait center");
        check(!portrait.contains(59,120)&&portrait.contains(60,120),"reject taps outside actual photo");
        check(portrait.nx(120)==.5f&&portrait.ny(120)==.5f,"touch center");
        MarkupGeometry landscape=MarkupGeometry.fit(300,200,1200,400);
        check(landscape.y==50&&landscape.height==100,"landscape center");
        check(landscape.ny(10)==0&&landscape.ny(220)==1,"clip brush at bounds");
        check(MarkupGeometry.fit(0,200,10,10)==null,"invalid layout");
        System.out.println("Screenshot markup geometry passed");
    }
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
