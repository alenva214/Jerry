package com.jerry.pet;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** INR only: all arithmetic uses integer paise, never floating point. */
final class ExpenseAmount {
    private static final Pattern DECIMAL=Pattern.compile("[0-9]{1,7}(?:\\.[0-9]{1,2})?");
    static long parse(String input){
        if(input==null)return -1;
        String trimmed=input.trim();
        if(!DECIMAL.matcher(trimmed).matches())return -1;
        long paise=new BigDecimal(trimmed).movePointRight(2).longValueExact();
        return paise>0?paise:-1;
    }
    static String format(long paise){return "₹"+BigDecimal.valueOf(paise,2).toPlainString();}
    private ExpenseAmount(){}
}
