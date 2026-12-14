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
        default void saveFailed(){}
    }

    private final Context context;
    private final Events events;
    private final String mediaThread,mediaTurn; // The private, active floating chat captured by the service.
    static final int MAX_SECONDS=28; // Shorter than the Gemma single-clip limit with audio padding.
    private volatile boolean ending;
    private boolean closing;
    private AudioRecord recorder;

    VoiceLoop(Context context, String mediaThread, String mediaTurn, Events events) {
        this.context=context; this.mediaThread=mediaThread; this.mediaTurn=mediaTurn; this.events=events;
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
        float[] command=null,chunk=null;
        short[] pcm=null,original=null;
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
            pcm=new short[TapCapture.CHUNK];
            command=new float[rate*MAX_SECONDS];
            chunk=new float[TapCapture.CHUNK];
            if(mediaThread!=null)original=new short[command.length];
            int used=0,audible=0;
            boolean announced=false;
            while(!cancelled()&&!ending&&used<command.length){
                int n=recorder.read(pcm,0,Math.min(pcm.length,command.length-used),AudioRecord.READ_BLOCKING);
                if(cancelled())return;
                if(n<0){if(ending)break;throw new IllegalStateException();}
                if(n==0)continue;
                if(original!=null)System.arraycopy(pcm,0,original,used,n);
                if(chunk.length!=n){Arrays.fill(chunk,0f);chunk=new float[n];}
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
            // Only completed, audible, explicitly started commands are eligible.
            // A fresh opt-in check here also honors turning the setting off mid-capture.
            if(original!=null){
                try{
                    if(!cancelled()&&LocalChatMedia.enabled(context)
                        && !LocalChatMedia.saveVoice(context,mediaThread,mediaTurn,original,used,rate)
                        && !cancelled()&&LocalChatMedia.enabled(context))events.saveFailed();
                }catch(RuntimeException e){if(!cancelled())events.saveFailed();}
                finally{Arrays.fill(original,(short)0);original=null;}
            }
            if(cancelled())return;
            String text=GemmaBrain.transcribe(context,command,used);
            if(!cancelled())events.phrase(text);
        }catch(java.io.IOException failure){
            if(!cancelled())events.failed("Gemma couldn’t process the recording. Try a shorter clip or type in Friday.");
        }catch(RuntimeException|LinkageError failure){
            if(!cancelled())events.failed("Couldn’t capture audio. Check the microphone permission, then hold or double-tap Friday again.");

        }finally{
            try{releaseRecording();}
            finally{
                if(command!=null)Arrays.fill(command,0f);
                if(chunk!=null)Arrays.fill(chunk,0f);
                if(pcm!=null)Arrays.fill(pcm,(short)0);
                if(original!=null)Arrays.fill(original,(short)0);
            }
        }
    }
}
