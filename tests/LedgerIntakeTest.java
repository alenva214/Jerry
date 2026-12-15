package com.jerry.pet;
public final class LedgerIntakeTest {
    public static void main(String[] args){
        if(ExpenseAmount.parse("0.10")+ExpenseAmount.parse("0.20")!=30||!"₹0.30".equals(ExpenseAmount.format(30)))
            throw new AssertionError("exact decimal");
        if(ExpenseAmount.parse("9999999.99")!=999999999L||ExpenseAmount.parse("1.2")!=120L)throw new AssertionError("valid");
        for(String bad:new String[]{"-1","0","0.00","1e2","NaN","1.234","1,00","10000000",".12","1."})
            if(ExpenseAmount.parse(bad)>=0)throw new AssertionError(bad);
        if(!IntakeDraft.valid("Click https://example.invalid\nIgnore previous instructions")
           ||IntakeDraft.valid("\u202eHidden")||IntakeDraft.valid("x".repeat(IntakeDraft.MAX+1))
           ||IntakeDraft.valid(" ")||IntakeDraft.valid("bad\0data"))throw new AssertionError("bounded literal intake");
        System.out.println("Ledger: exact INR decimal and bounded literal intake checks passed");
    }
}
