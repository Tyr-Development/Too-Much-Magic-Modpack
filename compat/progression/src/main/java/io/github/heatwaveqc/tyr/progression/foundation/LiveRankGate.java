package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.List;

/** A purchased rank is retained; only the contiguous currently eligible prefix is active. */
public final class LiveRankGate {
    private LiveRankGate(){}
    public static <C> int prefix(List<Condition<C>> schedule,C context,int owned){
        int limit=Math.min(Math.max(owned,0),schedule.size());
        int eligible=0;
        for(int i=0;i<limit;i++){
            try {
                if(schedule.get(i).evaluate(context)!=Condition.Result.PASS)break;
            }catch(RuntimeException | LinkageError failure){break;}
            eligible++;
        }
        return eligible;
    }
    public static <C> boolean canPurchase(List<Condition<C>> schedule,C context,int owned){
        return owned>=0&&owned<schedule.size()&&prefix(schedule,context,owned+1)==owned+1;
    }
}
