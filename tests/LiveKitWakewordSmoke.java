package com.jerry.pet;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.nio.file.Files;
import java.nio.file.Path;

/** Host JVM test of the same Java implementation used by the Android microphone service. */
public final class LiveKitWakewordSmoke {
    public static void main(String[] args) throws Exception {
        if (args.length < 3) throw new IllegalArgumentException("model.onnx positive.wav negative.wav [...]");
        byte[] model = Files.readAllBytes(Path.of(args[0]));
        for (int i=1; i<args.length; i++) {
            try (LiveKitWakeword detector = new LiveKitWakeword(model);
                 AudioInputStream in = AudioSystem.getAudioInputStream(Path.of(args[i]).toFile())) {
                if (in.getFormat().getSampleRate()!=16000 || in.getFormat().getChannels()!=1 ||
                    in.getFormat().getSampleSizeInBits()!=16 || in.getFormat().isBigEndian())
                    throw new IllegalArgumentException("Expected 16 kHz little endian mono PCM WAV");
                byte[] bytes = in.readAllBytes();
                short[] frame = new short[LiveKitWakeword.SAMPLES];
                LiveKitWakeGate gate = new LiveKitWakeGate();
                float peak=0;
                boolean triggered=false;
                for (int offset=-6400; offset<bytes.length+9600;offset+=frame.length*2) {
                    for (int p=0;p<frame.length;p++) {
                        int at=offset+2*p;
                        frame[p]=at<0||at+1>=bytes.length ? 0 : (short)((bytes[at]&0xff)|(bytes[at+1]<<8));
                    }
                    float score=detector.accept(frame);
                    peak=Math.max(score,peak);
                    triggered|=gate.add(score);
                }
                System.out.printf("%s peak=%.4f accepted=%s%n",args[i],peak,triggered);
                if (triggered!=(i==1)) throw new AssertionError("Unexpected trigger result for "+args[i]);
            }
        }
    }
}
