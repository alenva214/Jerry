package com.jerry.pet;

import java.util.*;

/** Conservative task splitting: one line per task, or an explicit semicolon or "then" boundary. */
final class BrainDump {
    static final int MAX=12, LIMIT=1600;
    static List<String> split(String raw){
        if(raw==null||raw.length()>LIMIT)throw new IllegalArgumentException("Use up to 1,600 characters.");
        List<String> tasks=new ArrayList<>();Set<String> unique=new LinkedHashSet<>();
        for(String item:raw.split("(?i)\\r?\\n|;|\\s+then\\s+")){
            String t=item.trim().replaceFirst("^(?:[-*•] +|\\d{1,2}[.)] +)","").trim();
            if(t.isEmpty())continue;
            if(t.length()>240||t.codePoints().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Use one task of at most 240 characters per line.");
            if(unique.add(t.toLowerCase(Locale.ROOT)))tasks.add(t);
            if(tasks.size()>MAX)throw new IllegalArgumentException("Review no more than 12 tasks at once.");
        }
        if(tasks.isEmpty())throw new IllegalArgumentException("Enter at least one task.");
        return Collections.unmodifiableList(tasks);
    }
    private BrainDump(){}
}
