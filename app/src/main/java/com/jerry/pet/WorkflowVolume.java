package com.jerry.pet;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/** Volume percentages map onto discrete device steps; only a matching readback is success. */
final class WorkflowVolume {
    static int index(int min,int max,int pct){return min+Math.round((max-min)*pct/100f);}
    static int percent(int min,int max,int index){
        return Math.max(0,Math.min(100,Math.round(100f*(index-min)/(max-min))));
    }
    static int observe(int target,IntSupplier read,BooleanSupplier live,Runnable pause){
        int actual=read.getAsInt();
        for(int waits=0;actual!=target&&waits<4&&live.getAsBoolean();waits++){
            pause.run();actual=read.getAsInt();
        }
        return actual;
    }
    private WorkflowVolume(){}
}
