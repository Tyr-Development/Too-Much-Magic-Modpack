package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

/** Provider registration order, short-circuit veto and fail-closed behavior. */
public final class ProtectionGuards<P,T> {
    private final CopyOnWriteArrayList<BiPredicate<P,T>> guards=new CopyOnWriteArrayList<>();
    public void register(BiPredicate<P,T> guard){guards.add(Objects.requireNonNull(guard));}
    public boolean allowed(P owner,T target){
        for(var guard:guards)try{if(!guard.test(owner,target))return false;}
        catch(RuntimeException|LinkageError denied){return false;}
        return true;
    }
}
