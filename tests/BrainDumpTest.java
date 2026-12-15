package com.jerry.pet;
import java.util.List;
final class BrainDumpTest{
    public static void main(String[] args){
        check(BrainDump.split("1. Call Mom; buy milk then read notes\nBUY MILK").equals(List.of("Call Mom","buy milk","read notes")));
        check(BrainDump.split("A plan and a budget").size()==1);
        check(BrainDump.split("Make a shell script, but don’t run it").get(0).contains("don’t run"));
        reject(" ");reject("a".repeat(241));reject("a\tb");
        reject(String.join("\n",java.util.stream.IntStream.range(0,13).mapToObj(i->"task "+i).toArray(String[]::new)));
        System.out.println("Task queue: literal draft, intentional boundaries and bounded deduplication");
    }
    static void reject(String s){try{BrainDump.split(s);throw new AssertionError();}catch(IllegalArgumentException expected){}}
    static void check(boolean yes){if(!yes)throw new AssertionError();}
}
