package com.jerry.pet;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class AudioClipTest {
    static byte[] wav(int rate, int channels, int bits) {
        ByteBuffer a=ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN);
        a.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(40)
          .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16)
          .putShort((short)1).putShort((short)channels).putInt(rate)
          .putInt(rate*channels*bits/8).putShort((short)(channels*bits/8)).putShort((short)bits)
          .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(4).putInt(0);
        return a.array();
    }
    static void reject(byte[] value) throws Exception {
        try { AudioClip.read(new ByteArrayInputStream(value)); }
        catch (IOException expected) { return; }
        throw new AssertionError("Accepted invalid input");
    }
    public static void main(String[] args) throws Exception {
        byte[] valid=wav(16000,1,16);
        if (!Arrays.equals(valid,AudioClip.read(new ByteArrayInputStream(valid)))) throw new AssertionError("Changed PCM");
        reject(wav(44100,1,16));
        reject(wav(16000,2,16));
        reject(wav(16000,1,8));
        reject(Arrays.copyOf(valid,44));
        reject(new byte[8*1024*1024+1]);
        byte[] overflow=valid.clone(); Arrays.fill(overflow,40,44,(byte)-1);
        reject(overflow);
        System.out.println("AudioClip: 7 cases passed");
    }
}
