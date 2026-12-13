package com.jerry.pet;
import java.io.ByteArrayInputStream;
import java.nio.*;
import java.util.Arrays;
public final class GemmaInputTest {
    public static void main(String[] args)throws Exception{
        byte[] wav=GemmaInput.wav(new float[]{-2f,-.5f,0,.5f,2f,0},5,0);
        ByteBuffer b=ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        if(wav.length!=54||b.getInt(4)!=46||b.getInt(24)!=16000||b.getInt(40)!=10||
            b.getShort(44)!=-32768||b.getShort(46)!=-16384||b.getShort(48)!=0||
            b.getShort(50)!=16384||b.getShort(52)!=32767)throw new AssertionError("PCM WAV");
        if(!Arrays.equals(wav,AudioClip.read(new ByteArrayInputStream(wav))))throw new AssertionError("WAV parsing");
        ByteBuffer padded=ByteBuffer.wrap(GemmaInput.wav(new float[]{.5f},1,2)).order(ByteOrder.LITTLE_ENDIAN);
        if(padded.getInt(40)!=6||padded.getShort(44)!=0||padded.getShort(46)!=0||padded.getShort(48)!=16384)
            throw new AssertionError("Leading silence");
        equal("Open YouTube.",GemmaInput.transcript("Open YouTube."));
        equal("Set a timer.",GemmaInput.transcript("TRANSCRIPT: Set a timer."));
        equal("Describe this screenshot",GemmaInput.transcript("TRANSCRIPT: Describe this screenshot"));
        equal("നമസ്കാരം",GemmaInput.transcript("TRANSCRIPT: നമസ്കാരം"));
        for(String invalid:new String[]{"NO_SPEECH","TRANSCRIPT: NO_SPEECH","Sure! TRANSCRIPT: Open settings",
                "TRANSCRIPT: Open settings\nExplanation: …","TRANSCRIPT: [no speech]","TRANSCRIPT: <think>hi","TRANSCRIPT: ..."})
            equal("",GemmaInput.transcript(invalid));
        System.out.println("Gemma input: WAV encoding, valid transcripts, no-speech and malformed replies");
    }
    private static void equal(String expected,String actual){if(!expected.equals(actual))throw new AssertionError(actual);}
}
