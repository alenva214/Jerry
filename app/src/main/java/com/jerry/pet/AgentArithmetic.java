package com.jerry.pet;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Literal operands only. No expression evaluation, file access, or side effects. */
final class AgentArithmetic {
    static final String INVALID="Calculation unavailable: supply two decimal numbers and one supported operation.";
    private static final Pattern DECIMAL=Pattern.compile("-?[0-9]{1,12}(?:\\.[0-9]{1,12})?");
    private static final Set<String> OPERATIONS=new java.util.HashSet<>(java.util.Arrays.asList("add","subtract","multiply","divide"));
    static boolean valid(Map<String,?> args){
        if(args.size()!=3)return false;
        Object l=args.get("left"), r=args.get("right"), op=args.get("operation");
        return l instanceof String&&r instanceof String&&op instanceof String&&OPERATIONS.contains(op)
            &&((String)l).length()<=27&&((String)r).length()<=27
            &&DECIMAL.matcher((String)l).matches()&&DECIMAL.matcher((String)r).matches();
    }
    static String calculate(Map<String,?> args){
        if(!valid(args))return INVALID;
        BigDecimal l=new BigDecimal((String)args.get("left")), r=new BigDecimal((String)args.get("right"));
        BigDecimal exact;
        switch((String)args.get("operation")){
            case "add": exact=l.add(r);break;
            case "subtract": exact=l.subtract(r);break;
            case "multiply": exact=l.multiply(r);break;
            case "divide":
                if(r.signum()==0)return "Calculation unavailable: division by zero.";
                try{exact=l.divide(r);}
                catch(ArithmeticException nonTerminating){return "Approximately "+l.divide(r,12,RoundingMode.HALF_EVEN).stripTrailingZeros().toPlainString();}
                break;
            default:return INVALID;
        }
        return "Result: "+exact.stripTrailingZeros().toPlainString();
    }
    private AgentArithmetic(){}
}
