package com.jerry.pet;

final class EmoEntranceTest {
    private static void check(boolean x){if(!x)throw new AssertionError();}
    public static void main(String[] args){
        check(EmoEntrance.pause(.32f,false)&&!EmoEntrance.pause(.58f,false));
        check(EmoEntrance.pause(.11f,true)&&!EmoEntrance.pause(.40f,true));
        check(EmoEntrance.position(.32f,false,.35f)==EmoEntrance.position(.40f,false,.35f));
        check(EmoEntrance.position(.21f,true,.35f)==0);
        for(boolean out:new boolean[]{false,true}){
            float previous=0;
            for(int i=0;i<=100;i++){
                float pos=EmoEntrance.position(i/100f,out,.38f);
                check(pos>=previous&&pos<=1);
                previous=pos;
            }
            check(previous==1);
        }
        System.out.println("EMO walk: pause and look-back with monotonic motion and exact endpoints");
    }
}
