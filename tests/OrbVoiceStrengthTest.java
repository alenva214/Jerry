package com.jerry.pet;
final class OrbVoiceStrengthTest {
    static void require(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        OrbVoiceMotion m=new OrbVoiceMotion();
        m.step(.025f,.85f,250,true,false);
        float normal=m.size(), accent=m.accents();
        m.setStrength(100);
        require(m.size()>normal&&m.accents()>accent&&m.tilt()>0);
        m.setStrength(-10);
        require(m.size()==1&&m.energy()==0&&m.accents()==0&&m.tilt()==0);
        m.setStrength(999);
        m.step(.025f,.85f,250,false,false);
        require(m.size()<normal&&m.tilt()==0);
        m.step(.025f,1,250,true,true);
        require(m.size()==1&&m.energy()==0);
        for(int i=0;i<12;i++)m.step(.1f,1,380,true,false);
        require(m.size()>1.14f&&m.size()<1.17f&&m.accents()<=1);
        m.step(Float.NaN,Float.NaN,Float.NaN,false,false);
        for(int i=0;i<24;i++)m.step(.06f,0,0,true,false);
        require(m.size()<1.001f&&m.accents()<.001f);
        System.out.println("Orb voice strength passed");
    }
}

