package com.jerry.pet;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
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
    private final Events events;
    static final int MAX_SECONDS=28; // Shorter than the Gemma single-clip limit with audio padding.
    private volatile boolean ending;
    private boolean closing;
    private AudioRecord recorder;

    VoiceLoop(Context context, Events events) {
        this.context=context; this.events=events;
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
        float[] command=null;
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
            command=new float[rate*MAX_SECONDS];
            float[] chunk=new float[TapCapture.CHUNK];
            int used=0,audible=0;
            boolean announced=false;
            while(!cancelled()&&!ending&&used<command.length){
                int n=recorder.read(pcm,0,Math.min(pcm.length,command.length-used),AudioRecord.READ_BLOCKING);
                if(cancelled())return;
                if(n<0){if(ending)break;throw new IllegalStateException();}
                if(n==0)continue;
                if(chunk.length!=n)chunk=new float[n];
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
            String text=GemmaBrain.transcribe(context,command,used);
            if(!cancelled())events.phrase(text);
        }catch(java.io.IOException failure){
            if(!cancelled())events.failed("Gemma couldn’t process the recording. Try a shorter clip or type in JARVIS.");
        }catch(RuntimeException|LinkageError failure){
            if(!cancelled())events.failed("Couldn’t capture audio. Check the microphone permission, then hold or double-tap JARVIS again.");

        }finally{
            releaseRecording();
            if(command!=null)Arrays.fill(command,0f);
        }
    }
}
