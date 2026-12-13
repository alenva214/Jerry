package com.jerry.pet;

import android.content.res.AssetManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Process;
import android.os.SystemClock;
import com.k2fsa.sherpa.onnx.*;
import java.util.Arrays;

/** Microphone and both decoders stay on this thread. No audio is written or sent. */
final class VoiceLoop implements Runnable {
    static final int RATE=16000, CHUNK=640;
    interface Events {
        void ready();
        void wake();
        void hearing();
        void phrase(String phrase);
        void interrupt();
        void failed(String message);
    }
    final AssetManager assets;
    final Events events;
    final boolean shortWake;
    volatile boolean closing, awake, speaking, thinking;
    volatile long muteUntil;
    private AudioRecord recorder;
    VoiceLoop(AssetManager assets,Events events,boolean shortWake){
        this.assets=assets;this.events=events;this.shortWake=shortWake;
    }
    private static OnlineModelConfig model(String folder,int threads){
        OnlineModelConfig m=new OnlineModelConfig();
        m.setTransducer(new OnlineTransducerModelConfig(folder+"/encoder.onnx",folder+"/decoder.onnx",folder+"/joiner.onnx"));
        m.setTokens(folder+"/tokens.txt");m.setNumThreads(threads);m.setModelType("zipformer2");
        return m;
    }
    synchronized void close(){
        closing=true;
        if(recorder!=null)try{recorder.stop();}catch(RuntimeException ignored){}
    }
    @Override public void run(){
        KeywordSpotter kws=null;
        OfflineRecognizer recognizer=null;
        OnlineStream keywords=null;
        try{
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
            KeywordSpotterConfig k=new KeywordSpotterConfig();
            k.setModelConfig(model("voice/kws",1));
            k.setKeywordsFile("voice/keywords.txt");
            k.setKeywordsThreshold(.17f);
            k.setKeywordsScore(2.2f);
            k.setNumTrailingBlanks(1);
            kws=new KeywordSpotter(assets,k);
            keywords=kws.createStream(shortWake?"JH EH1 R IY0 @wake":"");
            OfflineWhisperModelConfig whisper=new OfflineWhisperModelConfig();
            whisper.setEncoder("voice/asr/encoder.onnx");
            whisper.setDecoder("voice/asr/decoder.onnx");
            OfflineModelConfig m=new OfflineModelConfig();
            m.setWhisper(whisper);m.setTokens("voice/asr/tokens.txt");
            m.setNumThreads(2);m.setModelType("whisper");
            OfflineRecognizerConfig cfg=new OfflineRecognizerConfig();
            cfg.setModelConfig(m);
            recognizer=new OfflineRecognizer(assets,cfg);
            synchronized(this){
                if(closing)return;
                int min=AudioRecord.getMinBufferSize(RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
                if(min<=0)throw new IllegalStateException("Microphone format unavailable");
                recorder=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,RATE,AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,Math.max(min*2,CHUNK*8));
                if(recorder.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException("Microphone unavailable");
                recorder.startRecording();
                if(recorder.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException("Microphone did not start");
            }
            events.ready();
            short[] pcm=new short[CHUNK];
            float[] chunk=new float[CHUNK];
            Ring ring=new Ring(RATE*2);
            long started=0,lastLoud=0,lastEmission=0,lastWake=0;
            boolean wokeCommand=false, priorSpeaking=false;
            int loudFrames=0, used=0;
            float[] utterance=new float[RATE*13];
            while(!closing){
                int n=recorder.read(pcm,0,pcm.length,AudioRecord.READ_BLOCKING);
                if(n<0){if(closing)break;throw new IllegalStateException("Microphone read failed");}
                if(n==0)continue;
                if(closing)break;
                if(n!=chunk.length)chunk=new float[n];
                double level=0;
                for(int j=0;j<n;j++){float v=pcm[j]/32768f;chunk[j]=v;level+=v*v;}
                long now=SystemClock.elapsedRealtime();
                boolean playing=speaking, loud=Math.sqrt(level/n)>.011;
                if(playing!=priorSpeaking){ring.clear();kws.reset(keywords);loudFrames=0;priorSpeaking=playing;}
                ring.push(chunk);
                keywords.acceptWaveform(chunk,RATE);
                while(kws.isReady(keywords))kws.decode(keywords);
                String hit=kws.getResult(keywords).getKeyword();
                boolean began=false;
                if(!hit.isEmpty()){
                    kws.reset(keywords);
                    if(playing&&"stop".equalsIgnoreCase(hit)&&now>muteUntil){
                        events.interrupt();ring.clear();
                    }else if(!playing && !thinking && "wake".equalsIgnoreCase(hit)&&now-lastWake>1800 && now>=muteUntil){
                        awake=true;lastWake=now;
                        float[] lead=ring.tail(RATE*2);
                        System.arraycopy(lead,0,utterance,0,lead.length);used=lead.length;
                        started=now;lastLoud=now;wokeCommand=true;began=true;events.wake();
                    }
                }
                if(!awake||playing||thinking||now<muteUntil){
                    used=0;loudFrames=0;
                    if(playing||thinking)ring.clear();
                    continue;
                }
                if(used==0){
                    if(now-lastEmission<680)continue;
                    if(loud)loudFrames++;else loudFrames=0;
                    if(loudFrames<3)continue;
                    float[] lead=ring.tail(RATE/3);
                    System.arraycopy(lead,0,utterance,0,lead.length);used=lead.length;
                    started=now;lastLoud=now;wokeCommand=false;began=true;events.hearing();loudFrames=0;
                }
                if(!began){
                    int length=Math.min(n,utterance.length-used);
                    System.arraycopy(chunk,0,utterance,used,length);used+=length;
                }
                if(loud)lastLoud=now;
                if(used==utterance.length || now-started>10900
                        || (now-started>(wokeCommand?1350:500)&&now-lastLoud>960)){
                    OfflineStream phrase=recognizer.createStream();
                    String text;
                    try{
                        phrase.acceptWaveform(Arrays.copyOf(utterance,used),RATE);
                        recognizer.decode(phrase);
                        text=VoiceIntent.command(recognizer.getResult(phrase).getText(),wokeCommand);
                    }finally{phrase.release();}
                    used=0;ring.clear();lastEmission=SystemClock.elapsedRealtime();
                    if (closing) break;
                    if(!text.isEmpty())thinking=true;
                    events.phrase(text);
                }
            }
        }catch(RuntimeException|LinkageError e){
            if(!closing)events.failed("Couldn’t start offline listening. Check microphone permission and your device.");
        }finally{
            synchronized(this){if(recorder!=null){try{recorder.stop();}catch(RuntimeException ignored){}recorder.release();recorder=null;}}
            if(keywords!=null)keywords.release();
            if(recognizer!=null)recognizer.release();
            if(kws!=null)kws.release();
        }
    }
    private static final class Ring {
        final float[] data; int next,size;
        Ring(int n){data=new float[n];}
        void push(float[] samples){for(float v:samples){data[next]=v;next=(next+1)%data.length;if(size<data.length)size++;}}
        float[] tail(int n){int count=Math.min(n,size);float[] out=new float[count];int pos=(next-count+data.length)%data.length;for(int i=0;i<count;i++)out[i]=data[(pos+i)%data.length];return out;}
        void clear(){size=0;next=0;Arrays.fill(data,0f);}
    }
}
