package com.jerry.pet;
final class SpeechPulseTest {
    public static void main(String[] args){
        SpeechPulse low=new SpeechPulse(),high=new SpeechPulse();
        float quiet=1,loud=1;
        for(int i=0;i<30;i++){
            quiet=low.step(.016f,.8f,90,false);
            loud=high.step(.016f,.8f,270,false);
        }
        if(quiet<1.059f||loud<=quiet||loud>1.101f)throw new AssertionError("bounded, pitch-responsive pulse");
        float prev=loud;
        for(int i=0;i<120;i++)prev=high.step(.016f,0,0,false);
        if(Math.abs(1-prev)>.00001||low.step(.016f,1,245,true)!=1)throw new AssertionError("rest and reduced motion");
        LipTrack lip=new LipTrack();lip.begin("t","hello");
        int rate=16000;lip.format("t",rate,2,1);
        byte[] pcm=new byte[rate*2/5];
        for(int i=0;i<pcm.length/2;i++){
            short v=(short)(Math.sin(i*2*Math.PI*205/rate)*9500);
            pcm[2*i]=(byte)v;pcm[2*i+1]=(byte)(v>>8);
        }
        lip.append("t",pcm);lip.started("t",1000);
        LipTrack.Frame sampled=lip.at(1080);
        if(!sampled.measured)throw new AssertionError("actual playback PCM provenance");
        float measured=sampled.pitchHz;
        if(measured<195||measured>215)throw new AssertionError("PCM pitch "+measured);
        System.out.println("Speech pulse: bounded scale, real PCM pitch, decay, and reduced-motion override");
    }
}
