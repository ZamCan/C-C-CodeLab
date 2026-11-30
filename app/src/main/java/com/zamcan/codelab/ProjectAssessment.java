package com.zamcan.codelab;

import java.util.*;
import java.math.BigDecimal;

/** Pure offline scoring; only trusted compiler results may be supplied by the host. */
public final class ProjectAssessment {
    private ProjectAssessment() {}
    public enum Mode { EXACT, WHITESPACE, NUMERIC }
    public enum Status { PASS, WRONG_OUTPUT, COMPILE_ERROR, LINK_ERROR, RUNTIME_ERROR, TIMEOUT, CANCELLED, ENGINE_ERROR }
    public static final class Case {
        public final String input, expected;
        public final int weight;
        public final Mode mode;
        public final BigDecimal tolerance;
        public Case(String input,String expected,int weight,Mode mode,BigDecimal tolerance) {
            this.input=Objects.requireNonNull(input);this.expected=Objects.requireNonNull(expected);
            if(weight<=0 || tolerance==null || tolerance.signum()<0) throw new IllegalArgumentException("Invalid rubric");
            this.weight=weight;this.mode=Objects.requireNonNull(mode);this.tolerance=tolerance;
        }
    }
    public static Status evaluate(Case test,Status execution,String stdout) {
        if(execution!=Status.PASS)return execution;
        if(stdout==null || stdout.length()>65536)return Status.ENGINE_ERROR;
        String a=stdout.replace("\r\n","\n"), b=test.expected.replace("\r\n","\n");
        boolean match;
        switch(test.mode){
            case EXACT: match=a.equals(b);break;
            case WHITESPACE: match=normalize(a).equals(normalize(b));break;
            default:
                String[] x=normalize(a).split(" "),y=normalize(b).split(" ");
                match=x.length==y.length;
                for(int i=0;match&&i<x.length;i++){
                    if(x[i].equals(y[i]))continue;
                    try {
                        if(x[i].length()>128||y[i].length()>128){match=false;break;}
                        BigDecimal p=new BigDecimal(x[i]),q=new BigDecimal(y[i]);
                        if(Math.abs((long)p.scale())>1000||Math.abs((long)q.scale())>1000){match=false;break;}
                        match=p.subtract(q).abs().compareTo(test.tolerance)<=0;
                    } catch(NumberFormatException ex){match=false;}
                }
        }
        return match?Status.PASS:Status.WRONG_OUTPUT;
    }
    private static String normalize(String s){return s.trim().replaceAll("\\s+"," ");}
    public static int percentage(List<Case> cases,List<Status> results){
        if(cases.isEmpty()||cases.size()!=results.size())throw new IllegalArgumentException("Incomplete assessment");
        long total=0,earned=0;
        for(int i=0;i<cases.size();i++){total+=cases.get(i).weight;if(results.get(i)==Status.PASS)earned+=cases.get(i).weight;}
        return (int)(100*earned/total);
    }
    public static String feedback(Status status){
        switch(status){
            case PASS:return "Great work! Your program meets this tested requirement.";
            case WRONG_OUTPUT:return "Your program ran. Compare the expected and actual results, then review your calculations and conditions.";
            case COMPILE_ERROR:return "Keep going. Review the compiler diagnostic, declarations, types and punctuation.";
            case LINK_ERROR:return "Review function definitions, signatures and included project files.";
            case RUNTIME_ERROR:return "Your code compiled. Review the runtime diagnostic, input, array bounds and arithmetic.";
            case TIMEOUT:return "Review loop termination and algorithm efficiency, then try again.";
            case CANCELLED:return "Attempt cancelled. You can try again.";
            default:return "The assessment engine could not finish. Retry before judging your solution.";
        }
    }
}
