package com.jerry.pet;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
final class RawChatWavTest {
    public static void main(String[] args)throws Exception{
        short[] sample={(short)-32768,-177,0,177,32767,31415};
        ByteArrayOutputStream encoded=new ByteArrayOutputStream();
        RawChatWav.write(encoded,sample,5,48000);
        byte[] bytes=encoded.toByteArray();
        String header=new String(bytes,0,12,StandardCharsets.US_ASCII);
        ByteBuffer pcm=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if(!header.startsWith("RIFF")||!header.endsWith("WAVE")||bytes.length!=54||
            pcm.getInt(24)!=48000||pcm.getInt(40)!=10)throw new AssertionError("Wave format");
        for(int i=0;i<5;i++)if(pcm.getShort(44+i*2)!=sample[i])throw new AssertionError("Raw sample changed");
        try{RawChatWav.write(new ByteArrayOutputStream(),sample,7,48000);throw new AssertionError("Count accepted");}
        catch(IllegalArgumentException expected){}
        System.out.println("Original voice WAV: exact signed PCM, correct native sample rate and bounds");
    }
}
