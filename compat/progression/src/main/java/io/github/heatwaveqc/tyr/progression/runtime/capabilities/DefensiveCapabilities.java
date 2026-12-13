package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.DefensivePolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class DefensiveCapabilities {
    private DefensiveCapabilities(){}
    public static final class Deflection implements EffectHandlers.Capability<DefensivePolicy.Deflection>{
        public DefensivePolicy.Deflection decode(Definition.Effect e){return DefensivePolicy.Deflection.decode(e);}
        public boolean supportsRankValues(){return true;}
        public EffectHandlers.Handler bind(DefensivePolicy.Deflection c){return new DeflectionBound(c);}
    }
    private record DeflectionBound(DefensivePolicy.Deflection config) implements EffectHandlers.Handler{
        @Override public void defensiveProjectile(ServerPlayer p,ProjectileImpactEvent e,String occurrence,int rank){
            DefensiveNative.deflect(p,e,occurrence,rank,config);
        }
    }
    public static final class Reflection implements EffectHandlers.Capability<DefensivePolicy.Reflection>{
        public DefensivePolicy.Reflection decode(Definition.Effect e){return DefensivePolicy.Reflection.decode(e);}
        public boolean supportsRankValues(){return true;}
        public EffectHandlers.Handler bind(DefensivePolicy.Reflection c){return new ReflectionBound(c);}
    }
    private record ReflectionBound(DefensivePolicy.Reflection config) implements EffectHandlers.Handler{
        @Override public void defensiveDamage(ServerPlayer p,LivingIncomingDamageEvent e,String occurrence,int rank){
            DefensiveNative.reflect(p,e,occurrence,rank,config);
        }
    }
    public static final class Regeneration implements EffectHandlers.Capability<DefensivePolicy.Regeneration>{
        public DefensivePolicy.Regeneration decode(Definition.Effect e){return DefensivePolicy.Regeneration.decode(e);}
        public boolean supportsRankValues(){return true;}
        public EffectHandlers.Handler bind(DefensivePolicy.Regeneration c){return new RegenerationBound(c);}
    }
    private record RegenerationBound(DefensivePolicy.Regeneration config) implements EffectHandlers.Handler{
        @Override public double regeneration(int tick,long now,long hurt,int rank){return config.healing(tick,now,hurt,rank);}
    }
}
