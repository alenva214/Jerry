package com.jerry.pet;
final class PocketToolsTest {
 public static void main(String[] args){
  PocketTools t=PocketTools.parse("Translate to Malayalam: Good morning!\nHow are you?");
  ok(t.kind==PocketTools.Kind.TRANSLATE&&"Malayalam".equals(t.language));
  ok(t.text.equals("Good morning!\nHow are you?")&&t.prompt().contains("quoted material"));
  ok(PocketTools.parse("Translate into tamil: Hello").language.equals("Tamil"));
  ok(PocketTools.parse("Translate to unknown: Hi")==null);
  ok(PocketTools.translationCommand("Translate to unknown: Hi"));
  ok(PocketTools.parse("Translate to Malayalam: "+ "a".repeat(1001))==null);
  ok(PocketTools.parse("What is a phone status report?")==null);
  ok(PocketTools.parse("System diagnostics!").kind==PocketTools.Kind.STATUS);
  ok(PocketTools.parse("Charging telemetry").kind==PocketTools.Kind.STATUS);
  ok(PocketTools.parse("Solve math in current image").kind==PocketTools.Kind.MATH);
  ok(PocketTools.parse("Explain error in current image").kind==PocketTools.Kind.ERROR);
  ok(PocketTools.parse("Read receipt in current image").kind==PocketTools.Kind.BILL);
  System.out.println("Pocket tools: exact native diagnostics, bounded translation and image task parsing");
 }
 private static void ok(boolean on){if(!on)throw new AssertionError();}
}
