package com.jerry.pet;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.regex.*;

/** Plan/preview/execute boundary. No Android APIs, model callbacks, or IO here. */
final class BoundedWorkflow {
    enum Kind {
        CHECKLIST("Show the checklist"), TIMER("Start an assistant timer"), VOLUME("Set media volume"),
        WIFI("Open Wi-Fi settings"), BLUETOOTH("Open Bluetooth settings"), DISPLAY("Open display settings");
        final String label;
        Kind(String label){this.label=label;}
        boolean leavesApp(){return this==WIFI||this==BLUETOOTH||this==DISPLAY;}
    }
    enum Status {
        SKIPPED, DONE, FAILED, HANDOFF, UNVERIFIED;
        String label(Kind kind){
            switch(this){
                case DONE: return kind.leavesApp()?"Launch requested: ":"Verified: ";
                case HANDOFF: return "Launch requested: ";
                case FAILED: return "Couldn’t complete: ";
                case UNVERIFIED: return "Couldn’t verify: ";
                default: return "Skipped: ";
            }
        }
    }
    static final class Step {
        final Kind kind;
        final int amount;
        private Step(Kind kind,int amount){this.kind=kind;this.amount=amount;}
        String spec(){
            switch(kind){
                case CHECKLIST:return "checklist";
                case TIMER:return "timer "+amount;
                case VOLUME:return "volume "+amount;
                case WIFI:return "open wifi settings";
                case BLUETOOTH:return "open bluetooth settings";
                case DISPLAY:return "open display settings";
                default:throw new IllegalStateException("Unknown step");
            }
        }
        String label(){
            if(kind==Kind.TIMER)return kind.label+" for "+amount+" minutes";
            if(kind==Kind.VOLUME)return kind.label+" to "+amount+"%";
            return kind.label;
        }
    }
    interface Action {
        /** True only once the action completes, or Android accepts a visible panel launch. */
        boolean perform(Step step);
    }
    interface EvidenceAction { Status perform(Step step); }
    static final class Outcome {
        final Step step; final Status status;
        Outcome(Step step,Status status){this.step=step;this.status=status;}
    }
    private static final Pattern NUMBERED=Pattern.compile("(timer|volume) ([0-9]{1,3})");
    private static Kind exact(String line){
        switch(line){
            case "checklist":return Kind.CHECKLIST;
            case "open wifi settings":return Kind.WIFI;
            case "open bluetooth settings":return Kind.BLUETOOTH;
            case "open display settings":return Kind.DISPLAY;
            default:return null;
        }
    }
    private final List<Step> steps;
    private final AtomicBoolean consumed=new AtomicBoolean();
    private BoundedWorkflow(List<Step> steps){this.steps=Collections.unmodifiableList(new ArrayList<>(steps));}

    /** Validate all edited lines. Errors prevent a partial plan from being returned. */
    static BoundedWorkflow volumeThenTimer(int percent,int minutes){
        if(percent<0||percent>100||minutes<1||minutes>120)throw new IllegalArgumentException("Invalid reviewed workflow values");
        return new BoundedWorkflow(Arrays.asList(new Step(Kind.VOLUME,percent),new Step(Kind.TIMER,minutes)));
    }
    static BoundedWorkflow draft(List<String> entries){
        if(entries==null||entries.isEmpty()||entries.size()>4)throw new IllegalArgumentException("Use one to four steps.");
        List<Step> steps=new ArrayList<>();
        EnumSet<Kind> used=EnumSet.noneOf(Kind.class);
        for(int i=0;i<entries.size();i++){
            String raw=entries.get(i);
            if(raw==null||raw.length()>48||raw.codePoints().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Invalid step "+(i+1));
            String line=raw.trim().toLowerCase(Locale.ROOT);
            Kind kind=exact(line);
            int amount=0;
            if(kind==null){
                Matcher m=NUMBERED.matcher(line);
                if(!m.matches())throw new IllegalArgumentException("Unsupported step "+(i+1));
                kind=m.group(1).equals("timer")?Kind.TIMER:Kind.VOLUME;
                amount=Integer.parseInt(m.group(2));
                if(kind==Kind.TIMER&&(amount<1||amount>120)||kind==Kind.VOLUME&&amount>100)
                    throw new IllegalArgumentException("Out-of-range value at step "+(i+1));
            }
            if(!used.add(kind)||kind.leavesApp()&&i!=entries.size()-1)
                throw new IllegalArgumentException("No duplicate steps; a settings panel must be last.");
            steps.add(new Step(kind,amount));
        }
        return new BoundedWorkflow(steps);
    }
    /** Dry run only. Present these exact labels, in order, and rebuild on any edit. */
    List<String> preview(){
        List<String> labels=new ArrayList<>();
        for(Step step:steps)labels.add(step.label());
        return Collections.unmodifiableList(labels);
    }
    static final class Report {
        final List<Outcome> outcomes;
        final String reason;
        List<String> skippedAfterFailure(){
            if(!"step failed".equals(reason))return Collections.emptyList();
            List<String> skipped=new ArrayList<>();
            boolean failure=false;
            for(Outcome item:outcomes){
                if(item.status==Status.FAILED)failure=true;
                else if(failure&&item.status==Status.SKIPPED)skipped.add(item.step.spec());
            }
            return Collections.unmodifiableList(skipped);
        }
        Report(List<Outcome> outcomes,String reason){
            this.outcomes=Collections.unmodifiableList(new ArrayList<>(outcomes));this.reason=reason;
        }
    }
    /** Call only from the positive button of the matching immutable plan's preview. */
    Report runConfirmed(Action action,BooleanSupplier cancelled){
        Objects.requireNonNull(action);
        return runConfirmedWithEvidence(step->action.perform(step)?Status.DONE:Status.FAILED,cancelled);
    }
    Report runConfirmedWithEvidence(EvidenceAction action,BooleanSupplier cancelled){
        Objects.requireNonNull(action);Objects.requireNonNull(cancelled);
        if(!consumed.compareAndSet(false,true))throw new IllegalStateException("Plan already used; review again.");
        return GraphWorkflowEngine.run(steps,action,cancelled);
    }
}
