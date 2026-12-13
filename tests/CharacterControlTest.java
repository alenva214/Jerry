package com.jerry.pet;

import java.util.List;
import java.util.Arrays;
import static com.jerry.pet.LipTrack.Shape.*;

final class CharacterControlTest {
    static void check(boolean pass,String label){if(!pass)throw new AssertionError(label);}
    public static void main(String[] args){
        LipTrack l=new LipTrack();
        l.begin("current","moo eat");
        check(l.at(1001).shape==REST,"no animation before playback");
        l.format("current",16000,2,1);
        byte[] pcm=new byte[640*4];
        for(int i=640;i<pcm.length;i+=2){pcm[i]=0;pcm[i+1]=20;}
        l.append("other",pcm);
        l.append("current",Arrays.copyOfRange(pcm,0,643));
        l.append("current",Arrays.copyOfRange(pcm,643,pcm.length));
        l.started("current",1000);
        check(l.at(1005).shape==REST,"silent sound bucket has a resting jaw");
        l.range("current",1,3,400,1025);
        check(l.at(1032).shape==ROUND&&l.at(1032).energy>.2,"playback range and actual audio bucket");
        l.range("other",4,5,500,1030);
        check(l.at(1035).shape==ROUND,"stale range does not affect current utterance");
        check(LipTrack.shape("photo",0)==CLOSED&&LipTrack.shape("fine",0)==TEETH&&LipTrack.shape("this",0)==TONGUE,"distinct mouth shapes");
        l.begin("next","hello");check(l.at(1100).shape==REST,"new reply clears previous audio");
        MoveTarget mid=MoveTarget.at(451,724,0,28,1080,2160,160,160);
        check(mid.actualFootX==451&&mid.actualFootY==724,"exact foot anchor for safe tap");
        MoveTarget edge=MoveTarget.at(0,2149,0,28,1080,2160,160,160);
        check(edge.left==0&&edge.top==2000,"no partial off-screen character");
        check(MoveTarget.duration(0,0,3)>=300&&MoveTarget.duration(3000,3000,1)<=1200,"bounded motion times");
        List<AppMatch.Entry> apps=List.of(new AppMatch.Entry("WhatsApp","com.whatsapp"),new AppMatch.Entry("WhatsApp Business","com.whatsapp.w4b"),new AppMatch.Entry("YouTube Music","com.google.android.apps.youtube.music"),new AppMatch.Entry("YouTube","com.google.android.youtube"));
        check(AppMatch.find("whats up",apps).entry.pkg.equals("com.whatsapp"),"supported ASR alias");
        check(AppMatch.find("youtube",apps).entry.pkg.equals("com.google.android.youtube"),"exact match beats partial");
        check(AppMatch.find("WhatsApp Business",apps).entry.pkg.equals("com.whatsapp.w4b"),"no switch to another app");
        check(AppMatch.find("w",apps).kind==AppMatch.Kind.MISSING,"ignore weak queries");
        List<AppMatch.Entry> work=List.of(new AppMatch.Entry("Work Notes","one"),new AppMatch.Entry("Work Calendar","two"),new AppMatch.Entry("Work Notes","one"));
        check(AppMatch.find("work",work).kind==AppMatch.Kind.AMBIGUOUS,"don't pick ambiguous package");
        check(AppMatch.find("work notes",work).kind==AppMatch.Kind.FOUND,"duplicate activities do not trigger ambiguity");
        System.out.println("Character controls: playback-anchored mouth shapes, pixel landing, and safe app matching passed");
    }
}
