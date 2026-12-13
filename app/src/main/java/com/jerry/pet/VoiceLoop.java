package com.jerry.pet;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import com.k2fsa.sherpa.onnx.*;
import java.util.Arrays;

/** One user-initiated offline command. The recording is released before decoding. */
final class VoiceLoop implements Runnable {
    interface Events {
        void ready();
        void hearing();
        void decoding();
        void phrase(String phrase);
        void failed(String message);
    }

    private final Context context;
    private final boolean gemma;
    private final Events events;
    static final int MAX_SECONDS=28; // Shorter than the Gemma single-clip limit with audio padding.
    private volatile boolean ending;
    private boolean closing;
    private AudioRecord recorder;

    VoiceLoop(Context context, boolean gemma, Events events) {
        this.context=context; this.gemma=gemma; this.events=events;
    }

    private synchronized boolean cancelled() { return closing; }

    synchronized void close() {
        closing=true; stopRecording();
    }

    synchronized void finishCapture(){ending=true;stopRecording();}

    private synchronized void stopRecording() {
        if(recorder!=null)try{recorder.stop();}catch(RuntimeException ignored){}
    }

    private synchronized void releaseRecording() {
        if(recorder==null)return;
        stopRecording(); recorder.release(); recorder=null;
    }

    @Override public void run() {
        OfflineRecognizer recognizer=null;
        try {
            int rate=TapCapture.RATE;
            synchronized(this){
                if(closing)return;
                if(ending){events.phrase("");return;}
                int min=AudioRecord.getMinBufferSize(rate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
                if(min<=0)throw new IllegalStateException();
                recorder=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,rate,
                    AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min*2,rate/2));
                if(recorder.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException();
                recorder.startRecording();
                if(recorder.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException();
            }

            events.ready();
            QuietMic frontEnd=new QuietMic();
            short[] pcm=new short[TapCapture.CHUNK];
            float[] command=new float[rate*MAX_SECONDS];
            int used=0,audible=0;
            boolean announced=false;
            while(!cancelled()&&!ending&&used<command.length){
                int n=recorder.read(pcm,0,Math.min(pcm.length,command.length-used),AudioRecord.READ_BLOCKING);
                if(cancelled())return;
                if(n<0){if(ending)break;throw new IllegalStateException();}
                if(n==0)continue;
                float[] chunk=new float[n];
                if(frontEnd.read(pcm,chunk)){
                    audible+=n;
                    if(!announced&&audible>=rate/10){announced=true;events.hearing();}
                }
                System.arraycopy(chunk,0,command,used,n);used+=n;
            }
            releaseRecording();
            if(cancelled())return;
            if(!announced){events.phrase("");return;}
            events.decoding();
            if(gemma){
                String text=GemmaBrain.transcribe(context,command,used);
                if(!cancelled())events.phrase(text);
                return;
            }
            OfflineWhisperModelConfig whisper=new OfflineWhisperModelConfig();
            whisper.setEncoder("voice/asr/encoder.onnx");
            whisper.setDecoder("voice/asr/decoder.onnx");
            OfflineModelConfig config=new OfflineModelConfig();
            config.setWhisper(whisper); config.setTokens("voice/asr/tokens.txt");
            config.setModelType("whisper"); config.setNumThreads(2);
            OfflineRecognizerConfig settings=new OfflineRecognizerConfig();
            settings.setModelConfig(config);
            recognizer=new OfflineRecognizer(context.getAssets(), settings);
            OfflineStream stream=recognizer.createStream();
            String text;
            try{
                stream.acceptWaveform(Arrays.copyOf(command,used),rate);
                recognizer.decode(stream);
                text=VoiceIntent.command(recognizer.getResult(stream).getText(),false);
            }finally{stream.release();}
            if(!cancelled())events.phrase(text);
        }catch(java.io.IOException failure){
            if(!cancelled())events.failed("Gemma couldn’t process the audio. Try again or switch to lightweight voice in Jerry’s settings.");
        }catch(RuntimeException|LinkageError failure){
            if(!cancelled())events.failed("Couldn’t capture or decode audio. Check Jerry’s microphone permission.");

        }finally{
            releaseRecording();
            if(recognizer!=null)recognizer.release();
        }
    }
}
