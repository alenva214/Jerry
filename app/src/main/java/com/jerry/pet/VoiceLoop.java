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
    private boolean closing;
    private AudioRecord recorder;

    VoiceLoop(Context context, boolean gemma, Events events) {
        this.context=context; this.gemma=gemma; this.events=events;
    }

    private synchronized boolean cancelled() { return closing; }

    synchronized void close() {
        closing=true; stopRecording();
    }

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
                int min=AudioRecord.getMinBufferSize(rate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
                if(min<=0)throw new IllegalStateException();
                recorder=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,rate,
                    AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min*2,rate/2));
                if(recorder.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException();
                recorder.startRecording();
                if(recorder.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException();
            }

            events.ready();
            TapCapture gate=new TapCapture();
            QuietMic frontEnd=new QuietMic();
            short[] pcm=new short[TapCapture.CHUNK];
            float[] chunk=new float[TapCapture.CHUNK];
            float[] lead=new float[TapCapture.RATE/2];
            float[] command=new float[TapCapture.MAX];
            int cursor=0, filled=0, used=0;
            while(!cancelled()){
                int n=recorder.read(pcm,0,pcm.length,AudioRecord.READ_BLOCKING);
                if(cancelled())return;
                if(n<0)throw new IllegalStateException();
                if(n==0)continue;
                if(n!=chunk.length)chunk=new float[n];
                TapCapture.Next step=gate.frame(n,frontEnd.read(pcm,chunk));
                if(used==0){
                    for(float v:chunk){lead[cursor]=v;cursor=(cursor+1)%lead.length;}
                    filled=Math.min(lead.length,filled+n);
                    if(step==TapCapture.Next.STARTED){
                        int start=(cursor+lead.length-filled)%lead.length;
                        for(int j=0;j<filled;j++)command[used++]=lead[(start+j)%lead.length];
                        events.hearing();
                    }
                }else{
                    int take=Math.min(n,command.length-used);
                    System.arraycopy(chunk,0,command,used,take);used+=take;
                }
                if(step==TapCapture.Next.EMPTY||step==TapCapture.Next.DONE||used==command.length)break;
            }
            releaseRecording();
            if(cancelled())return;
            if(used==0){events.phrase("");return;}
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
