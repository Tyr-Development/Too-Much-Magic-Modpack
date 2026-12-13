package io.github.heatwaveqc.tyr.progression.data;

import java.util.List;
import java.util.Set;
import java.util.Map;

/** Immutable observed identity, never inferred from the resource payer. */
public record MagicActionIdentity(String provider,List<MagicAffinityCatalog.Action> actions, Evidence evidence) {
    public enum Evidence {
        PAID_CAST, PAID_EFFECT_RETURN, RITUAL_SETTLED,
        NATIVE_EFFECT_RETURN, NATIVE_EFFECT_ACCEPTED;
        /** Independent of resource expenditure and XP eligibility. */
        public boolean direct(){return this==NATIVE_EFFECT_RETURN||this==NATIVE_EFFECT_ACCEPTED;}
    }
    public MagicActionIdentity {
        if(provider==null||!provider.matches("[a-z0-9_.-]+")||evidence==null)
            throw new IllegalArgumentException("Invalid magic origin");
        actions=List.copyOf(actions);
    }
    public Set<String> affinities(Map<MagicAffinityCatalog.Action,Set<String>> catalog){
        return MagicAffinityCatalog.tagsForProvider(catalog,provider,actions);
    }
    public static MagicActionIdentity of(String provider,Evidence evidence){
        return new MagicActionIdentity(provider,List.of(),evidence);
    }
}
