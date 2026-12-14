package com.jerry.pet;

/** Synthesis audio drives jaw energy; playback range marks anchor approximate viseme timing. */
final class LipTrack {
    enum Shape { REST, CLOSED, OPEN, WIDE, ROUND, TEETH, TONGUE }
    static final class Frame {
        final Shape shape;
        final float energy,pitchHz;
        final boolean measured;
        Frame(Shape shape,float energy){this(shape,energy,0);}
        Frame(Shape shape,float energy,float pitchHz){this(shape,energy,pitchHz,false);}
        Frame(Shape shape,float energy,float pitchHz,boolean measured){
            this.shape=shape;this.energy=energy;this.pitchHz=pitchHz;this.measured=measured;
        }
    }
    private static final Frame REST=new Frame(Shape.REST,0);
    private final float[] rms=new float[3000], pitch=new float[3000]; // 20ms metrics only, not recordings.
    private String id="",text="";
    private int rate,bytes,channels,filled,bucketFrames,partialCount,from,to;
    private final byte[] partial=new byte[4];
    private int inChannel,inBucket;
    private float square,mix,filtered,periodSum;
    private int sampleIndex,lastCross,lastPeriod,periodCount;
    private boolean below;
    private long playbackAt=-1, markAt=-1;
    private int markFrame;

    synchronized void begin(String token,String message){
        id=token;text=message;rate=bytes=channels=filled=partialCount=inChannel=inBucket=from=to=markFrame=0;
        square=mix=filtered=periodSum=0;sampleIndex=periodCount=lastPeriod=0;lastCross=-1;below=false;playbackAt=markAt=-1;
    }
    synchronized void format(String token,int sampleRate,int sampleBytes,int sampleChannels){
        if(!id.equals(token)||sampleRate<4000||sampleRate>192000||sampleChannels<1||sampleChannels>8)return;
        if(sampleBytes!=1&&sampleBytes!=2&&sampleBytes!=4)return;
        rate=sampleRate;bytes=sampleBytes;channels=sampleChannels;bucketFrames=Math.max(1,rate/50);
    }
    synchronized void append(String token,byte[] pcm){
        if(!id.equals(token)||rate==0||pcm==null)return;
        for(int i=0;i<pcm.length&&filled<rms.length;i++){
            partial[partialCount++]=pcm[i];
            if(partialCount<bytes)continue;
            float sample;
            if(bytes==1)sample=((partial[0]&255)-128)/128f;
            else if(bytes==2)sample=(short)((partial[0]&255)|partial[1]<<8)/32768f;
            else{
                int raw=(partial[0]&255)|((partial[1]&255)<<8)|((partial[2]&255)<<16)|(partial[3]<<24);
                sample=Float.intBitsToFloat(raw);
                if(!Float.isFinite(sample))sample=0;
                sample=Math.max(-1,Math.min(1,sample));
            }
            square+=sample*sample;mix+=sample;partialCount=0;
            if(++inChannel==channels){
                inChannel=0;measurePitch(mix/channels);mix=0;
                if(++inBucket==bucketFrames){
                    rms[filled]=(float)Math.sqrt(square/(inBucket*channels));
                    pitch[filled++]=periodCount==0?0:rate*periodCount/periodSum;
                    square=periodSum=0;periodCount=0;inBucket=0;
                }
            }
        }
    }
    private void measurePitch(float s){
        // Low-pass positive crossings with hysteresis. Require agreeing periods;
        // fricatives and quiet packets don't contribute a pitch estimate.
        filtered+=Math.min(.5f,1900f/rate)*(s-filtered);
        if(filtered<-.017f)below=true;
        if(below&&filtered>.017f){
            below=false;
            if(lastCross>=0){
                int period=sampleIndex-lastCross;
                boolean plausible=period>=rate/380&&period<=rate/70;
                if(plausible&&lastPeriod>0&&Math.abs(period-lastPeriod)<=lastPeriod*.22f){
                    periodSum+=period;periodCount++;
                }
                lastPeriod=plausible?period:0;
            }
            lastCross=sampleIndex;
        }
        sampleIndex++;
    }
    synchronized void started(String token,long when){
        if(id.equals(token)&&playbackAt<0)playbackAt=when;
    }
    synchronized void range(String token,int start,int end,int frame,long when){
        if(!id.equals(token)||start<0||start>=text.length()||end<=start)return;
        from=start;to=Math.min(text.length(),end);
        markAt=when;markFrame=Math.max(0,frame);
        if(playbackAt<0)playbackAt=when;
    }
    synchronized Frame at(long now){
        if(playbackAt<0||now<playbackAt||text.isEmpty())return REST;
        long delta=now-playbackAt;
        long ms=markAt<0||rate==0?delta:markFrame*1000L/rate+Math.max(0,now-markAt);
        int bucket=(int)Math.min(Integer.MAX_VALUE,ms/20);
        boolean measured=bucket>=0&&bucket<filled;
        float level=measured?rms[bucket]:0;
        if(measured&&level<.0075f)return REST;
        int index=markAt>=0?Math.min(to-1,from+(int)Math.max(0,(now-markAt)/70L))
                           :Math.min(text.length()-1,(int)(delta/78L));
        Shape shape=shape(text,index);
        float energy=measured?Math.max(.18f,Math.min(1,(float)Math.sqrt(level*3.1f))):.48f;
        if(shape==Shape.REST&&measured&&level>.037f)shape=Shape.OPEN;
        if(filled>0&&bucket>filled+3)return REST;
        return new Frame(shape,energy,measured?pitch[bucket]:0,measured);
    }
    static Shape shape(String word,int at){
        if(at<0||at>=word.length())return Shape.REST;
        char c=Character.toLowerCase(word.charAt(at));
        char next=at+1<word.length()?Character.toLowerCase(word.charAt(at+1)):' ';
        switch(c){
            case 'm': case 'b': case 'p':return Shape.CLOSED;
            case 'f':case 'v':return Shape.TEETH;
            case 't':return next=='h'?Shape.TONGUE:Shape.WIDE;
            case 'l':return Shape.TONGUE;
            case 'o':case 'u':case 'w':case 'q':return Shape.ROUND;
            case 'e':case 'i':case 'y':case 's':return Shape.WIDE;
            case 'a':case 'h':case 'r':case 'g':case 'k':case 'n':case 'd':case 'c':return Shape.OPEN;
            default:return Character.isLetterOrDigit(c)?Shape.OPEN:Shape.REST;
        }
    }
}
