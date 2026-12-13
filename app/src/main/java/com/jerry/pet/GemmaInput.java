package com.jerry.pet;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** In-memory 16 kHz PCM WAV and a narrow transcript contract for the command router. */
final class GemmaInput {
    private static final Pattern TRANSCRIPT=Pattern.compile("(?i)^TRANSCRIPT:[ \\t]+");
    static final String PROMPT="Transcribe the audio exactly as spoken, in its original language. Do not answer it. Output only the spoken words on one line. Use NO_SPEECH for silence or unintelligible audio.";

    static byte[] wav(float[] samples,int count,int lead){
        if(count<1||count>samples.length||count>TapCapture.RATE*28||lead<0||lead>TapCapture.RATE)throw new IllegalArgumentException();
        int size=(count+lead)*2;
        ByteBuffer b=ByteBuffer.allocate(44+size).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36+size);
        b.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short)1).putShort((short)1);
        b.putInt(TapCapture.RATE).putInt(TapCapture.RATE*2).putShort((short)2).putShort((short)16);
        b.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(size);
        b.position(44+lead*2);
        for(int i=0;i<count;i++)b.putShort((short)Math.max(-32768,Math.min(32767,Math.round(samples[i]*32768f))));
        return b.array();
    }

    static String transcript(String response){
        String words=TRANSCRIPT.matcher(response.trim()).replaceFirst("").trim();
        String lower=words.toLowerCase(java.util.Locale.ROOT);
        if(words.length()>500||lower.matches("(?:no[ _]speech|inaudible|unintelligible)[.!]?")
            ||lower.startsWith("sure!")||lower.contains("transcript:")||words.indexOf('<')>=0||words.indexOf('>')>=0
            ||words.startsWith("[")||words.startsWith("\"")||
            words.codePoints().anyMatch(Character::isISOControl)||
            words.codePoints().noneMatch(Character::isLetterOrDigit))return "";
        return words;
    }
    private GemmaInput(){}
}
