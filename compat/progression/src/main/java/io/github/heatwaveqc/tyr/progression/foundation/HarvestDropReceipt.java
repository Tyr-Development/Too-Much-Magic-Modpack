package io.github.heatwaveqc.tyr.progression.foundation;

/** A single post-permission native harvest may route its original drop list once. */
public final class HarvestDropReceipt<P,L,B> {
    private final P player;
    private final L level;
    private final B pos;
    private boolean used;
    public HarvestDropReceipt(P player,L level,B pos){
        this.player=java.util.Objects.requireNonNull(player);
        this.level=java.util.Objects.requireNonNull(level);
        this.pos=java.util.Objects.requireNonNull(pos);
    }
    public boolean claim(P actor,L world,B location){
        if(used||player!=actor||level!=world||!pos.equals(location))return false;
        used=true;
        return true;
    }
}
