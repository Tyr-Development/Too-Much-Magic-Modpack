package io.github.heatwaveqc.tyr.progression.runtime.capabilities;

import io.github.heatwaveqc.tyr.progression.foundation.MovementPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;

/** Existing movement IDs are bound contributors, not separate native velocity writers. */
public final class MovementCapabilities {
    private MovementCapabilities(){}
    private record Bound(java.util.function.ObjIntConsumer<MovementPolicy.Contributions> contribution)
        implements EffectHandlers.Handler {
        @Override public void contributeMovement(MovementPolicy.Contributions c,int rank){contribution.accept(c,rank);}
    }

    public static final class Leap implements EffectHandlers.Capability<MovementPolicy.Leap> {
        @Override public MovementPolicy.Leap decode(Definition.Effect effect){return MovementPolicy.Leap.decode(effect);}
        @Override public EffectHandlers.Handler bind(MovementPolicy.Leap config){return new Bound((c,r)->c.leap(config.factor()));}
    }

    public enum Enabled { INSTANCE }
    public static final class GlideAccess implements EffectHandlers.Capability<Enabled> {
        @Override public Enabled decode(Definition.Effect effect){return Enabled.INSTANCE;}
        @Override public EffectHandlers.Handler bind(Enabled config){return new Bound((c,r)->c.glideAccess());}
    }

    // A cohesive base for the three ranked movement bonuses: validation and
    // rank scheduling are shared, their destination is explicitly typed.
    public abstract static class RankedBonus implements EffectHandlers.Capability<Double> {
        private final double max;
        protected RankedBonus(double max){this.max=max;}
        @Override public final Double decode(Definition.Effect effect){return MovementPolicy.boundedBonus(effect,max);}
        @Override public final boolean supportsRankValues(){return true;}
        @Override public final EffectHandlers.Handler bind(Double amount){return new Bound((c,r)->contribute(c,amount,r));}
        protected abstract void contribute(MovementPolicy.Contributions c,double amount,int rank);
    }
    public static final class JumpBonus extends RankedBonus {
        public JumpBonus(){super(2);}
        @Override protected void contribute(MovementPolicy.Contributions c,double n,int rank){c.jumpBonus(n,rank);}
    }
    public static final class FallReduction extends RankedBonus {
        public FallReduction(){super(64);}
        @Override protected void contribute(MovementPolicy.Contributions c,double n,int rank){c.fallReduction(n,rank);}
    }
    public static final class GlideControl extends RankedBonus {
        public GlideControl(){super(0.1);}
        @Override protected void contribute(MovementPolicy.Contributions c,double n,int rank){c.glideControl(n,rank);}
    }
}
