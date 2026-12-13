package com.jerry.pet;

/** Pure state selection: active interactions take precedence over ambient poses. */
final class JerryMotion {
    enum Pose {
        IDLE("Idle"), WALK("Walk"), LISTEN("Listening"), THINK("Thinking"),
        TALK("Talking"), HAPPY("Happy"), LAUGH("Laugh"), SURPRISE("Surprised"),
        CURIOUS("Curious"), CONCERN("Concerned"), SLEEP("Sleepy"),
        WAVE("Wave"), DRAG("Being moved"), SHY("Shy"), LOVE("Heart"),
        PROUD("Proud"), WINK("Wink"), SAD("Sad");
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

    static Pose tap(long count) {
        switch ((int) (count % 5)) {
            case 0: return Pose.WAVE;
            case 1: return Pose.HAPPY;
            case 2: return Pose.WINK;
            case 3: return Pose.LOVE;
            default: return Pose.SHY;
        }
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

