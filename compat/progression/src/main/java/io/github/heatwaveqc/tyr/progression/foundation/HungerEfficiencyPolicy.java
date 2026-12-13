package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;

/** Owns the former MechanicalSpec bound and weapon-selector restriction. */
public record HungerEfficiencyPolicy(double perRank) {
    public static HungerEfficiencyPolicy decode(Definition.Effect effect){
        if(!effect.weapon().isEmpty())
            throw new IllegalArgumentException("Weapon selector not supported for "+effect.type());
        double amount=effect.amountPerRank();
        if(!Double.isFinite(amount)||amount<0||amount>0.95)
            throw new IllegalArgumentException("Invalid per_rank");
        return new HungerEfficiencyPolicy(amount);
    }
}
