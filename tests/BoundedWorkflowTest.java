package com.jerry.pet;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
public final class BoundedWorkflowTest {
 public static void main(String[] args){
    List<String> edited=new ArrayList<>(List.of("checklist","timer 4","volume 40","open wifi settings"));
    BoundedWorkflow plan=BoundedWorkflow.draft(edited);edited.set(1,"timer 99");
    check(plan.preview().get(1).contains("4 minutes"));
    AtomicInteger ran=new AtomicInteger();check(ran.get()==0);
    BoundedWorkflow.Report report=plan.runConfirmed(s->ran.incrementAndGet()<2,()->false);
    List<BoundedWorkflow.Outcome> o=report.outcomes;
    check(report.reason.equals("step failed"));
    check(ran.get()==2&&o.get(0).status==BoundedWorkflow.Status.DONE&&o.get(1).status==BoundedWorkflow.Status.FAILED&&o.get(2).status==BoundedWorkflow.Status.SKIPPED);
    check(report.skippedAfterFailure().equals(List.of("volume 40","open wifi settings")));
    check(BoundedWorkflow.draft(report.skippedAfterFailure()).preview().size()==2);
    reject(()->plan.runConfirmed(s->true,()->false));
    BoundedWorkflow p=BoundedWorkflow.draft(List.of("volume 0","timer 120"));
    check(p.runConfirmed(s->{throw new AssertionError("cancellation");},()->true).outcomes.get(0).status==BoundedWorkflow.Status.SKIPPED);
    List<String> observed=new ArrayList<>();
    BoundedWorkflow.Report all=BoundedWorkflow.draft(edited).runConfirmed(
        step->{observed.add(step.kind.name());return true;},()->false);
    check(all.reason.isEmpty()&&observed.equals(List.of("CHECKLIST","TIMER","VOLUME","WIFI")));
    check(all.skippedAfterFailure().isEmpty());
    check(all.outcomes.stream().allMatch(step->step.status==BoundedWorkflow.Status.DONE));
    BoundedWorkflow.Report midway=BoundedWorkflow.draft(edited).runConfirmed(step->{
        if(step.kind!=BoundedWorkflow.Kind.CHECKLIST)throw new AssertionError("cancelled step ran");
        observed.clear();return true;
    },observed::isEmpty);
    check(midway.reason.equals("cancelled")&&midway.outcomes.get(0).status==BoundedWorkflow.Status.DONE
        &&midway.outcomes.get(1).status==BoundedWorkflow.Status.SKIPPED);
    check(midway.skippedAfterFailure().isEmpty());
    for(List<String> invalid:List.of(List.of("open wifi settings","timer 2"),List.of("volume 101"),List.of("timer 0"),List.of("timer 2","timer 4"),List.of("call someone"),List.of("timer 2\nopen wifi settings"),List.of("open arbitrary app"),List.of("timer 2; volume 5")))
       reject(()->BoundedWorkflow.draft(invalid));
    System.out.println("Bounded workflow: validation, immutable preview, one-shot execution, stop/failure outcomes passed");
 }
 static void check(boolean result){if(!result)throw new AssertionError();}
 static void reject(Runnable runnable){try{runnable.run();throw new AssertionError();}catch(IllegalArgumentException|IllegalStateException expected){}}
}
