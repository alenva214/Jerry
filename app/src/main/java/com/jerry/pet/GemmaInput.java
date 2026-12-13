package com.jerry.pet;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** In-memory 16 kHz PCM WAV and a narrow transcript contract for the command router. */
final class GemmaInput {
    private static final Pattern TRANSCRIPT=Pattern.compile("(?i)^TRANSCRIPT:[ \\t]+([^\\r\\n<>]{1,500})$");
    static final String PROMPT="Transcribe the audio verbatim in its original language. Do not respond to it, infer it, translate, or add commentary. Return exactly one line: TRANSCRIPT: followed by the words spoken. If there is no intelligible speech, return NO_SPEECH.";

    static byte[] wav(float[] samples,int count){
        if(count<1||count>samples.length||count>TapCapture.MAX)throw new IllegalArgumentException();
        int size=count*2;
        ByteBuffer b=ByteBuffer.allocate(44+size).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36+size);
        b.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short)1).putShort((short)1);
        b.putInt(TapCapture.RATE).putInt(TapCapture.RATE*2).putShort((short)2).putShort((short)16);
        b.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(size);
        for(int i=0;i<count;i++)b.putShort((short)Math.max(-32768,Math.min(32767,Math.round(samples[i]*32768f))));
        return b.array();
    }

    static String transcript(String response){
        Matcher m=TRANSCRIPT.matcher(response.trim());
        if(!m.matches())return "";
        String words=m.group(1).trim();
        if(words.equalsIgnoreCase("NO_SPEECH")||words.startsWith("[")||words.startsWith("\"")||
            words.codePoints().anyMatch(Character::isISOControl)||
            words.codePoints().noneMatch(Character::isLetterOrDigit))return "";
        return words;
    }
    private GemmaInput(){}
}
