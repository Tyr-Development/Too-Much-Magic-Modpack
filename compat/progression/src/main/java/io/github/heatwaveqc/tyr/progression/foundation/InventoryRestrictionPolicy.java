package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.function.IntPredicate;

/** Shared reserved-slot relocation and capacity rules. Never delete items. */
public final class InventoryRestrictionPolicy {
    private InventoryRestrictionPolicy(){}
    public static int firstFree(IntPredicate empty){
        for(int i=1;i<36;i++)if(empty.test(i))return i;
        return -1;
    }
    public static int capacity(boolean empty,boolean matches,int max,int count){
        return empty?max:matches?Math.max(0,max-count):0;
    }
}
