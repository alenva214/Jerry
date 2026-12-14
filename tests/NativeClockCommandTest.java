package com.jerry.pet;
final class NativeClockCommandTest {
    public static void main(String[] args){
        NativeClockCommand morning=NativeClockCommand.parse("Set a phone alarm at 7:30 a.m.");
        NativeClockCommand late=NativeClockCommand.parse("Phone alarm at 11:45 pm");
        if(morning==null||morning.kind!=NativeClockCommand.Kind.ALARM||morning.hour!=7||morning.minute!=30||
            late==null||late.hour!=23||late.minute!=45)throw new AssertionError("12-hour times");
        if(NativeClockCommand.parse("Phone alarm at 00:15").hour!=0||
            NativeClockCommand.parse("Phone alarm at 12 am").hour!=0||
            NativeClockCommand.parse("Phone alarm at 12 pm").hour!=12)throw new AssertionError("midnight, noon");
        if(NativeClockCommand.parse("Phone alarm at 7").kind!=NativeClockCommand.Kind.INVALID||
            NativeClockCommand.parse("Phone alarm at 45:15").kind!=NativeClockCommand.Kind.INVALID||
            NativeClockCommand.parse("Phone alarm at 19:62").kind!=NativeClockCommand.Kind.INVALID||
            NativeClockCommand.parse("Phone timer for 3 minutes then open settings").kind!=NativeClockCommand.Kind.INVALID)
            throw new AssertionError("unsafe ambiguity");
        if(NativeClockCommand.parse("phone timer for five minutes").seconds!=300||
            NativeClockCommand.parse("show phone alarms").kind!=NativeClockCommand.Kind.SHOW||
            NativeClockCommand.parse("phone alarm").kind!=NativeClockCommand.Kind.PICK||
            NativeClockCommand.parse("set a timer for five minutes")!=null)throw new AssertionError("separate clock actions");
        NativeClockCommand four=NativeClockCommand.parse("Set a timer for four minutes in the Clock app");
        if(four==null||four.kind!=NativeClockCommand.Kind.TIMER||four.seconds!=240)throw new AssertionError("four-minute Phone Clock");
        if(NativeClockCommand.parse("Set a timer for four minutes")!=null)throw new AssertionError("unqualified timer must stay local");
        for(String phrase:new String[]{"Guide me to set a timer for four minutes","Guide me to set a timer for 4 minutes"}) {
            NativeClockCommand guided=NativeClockCommand.parse(phrase);
            if(guided==null||guided.kind!=NativeClockCommand.Kind.TIMER||guided.seconds!=240)throw new AssertionError(phrase);
        }
        if(NativeClockCommand.parse("Guide me to find the timer")!=null)throw new AssertionError("general guide must remain separate");
        NativeClockCommand compound=NativeClockCommand.parse("Guide me to set a timer for four minutes then open Settings");
        if(compound!=null&&compound.kind==NativeClockCommand.Kind.TIMER)throw new AssertionError("compound requests must not create a timer");
        System.out.println("Native Clock: scoped commands, reviewed alarm times and timer bounds");
    }
}
