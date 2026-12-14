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
        System.out.println("Native Clock: scoped commands, reviewed alarm times and timer bounds");
    }
}
