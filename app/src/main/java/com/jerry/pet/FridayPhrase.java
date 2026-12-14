package com.jerry.pet;

/** Check only completed, exact decodes; near matches and partials aren't wake events. */
final class FridayPhrase {
    static final String GRAMMAR = "[\"hey friday\",\"hi friday\",\"okay friday\",\"friday\","
        + "\"hey fried eggs\",\"hey friday night\",\"hey friday morning\",\"hey freddie\","
        + "\"hey jarvis\",\"hey google\",\"hey siri\",\"hey alexa\","
        + "\"see you\",\"see you friday\",\"hey buddy\",\"hey body\","
        + "\"hey pal\",\"see you on friday\",\"[unk]\"]";
    static boolean matches(String text, String first, double firstConfidence,
                           String second, double secondConfidence) {
        return "hey friday".equals(text) && "hey".equals(first) && "friday".equals(second)
            && confident(firstConfidence) && confident(secondConfidence);
    }

    private static boolean confident(double value) {
        return value >= 0.85 && value <= 1.0;
    }
}
