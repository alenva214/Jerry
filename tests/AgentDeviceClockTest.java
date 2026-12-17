package com.jerry.pet;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

public final class AgentDeviceClockTest {
    public static void main(String[] args){
        Clock midnight=Clock.fixed(Instant.parse("2026-12-16T18:40:00Z"),ZoneId.of("Asia/Kolkata"));
        Map<String,Object> india=AgentDeviceClock.read(midnight);
        if(!"2026-12-17".equals(india.get("local_date"))||!"00:10".equals(india.get("local_time_24h"))
            ||!"+05:30".equals(india.get("utc_offset"))||!"Asia/Kolkata".equals(india.get("device_time_zone")))
            throw new AssertionError("Device zone and calendar rollover");
        Clock before=Clock.fixed(Instant.parse("2026-03-08T06:59:00Z"),ZoneId.of("America/New_York"));
        Clock after=Clock.offset(before,java.time.Duration.ofMinutes(1));
        if(!"-05:00".equals(AgentDeviceClock.read(before).get("utc_offset"))
            ||!"-04:00".equals(AgentDeviceClock.read(after).get("utc_offset"))
            ||!"03:00".equals(AgentDeviceClock.read(after).get("local_time_24h")))
            throw new AssertionError("Daylight-saving transition");
        String display=AgentActivitySummary.text(AgentActivitySummary.outcome("read_device_datetime",true));
        if(!display.equals("Read device date and time")||display.contains("Kolkata"))
            throw new AssertionError("Thinking exposes only the action label");
        System.out.println("Device clock: India date rollover, US daylight-saving transition and sanitized receipt");
    }
}
