package com.jerry.pet;

import java.util.concurrent.atomic.AtomicInteger;

public final class WorkflowVolumeTest {
    public static void main(String[] args){
        require(WorkflowVolume.index(0,15,25)==4);
        require(WorkflowVolume.index(2,15,25)==5);
        require(WorkflowVolume.index(2,15,0)==2&&WorkflowVolume.index(2,15,100)==15);
        require(WorkflowVolume.percent(2,15,5)==23);
        AtomicInteger waits=new AtomicInteger();
        require(WorkflowVolume.observe(4,()->waits.get()>=2?4:8,()->true,waits::incrementAndGet)==4);
        require(waits.get()==2);
        waits.set(0);
        require(WorkflowVolume.observe(4,()->8,()->true,waits::incrementAndGet)==8&&waits.get()==4);
        waits.set(0);
        require(WorkflowVolume.observe(4,()->8,()->false,waits::incrementAndGet)==8&&waits.get()==0);
        System.out.println("Workflow volume: rounding, delayed readback, fixed mismatch, and cancellation passed");
    }
    private static void require(boolean ok){if(!ok)throw new AssertionError();}
}
