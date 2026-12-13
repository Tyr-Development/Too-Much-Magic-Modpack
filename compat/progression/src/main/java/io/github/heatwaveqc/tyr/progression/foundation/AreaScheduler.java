package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.IntUnaryOperator;

/** Shared budgets: an operation charges actual targets returned, even if no effect succeeds. */
public final class AreaScheduler {
    private AreaScheduler(){}
    public record Operation(String occurrence,int interval,int maxTargets,IntUnaryOperator execute){
        public Operation{
            Objects.requireNonNull(occurrence);Objects.requireNonNull(execute);
            if(interval<1||maxTargets<1||maxTargets>32)throw new IllegalArgumentException("Invalid area budget");
        }
        public boolean due(int tick){return tick%(((interval+4)/5)*5)==0;}
    }
    public record Settlement(int operations,int targets){}
    public static Settlement periodic(int tick,List<Operation> operations){
        if(tick%5!=0)return new Settlement(0,0);
        var due=new ArrayList<Operation>();
        for(var op:operations)if(op.due(tick))due.add(op);
        due.sort(Comparator.comparing(Operation::occurrence));
        if(due.isEmpty())return new Settlement(0,0);
        return run(due,Math.floorMod(tick/5,due.size()),4,32);
    }
    /** Landing preserves configuration order, separate 16-target budget, no periodic operation cap. */
    public static Settlement landing(List<Operation> operations){
        return run(operations,0,operations.size(),16);
    }
    private static Settlement run(List<Operation> operations,int start,int operationLimit,int targetLimit){
        int count=0,remaining=targetLimit;
        for(int n=0;n<operations.size()&&count<operationLimit&&remaining>0;n++){
            var op=operations.get((start+n)%operations.size());
            int allowed=Math.min(remaining,op.maxTargets());
            count++;
            int used=op.execute().applyAsInt(allowed);
            // The native query contract returns a count in [0,allowed].
            if(used<0||used>allowed)throw new IllegalStateException("Area operation exceeded its target budget");
            remaining-=used;
        }
        return new Settlement(count,targetLimit-remaining);
    }
}
