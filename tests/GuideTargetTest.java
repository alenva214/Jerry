package com.jerry.pet;

final class GuideTargetTest {
    public static void main(String[] args){
        if(!"Bluetooth".equals(GuideTarget.request("Please guide me to Bluetooth?"))||
           !"Downloads".equals(GuideTarget.request("Help me find Downloads"))||
           !"".equals(GuideTarget.request("guide me"))||GuideTarget.request("Open Bluetooth")!=null)
            throw new AssertionError("Scoped command");
        GuideTarget t=GuideTarget.parse("TARGET 440 500 500 700 | Bluetooth | Open Bluetooth");
        if(t==null||t.pixelX(1080)!=648||t.pixelY(2400)!=1128)throw new AssertionError("Portrait mapping");
        if(t.pixelX(2400)!=1440||t.pixelY(1080)!=507)throw new AssertionError("Landscape mapping");
        for(String input:new String[]{"NONE","TARGET 440 500 400 700 | Back | Open it",
                "TARGET 10 500 901 700 | Massive | Open it","TARGET 440 500 500 1700 | Back | Open it",
                "TARGET 440 500 500 700 | Back | Open it\ntap at 22 33","TARGET 440 500 500 700 |   | skip"})
            if(GuideTarget.parse(input)!=null)throw new AssertionError("Invalid output accepted: "+input);
        if(!GuideTarget.matchingAspect(576,1280,1080,2400)||
           !GuideTarget.matchingAspect(1280,576,2400,1080)||
           GuideTarget.matchingAspect(540,1280,1080,2400)||
           GuideTarget.matchingAspect(576,1280,2400,1080))throw new AssertionError("Aspect validation");
        if(!GuideTarget.stillFresh(2000,42000)||GuideTarget.stillFresh(2000,42001)||
           GuideTarget.stillFresh(2000,1999))throw new AssertionError("Staleness validation");
        System.out.println("Screen guide: scoped commands, strict boxes, portrait/landscape mapping, stale-frame rejection");
    }
}
