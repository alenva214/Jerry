package com.jerry.pet;

import java.time.Clock;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reads the device wall clock without location permission or network access. */
final class AgentDeviceClock {
    private static final DateTimeFormatter MINUTE=DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT);
    static Map<String,Object> read(Clock clock){
        ZonedDateTime snapshot=ZonedDateTime.now(clock);
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("status","verified");
        result.put("local_date",snapshot.toLocalDate().toString());
        result.put("local_time_24h",snapshot.format(MINUTE));
        result.put("device_time_zone",snapshot.getZone().getId());
        result.put("utc_offset",snapshot.getOffset().getId());
        return result;
    }
    private AgentDeviceClock(){}
}
