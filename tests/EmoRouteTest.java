package com.jerry.pet;
final class EmoRouteTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError("EMO route");}
    public static void main(String[] args){
        EmoRoute diagonal=new EmoRoute(22,30,260,490,10,20,300,600,75);
        check(diagonal.x(0)==22&&diagonal.y(0)==30&&diagonal.x(1)==260&&diagonal.y(1)==490);
        check(diagonal.x(.5f)!=141&&diagonal.y(.5f)!=260);
        EmoRoute horizontal=new EmoRoute(22,100,260,100,10,20,300,600,75);
        check(horizontal.y(.5f)>100&&horizontal.y(1)==100);
        EmoRoute vertical=new EmoRoute(100,30,100,490,10,20,300,600,75);
        check(vertical.x(.5f)<100&&vertical.x(1)==100);
        for(float p=0;p<=1;p+=.01f)
            check(diagonal.x(p)>=10&&diagonal.x(p)<=300&&diagonal.y(p)>=20&&diagonal.y(p)<=600);
        EmoRoute edge=new EmoRoute(-80,500,200,100,10,20,300,600,-75);
        check(edge.x(0)==-80&&edge.y(0)==500&&edge.x(1)==200&&edge.y(1)==100);
        System.out.println("EMO route: both axes, curved horizontal/vertical requests, screen bounds and exact landing");
    }
}
