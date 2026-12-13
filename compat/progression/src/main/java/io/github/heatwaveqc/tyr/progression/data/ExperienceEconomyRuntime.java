package io.github.heatwaveqc.tyr.progression.data;

/** Compatibility access to the economy projection of the accepted configuration generation. */
public final class ExperienceEconomyRuntime {
    private ExperienceEconomyRuntime(){}
    public static ExperienceEconomyConfig.Catalog current(){return ConfigurationRuntime.economy();}
    /** Standalone pure engine configuration only; live server reload publishes the entire generation. */
    public static void install(ExperienceEconomyConfig.Catalog next){ConfigurationRuntime.installStandaloneEconomy(next);}
}
