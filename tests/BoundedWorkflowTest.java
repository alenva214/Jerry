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
    BoundedWorkflow oneReview=BoundedWorkflow.volumeThenTimer(25,4);
    check(oneReview.preview().equals(List.of("Set media volume to 25%","Start an assistant timer for 4 minutes")));
    var incomplete=oneReview.runConfirmedWithEvidence(step->{
        check(step.kind==BoundedWorkflow.Kind.VOLUME);
        return BoundedWorkflow.Status.UNVERIFIED;
    },()->false);
    check(incomplete.outcomes.get(1).status==BoundedWorkflow.Status.SKIPPED);
    reject(()->oneReview.runConfirmed(step->true,()->false));
    // Failure-injection matrix: a completed or uncertain action is never replayed.
    List<String> fixture=List.of("checklist","timer 2","volume 25","open wifi settings");
    for(int failureAt=0;failureAt<fixture.size();failureAt++){
        final int failing=failureAt;
        AtomicInteger applied=new AtomicInteger();
        BoundedWorkflow.Report failure=BoundedWorkflow.draft(fixture).runConfirmed(
            s->applied.getAndIncrement()!=failing,()->false);
        check(applied.get()==failing+1);
        check(failure.skippedAfterFailure().equals(fixture.subList(failureAt+1,fixture.size())));
        for(int n=0;n<failure.outcomes.size();n++){
            BoundedWorkflow.Status expected=n<failing?BoundedWorkflow.Status.DONE:
                n==failing?BoundedWorkflow.Status.FAILED:BoundedWorkflow.Status.SKIPPED;
            check(failure.outcomes.get(n).status==expected);
        }
        if(!failure.skippedAfterFailure().isEmpty()){
            AtomicInteger retry=new AtomicInteger();
            BoundedWorkflow remaining=BoundedWorkflow.draft(failure.skippedAfterFailure());
            check(retry.get()==0);
            check(remaining.runConfirmed(s->{retry.incrementAndGet();return true;},()->false).reason.isEmpty());
            check(retry.get()==fixture.size()-failing-1);
        }
    }
    for(int stopAt=0;stopAt<fixture.size();stopAt++){
        final int stop=stopAt;
        for(BoundedWorkflow.Status uncertain:List.of(BoundedWorkflow.Status.UNVERIFIED,BoundedWorkflow.Status.SKIPPED)){
            AtomicInteger attempts=new AtomicInteger();
            BoundedWorkflow failed=BoundedWorkflow.draft(fixture);
            BoundedWorkflow.Report result=failed.runConfirmedWithEvidence(
                step->attempts.getAndIncrement()==stop?uncertain:BoundedWorkflow.Status.DONE,()->false);
            check(attempts.get()==stop+1&&result.outcomes.get(stop).status==uncertain);
            check(result.reason.equals(uncertain==BoundedWorkflow.Status.SKIPPED?"cancelled":"effect not verified"));
            check(result.skippedAfterFailure().isEmpty());
            for(int n=stop+1;n<fixture.size();n++)check(result.outcomes.get(n).status==BoundedWorkflow.Status.SKIPPED);
            reject(()->failed.runConfirmedWithEvidence(step->BoundedWorkflow.Status.DONE,()->false));
        }
    }
    BoundedWorkflow.Report handoff=BoundedWorkflow.draft(fixture).runConfirmedWithEvidence(
        step->step.kind.leavesApp()?BoundedWorkflow.Status.HANDOFF:BoundedWorkflow.Status.DONE,()->false);
    check(handoff.reason.isEmpty()&&handoff.outcomes.get(3).status==BoundedWorkflow.Status.HANDOFF);
    check(BoundedWorkflow.Status.HANDOFF.label(BoundedWorkflow.Kind.WIFI).equals("Launch requested: "));
    check(BoundedWorkflow.Status.DONE.label(BoundedWorkflow.Kind.WIFI).equals("Launch requested: "));
    check(BoundedWorkflow.Status.UNVERIFIED.label(BoundedWorkflow.Kind.TIMER).equals("Couldn’t verify: "));
    AtomicInteger failedAttempts=new AtomicInteger();
    BoundedWorkflow.Report thrown=BoundedWorkflow.draft(fixture).runConfirmedWithEvidence(step->{
        failedAttempts.incrementAndGet();throw new IllegalStateException("possibly acted");
    },()->false);
    check(failedAttempts.get()==1&&thrown.outcomes.get(0).status==BoundedWorkflow.Status.UNVERIFIED
        &&thrown.skippedAfterFailure().isEmpty());
    System.out.println("Bounded workflow: validation, immutable preview, one-shot execution, stop/failure outcomes passed");
 }
 static void check(boolean result){if(!result)throw new AssertionError();}
 static void reject(Runnable runnable){try{runnable.run();throw new AssertionError();}catch(IllegalArgumentException|IllegalStateException expected){}}
}
