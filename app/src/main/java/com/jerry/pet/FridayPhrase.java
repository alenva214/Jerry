package com.jerry.pet;

/** Check only completed, exact decodes; near matches and partials aren't wake events. */
final class FridayPhrase {
    static final String GRAMMAR = "[\"hey friday\",\"hi friday\",\"okay friday\",\"friday\","
        + "\"hey fried eggs\",\"hey friday night\",\"hey friday morning\",\"hey freddie\","
        + "\"hey jarvis\",\"hey google\",\"hey siri\",\"hey alexa\",\"[unk]\"]";
    static boolean matches(String text) {
        return "hey friday".equals(text);
    }
}
