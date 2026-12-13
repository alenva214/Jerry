package com.jerry.pet;

/** Pure state selection: active interactions take precedence over ambient poses. */
final class JerryMotion {
    enum Pose {
        IDLE("Idle"), WALK("Walk"), LISTEN("Listening"), THINK("Thinking"),
        TALK("Talking"), HAPPY("Happy"), LAUGH("Laugh"), SURPRISE("Surprised"),
        CURIOUS("Curious"), CONCERN("Concerned"), SLEEP("Sleepy"),
        WAVE("Wave"), DRAG("Being moved"), SHY("Shy"), LOVE("Heart"),
        PROUD("Proud"), WINK("Wink"), SAD("Sad"),
        RUN("Dash"), SKID("Skid stop"), HOP("Hop"), SNEAK("Sneak"), CHEER("Cheer"),
        POINT("Point"), SHRUG("Shrug"), PEEK("Peek"), STRETCH("Stretch"), ANNOYED("Annoyed"),
        DIZZY("Dizzy"), NOD("Nod");
        final String label;
        Pose(String label) { this.label = label; }
    }

    static Pose select(boolean dragging, boolean talking, boolean listening, boolean thinking,
                       boolean walking, boolean sleeping, Pose reaction, long until, long now) {
        if (dragging) return Pose.DRAG;
        if (talking) return Pose.TALK;
        if (listening) return Pose.LISTEN;
        if (thinking) return Pose.THINK;
        if (reaction != null && now < until) return reaction;
        if (walking) return Pose.WALK;
        if (sleeping) return Pose.SLEEP;
        return Pose.IDLE;
    }

    private static final Pose[] TAPS={Pose.WAVE,Pose.HAPPY,Pose.WINK,Pose.LOVE,Pose.SHY,Pose.HOP,Pose.NOD,Pose.CHEER,Pose.SHRUG,Pose.PEEK};
    static Pose tap(long count) { return TAPS[(int)Math.floorMod(count,TAPS.length)]; }
    static Pose asked(String words){
        String requested=VoiceIntent.normalize(words);
        for(Pose pose:Pose.values()) {
            if(pose==Pose.TALK||pose==Pose.LISTEN||pose==Pose.THINK||pose==Pose.DRAG)continue;
            if(VoiceIntent.normalize(pose.label).equals(requested)||pose.name().toLowerCase(java.util.Locale.ROOT).equals(requested))return pose;
        }
        if("jump".equals(requested))return Pose.HOP;
        if("dance".equals(requested))return Pose.CHEER;
        return null;
    }

    // Mouth silhouettes are illustrative, not phoneme-perfect lip sync.
    static float mouthFor(char c) {
        switch (Character.toLowerCase(c)) {
            case 'm': case 'p': case 'b': return .14f;
            case 'o': case 'u': return .94f;
            case 'a': return .84f;
            case 'e': case 'i': return .50f;
            default: return .42f;
        }
    }

    private JerryMotion() { }
}

