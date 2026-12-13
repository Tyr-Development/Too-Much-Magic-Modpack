package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Objects;
import java.util.function.Supplier;

/** A prepared immutable candidate is published only after all construction succeeds.
 * One volatile reference is the publication boundary; writers must be serialized by the host.
 */
public final class ConfigurationPublication<T>{
    private volatile T current;
    public ConfigurationPublication(T initial){current=Objects.requireNonNull(initial);}
    public T current(){return current;}
    public void publish(T accepted){current=Objects.requireNonNull(accepted);}
    public T replace(Supplier<T> prepare){
        T candidate=Objects.requireNonNull(prepare.get());publish(candidate);return candidate;
    }
}
