package io.github.heatwaveqc.tyr.progression.foundation;

public final class ReactionPolicy {
    private ReactionPolicy(){}
    public static boolean aimed(double dot){return !(dot<0.5);}
    public static float lavaAmount(float amount,boolean lava,boolean burning){return lava&&!burning?amount*.5f:amount;}
}
