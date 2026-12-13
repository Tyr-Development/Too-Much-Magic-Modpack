package io.github.heatwaveqc.tyr.progression.data;

import io.github.heatwaveqc.tyr.progression.foundation.ConfigurationPublication;
import java.util.Objects;

/** Single live publication for the server configuration and its pure economy projection.
 * The null path snapshot is the standalone/no-server state used by pure engine callers.
 */
public final class ConfigurationRuntime {
    private ConfigurationRuntime(){}
    private record Generation(PathRegistry.Snapshot snapshot,ExperienceEconomyConfig.Catalog economy){
        Generation{Objects.requireNonNull(economy);}
    }
    private static Generation empty(){return new Generation(null,ExperienceEconomyConfig.tmmDefault());}
    private static final ConfigurationPublication<Generation> ACTIVE=new ConfigurationPublication<>(empty());
    public static PathRegistry.Snapshot snapshot(){return ACTIVE.current().snapshot();}
    static ExperienceEconomyConfig.Catalog economy(){return ACTIVE.current().economy();}
    static PathRegistry.Snapshot reload(java.util.function.Supplier<PathRegistry.Snapshot> prepare){
        return ACTIVE.replace(()->{
            var next=Objects.requireNonNull(prepare.get());
            return new Generation(next,next.economy().catalog());
        }).snapshot();
    }
    static void clear(){ACTIVE.publish(empty());}
    /** Preserve pure ChannelEngine fixture/standalone configuration; never partially replace a live server generation. */
    static void installStandaloneEconomy(ExperienceEconomyConfig.Catalog next){
        if(ACTIVE.current().snapshot()!=null)throw new IllegalStateException("Live economy must be reloaded with the complete configuration");
        ACTIVE.publish(new Generation(null,Objects.requireNonNull(next)));
    }
}
