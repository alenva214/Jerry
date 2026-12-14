package com.jerry.pet;
public final class DirectCallPolicyTest {
    public static void main(String[] args){
        for(String n:new String[]{"112","911","123456","*21*9999999#","5551234;911","5551234,911","+01234567","0000000000000000","555 1234"})
            if(DirectCallPolicy.ordinary(n))throw new AssertionError(n);
        if(!DirectCallPolicy.ordinary("5551234")||!DirectCallPolicy.ordinary("+919876543210"))throw new AssertionError();
        System.out.println("Direct calls: canonical ordinary-number policy passed");
    }
}
