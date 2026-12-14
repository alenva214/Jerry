package com.jerry.pet;
public final class SharedTextTest {
    public static void main(String[] args){
        String exact="Open https://example.invalid/\n- milk\n2) apples\n- milk";
        if(!exact.equals(SharedText.review(exact)))throw new AssertionError("must review exact text");
        if(!"[ ] Open https://example.invalid/\n[ ] milk\n[ ] apples".equals(SharedText.checklist(exact)))throw new AssertionError("draft");
        if(SharedText.review("\u202ealert")!=null||SharedText.review(" ".repeat(3201))!=null)throw new AssertionError("unsafe");
        for(String s:new String[]{"https://evil.test/","geo:123","+123?x=y","net//test"})
            if(SharedText.address(s))throw new AssertionError(s);
        if(!SharedText.address("12 Station Rd., Kerala"))throw new AssertionError("plain address");
        System.out.println("Shared text: exact bounded review, deduplicated checklist, and address restrictions passed");
    }
}
