package com.jerry.pet;
final class VoiceTranslationTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        VoiceTranslation session=new VoiceTranslation();
        check(session.begin(true)==null);
        session.start(VoiceTranslation.Language.ENGLISH, VoiceTranslation.Language.MALAYALAM);
        var a=session.begin(true);
        check(a.request("open my contacts").equals("Translate to Malayalam: open my contacts"));
        check(a.request("  ")==null);
        check(session.begin(false)==null);
        check(session.finish(a)&&!session.finish(a));
        var b=session.begin(false);
        check(b.source==VoiceTranslation.Language.MALAYALAM&&b.target==VoiceTranslation.Language.ENGLISH);
        session.stop();
        check(!session.pending(b)&&!session.finish(b)&&session.begin(true)==null);
        session.start(VoiceTranslation.Language.HINDI,VoiceTranslation.Language.TAMIL);
        check(!session.finish(b)&&session.active());
        System.out.println("Voice translation session checks passed.");
    }
}
