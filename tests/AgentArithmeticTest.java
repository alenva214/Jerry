package com.jerry.pet;
import java.util.Map;

final class AgentArithmeticTest {
    private static String calc(String l,String op,String r){
        return AgentArithmetic.calculate(Map.of("left",l,"operation",op,"right",r));
    }
    public static void main(String[] args){
        if(!calc("0.1","add","0.2").equals("Result: 0.3")
            ||!calc("2","divide","8").equals("Result: 0.25")
            ||!calc("1","divide","3").equals("Approximately 0.333333333333")
            ||!calc("4","divide","0").contains("division by zero")
            ||!calc("1e6","add","1").equals(AgentArithmetic.INVALID)
            ||!calc("1","launch","2").equals(AgentArithmetic.INVALID)
            ||!calc("1+3","multiply","2").equals(AgentArithmetic.INVALID)
            ||!AgentArithmetic.calculate(Map.of("left","2","operation","add","right","3","secret","message"))
                .equals(AgentArithmetic.INVALID))
            throw new AssertionError("Exact arithmetic or narrow argument validation");
        System.out.println("Arithmetic specialist: exact decimal, rounding, zero, and strict structured operands");
    }
}
