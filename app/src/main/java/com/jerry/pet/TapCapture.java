package com.jerry.pet;

/** Sample-clock limits for exactly one utterance. No capture exists outside a tap session. */
final class TapCapture {
    static final int RATE=16_000;
    static final int CHUNK=640;
    static final int MAX=RATE*13;
    enum Next { WAIT, STARTED, DONE, EMPTY }
    private int total, silent, speechRun;
    private boolean started;

    Next frame(int samples, boolean speech) {
        total+=samples;
        silent=speech?0:silent+samples;
        speechRun=speech?speechRun+samples:0;
        if(!started) {
            if(speechRun>=RATE*12/100){started=true;return Next.STARTED;}
            if(total>=RATE*7)return Next.EMPTY;
        } else if(silent>=RATE*4/5||total>=MAX-CHUNK) {
            return Next.DONE;
        }
        return Next.WAIT;
    }
}
