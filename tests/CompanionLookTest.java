package com.jerry.pet;
final class CompanionLookTest {
    public static void main(String[] args){
        for(String value:new String[]{null,"","old","friday"})
            if(CompanionLook.parse(value)!=CompanionLook.FRIDAY)throw new AssertionError("upgrade default");
        if(CompanionLook.parse("jarvis")!=CompanionLook.JARVIS)throw new AssertionError("Jarvis preference");
        if(!"assistant-chats.db".equals(CompanionLook.FRIDAY.storageName("assistant-chats.db"))
                ||CompanionLook.JARVIS.storageName("assistant-chats.db").equals(CompanionLook.FRIDAY.storageName("assistant-chats.db"))
                ||CompanionLook.JARVIS.storageName("pet").equals(CompanionLook.FRIDAY.storageName("pet")))
            throw new AssertionError("profile storage must be distinct and preserve Friday");
        OrbVoiceMotion measured=new OrbVoiceMotion(), fallback=new OrbVoiceMotion(), low=new OrbVoiceMotion();
        for(int i=0;i<25;i++){
            measured.step(.016f,1f,275f,true,false);
            low.step(.016f,1f,100f,true,false);
            fallback.step(.016f,1f,275f,false,false);
        }
        if(measured.size()<1.07f||measured.size()>1.17f||fallback.size()>=1.07f
            ||measured.tilt()<=0||low.tilt()>=0||fallback.tilt()!=0)throw new AssertionError("energy/pitch");
        for(int i=0;i<90;i++)measured.step(.016f,0,0,true,false);
        if(measured.size()>1.001f||measured.accents()>.001f)throw new AssertionError("quiet decay");
        low.step(.016f,1,250,true,true);
        if(low.size()!=1||low.accents()!=0||low.tilt()!=0)throw new AssertionError("reduce motion");
        measured.step(.016f,Float.NaN,Float.NaN,true,false);
        if(!Float.isFinite(measured.size()))throw new AssertionError("bounded samples");
        System.out.println("Friday/Jarvis appearance, upgrade default, playback motion, and quiet decay passed");
    }
}
