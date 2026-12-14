package com.jerry.pet;

final class IdleTimeoutTest {
    public static void main(String[] args){
        if(IdleTimeout.DEFAULT!=60||IdleTimeout.clamp(0)!=5||IdleTimeout.clamp(69)!=60)
            throw new AssertionError("clamp");
        if(IdleTimeout.elapsed(11_999,7_000,5)||!IdleTimeout.elapsed(12_000,7_000,5))
            throw new AssertionError("minimum and boundary");
        if(IdleTimeout.elapsed(60_999,1_000,69)||!IdleTimeout.elapsed(61_000,1_000,69))
            throw new AssertionError("maximum and boundary");
        System.out.println("IdleTimeout: 5–60 seconds, default 60, monotonic boundary");
    }
}
